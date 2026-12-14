package com.mirrorrpg.armorcurve;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArmorCurveMathTest {

    private static final ArmorCurveMath.Curve VANILLA = ArmorCurveMath.Curve.vanilla();
    private static final ArmorCurveMath.Curve RPG =
            new ArmorCurveMath.Curve(30.0F, 0.80F, 0.95F, 0.0F);

    // --- vanilla identity -------------------------------------------------

    @Test
    void vanillaPresetMatchesVanillaEverywhere() {
        for (float armor = 0.0F; armor <= 200.0F; armor += 0.5F) {
            assertEquals(ArmorCurveMath.vanillaReduction(armor),
                    ArmorCurveMath.damageReduction(VANILLA, armor), 1.0E-5F,
                    "vanilla preset must not change reduction at armor " + armor);
        }
    }

    @Test
    void vanillaPresetLeavesDamageUntouched() {
        for (float armor : new float[]{0.0F, 5.0F, 20.0F, 40.0F, 500.0F}) {
            for (float damage : new float[]{1.0F, 6.0F, 20.0F, 100.0F}) {
                float effective = ArmorCurveMath.effectiveArmor(armor, damage, 0.0F);
                float vanillaReduction = ArmorCurveMath.vanillaReduction(effective);
                float vanillaDamage = damage * (1.0F - vanillaReduction);
                assertEquals(vanillaDamage,
                        ArmorCurveMath.applyCurve(damage, armor, 0.0F, vanillaDamage, VANILLA), 1.0E-4F);
            }
        }
    }

    @Test
    void vanillaCurveIsDetectedAsEquivalent() {
        assertTrue(ArmorCurveMath.isVanillaEquivalent(VANILLA));
        assertFalse(ArmorCurveMath.isVanillaEquivalent(RPG));
    }

    // --- shape ------------------------------------------------------------

    @Test
    void reductionIsMonotoneNonDecreasing() {
        for (ArmorCurveMath.Curve curve : new ArmorCurveMath.Curve[]{VANILLA, RPG}) {
            float previous = -1.0F;
            for (float armor = 0.0F; armor <= 500.0F; armor += 0.25F) {
                float dr = ArmorCurveMath.damageReduction(curve, armor);
                assertTrue(dr >= previous - 1.0E-6F,
                        "reduction dropped at armor " + armor + ": " + previous + " -> " + dr);
                previous = dr;
            }
        }
    }

    @Test
    void reductionStaysInsideBounds() {
        for (ArmorCurveMath.Curve curve : new ArmorCurveMath.Curve[]{VANILLA, RPG}) {
            for (float armor : new float[]{-10.0F, 0.0F, 20.0F, 1_000.0F, 1_000_000.0F}) {
                float dr = ArmorCurveMath.damageReduction(curve, armor);
                assertTrue(dr >= 0.0F && dr <= 1.0F, "reduction out of bounds: " + dr);
            }
        }
    }

    @Test
    void rpgPresetHitsTheDocumentedPoints() {
        assertEquals(0.00F, ArmorCurveMath.damageReduction(RPG, 0.0F), 1.0E-5F);
        assertEquals(0.2667F, ArmorCurveMath.damageReduction(RPG, 10.0F), 1.0E-4F);
        assertEquals(0.5333F, ArmorCurveMath.damageReduction(RPG, 20.0F), 1.0E-4F);
        assertEquals(0.8000F, ArmorCurveMath.damageReduction(RPG, 30.0F), 1.0E-5F);
        assertEquals(0.8960F, ArmorCurveMath.damageReduction(RPG, 40.0F), 1.0E-4F);
        assertEquals(0.9263F, ArmorCurveMath.damageReduction(RPG, 60.0F), 1.0E-4F);
        assertEquals(0.9388F, ArmorCurveMath.damageReduction(RPG, 100.0F), 1.0E-4F);
    }

    @Test
    void autoSoftnessKeepsTheCurveContinuousAtTheKnee() {
        float knee = RPG.knee();
        float left = ArmorCurveMath.damageReduction(RPG, knee - 0.01F);
        float right = ArmorCurveMath.damageReduction(RPG, knee + 0.01F);
        assertEquals(left, right, 1.0E-3F, "curve has a visible kink at the knee");
    }

    @Test
    void autoSoftnessIsPositiveForDegenerateInputs() {
        ArmorCurveMath.Curve flat = new ArmorCurveMath.Curve(20.0F, 0.0F, 0.0F, 0.0F);
        assertTrue(flat.softness() > 0.0F);
        assertEquals(0.0F, ArmorCurveMath.damageReduction(flat, 100.0F), 1.0E-6F);
    }

    @Test
    void asymptoteIsNeverBelowTheKneeValue() {
        ArmorCurveMath.Curve inverted = new ArmorCurveMath.Curve(20.0F, 0.80F, 0.50F, 1.0F);
        assertEquals(0.80F, inverted.asymptote(), 1.0E-6F);
        assertEquals(0.80F, ArmorCurveMath.damageReduction(inverted, 1000.0F), 1.0E-6F);
    }

    // --- penetration ------------------------------------------------------

    @Test
    void effectiveArmorMatchesVanillaBelowTheCap() {
        for (float armor = 0.0F; armor <= 20.0F; armor += 1.0F) {
            for (float damage : new float[]{0.0F, 4.0F, 12.0F}) {
                float expected = Math.max(
                        Math.min(armor - damage / (2.0F + 8.0F / 4.0F), 20.0F),
                        armor * 0.2F);
                assertEquals(expected,
                        ArmorCurveMath.effectiveArmor(armor, damage, 8.0F), 1.0E-5F);
            }
        }
    }

    @Test
    void effectiveArmorKeepsTheUpperBoundAtTheRealArmor() {
        assertEquals(100.0F, ArmorCurveMath.effectiveArmor(100.0F, 0.0F, 0.0F), 1.0E-5F);
    }

    // --- enchantment / breach preservation --------------------------------

    @Test
    void breachModifierScalesTheCurveInsteadOfBeingLost() {
        float damage = 20.0F;
        // 50 armor minus 20/2 penetration leaves exactly 40 effective armor.
        float armor = 50.0F;
        float toughness = 0.0F;

        float effective = ArmorCurveMath.effectiveArmor(armor, damage, toughness);
        float reference = ArmorCurveMath.vanillaReduction(effective);

        // Full effectiveness: vanilla result carries the reference reduction.
        float fullVanilla = damage * (1.0F - reference);
        float full = ArmorCurveMath.applyCurve(damage, armor, toughness, fullVanilla, RPG);
        assertEquals(0.8960F, 1.0F - full / damage, 1.0E-4F);

        // Breach halves the applied reduction: the curve must be halved too.
        float breachedVanilla = damage * (1.0F - reference * 0.5F);
        float breached = ArmorCurveMath.applyCurve(damage, armor, toughness, breachedVanilla, RPG);
        assertEquals(0.8960F * 0.5F, 1.0F - breached / damage, 1.0E-4F);
    }

    @Test
    void zeroEffectivenessFallsBackToVanillaResult() {
        float damage = 10.0F;
        assertEquals(damage, ArmorCurveMath.applyCurve(damage, 0.0F, 0.0F, damage, RPG), 1.0E-6F);
    }

    // --- safety -----------------------------------------------------------

    @Test
    void noConfigurationCanReachFullImmunity() {
        ArmorCurveMath.Curve absurd = new ArmorCurveMath.Curve(1.0F, 1.0F, 1.0F, 0.0F);
        float damage = 100.0F;
        float result = ArmorCurveMath.applyCurve(damage, 1_000_000.0F, 0.0F, damage * 0.2F, absurd);
        assertTrue(result > 0.0F, "positive damage must never be fully absorbed");
        assertTrue(1.0F - result / damage <= ArmorCurveMath.ABSOLUTE_MAX_DR + 1.0E-6F);
    }

    @Test
    void nonFiniteInputsReturnVanilla() {
        assertEquals(5.0F, ArmorCurveMath.applyCurve(Float.NaN, 20.0F, 0.0F, 5.0F, RPG), 0.0F);
        assertEquals(5.0F, ArmorCurveMath.applyCurve(10.0F, Float.POSITIVE_INFINITY, 0.0F, 5.0F, RPG), 0.0F);
    }

    @Test
    void zeroDamageStaysZero() {
        assertEquals(0.0F, ArmorCurveMath.applyCurve(0.0F, 40.0F, 0.0F, 0.0F, RPG), 0.0F);
    }
}
