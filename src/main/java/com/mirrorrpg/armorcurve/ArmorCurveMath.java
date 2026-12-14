package com.mirrorrpg.armorcurve;

/**
 * Pure armor damage math for Armor Curve.
 *
 * <p>No {@code net.minecraft.*} imports on purpose: every branch is unit-testable without a
 * bootstrapped game. The vanilla reference is Minecraft 26.3 {@code CombatRules}:</p>
 *
 * <pre>
 * toughnessFactor = 2.0 + armorToughness / 4.0
 * realArmor       = clamp(totalArmor - damage / toughnessFactor, totalArmor * 0.2, 20.0)
 * reduction       = realArmor / 25.0
 * </pre>
 *
 * <p>The mod replaces the final {@code clamp(..., 20.0)} with a curve defined over the whole
 * armor range:</p>
 *
 * <pre>
 * armor &lt;= knee:  dr = drAtKnee * armor / knee
 * armor &gt;  knee:  dr = drAtKnee + (asymptote - drAtKnee) * (armor - knee) / ((armor - knee) + softness)
 * </pre>
 *
 * <p>With {@code knee = 20, drAtKnee = 0.80, asymptote = 0.80} the result is identical to vanilla
 * for every armor value, which is what makes the vanilla preset a safe default.</p>
 */
public final class ArmorCurveMath {

    /** Vanilla {@code CombatRules.MAX_ARMOR}. */
    public static final float VANILLA_ARMOR_CAP = 20.0F;
    /** Vanilla {@code CombatRules.ARMOR_PROTECTION_DIVIDER}. */
    public static final float VANILLA_DIVIDER = 25.0F;
    /** Vanilla damage reduction at the 20-point cap. */
    public static final float VANILLA_DR_AT_CAP = 0.80F;
    /** Vanilla {@code CombatRules.BASE_ARMOR_TOUGHNESS}. */
    public static final float BASE_ARMOR_TOUGHNESS = 2.0F;
    /** Vanilla {@code CombatRules.MIN_ARMOR_RATIO}. */
    public static final float MIN_ARMOR_RATIO = 0.2F;
    /** Hard safety ceiling: no configuration may produce full immunity. */
    public static final float ABSOLUTE_MAX_DR = 0.99F;

    private ArmorCurveMath() {}

    /**
     * A resolved curve. All fields are already sanitized: {@code knee > 0},
     * {@code 0 <= drAtKnee <= asymptote <= 1}, {@code softness > 0}.
     *
     * <p>{@code softness <= 0} means "auto": the tail starts with the same slope the linear
     * segment ends with, so the curve has no visible kink at the knee.</p>
     */
    public record Curve(float knee, float drAtKnee, float asymptote, float softness) {

        public Curve {
            knee = Math.max(0.01F, knee);
            drAtKnee = clamp(drAtKnee, 0.0F, 1.0F);
            asymptote = clamp(asymptote, drAtKnee, 1.0F);
            softness = softness > 0.0F ? softness : autoSoftness(knee, drAtKnee, asymptote);
        }

        /** Slope-continuous softening: {@code d(dr)/d(armor)} matches at the knee. */
        private static float autoSoftness(float knee, float drAtKnee, float asymptote) {
            if (drAtKnee <= 0.0F) {
                return Math.max(0.01F, knee);
            }
            return Math.max(0.01F, (asymptote - drAtKnee) * knee / drAtKnee);
        }

        /** The curve with no tail at all — exactly vanilla up to the knee and flat after it. */
        public static Curve vanilla() {
            return new Curve(VANILLA_ARMOR_CAP, VANILLA_DR_AT_CAP, VANILLA_DR_AT_CAP, 1.0F);
        }
    }

    /**
     * Damage reduction for a given effective armor value.
     *
     * @param curve         resolved curve
     * @param effectiveArmor armor after penetration, see {@link #effectiveArmor}
     * @return reduction in {@code [0, 1]}, monotone non-decreasing in armor
     */
    public static float damageReduction(Curve curve, float effectiveArmor) {
        float armor = Math.max(0.0F, effectiveArmor);
        if (armor <= curve.knee()) {
            return curve.drAtKnee() * armor / curve.knee();
        }
        float excess = armor - curve.knee();
        return curve.drAtKnee()
                + (curve.asymptote() - curve.drAtKnee()) * excess / (excess + curve.softness());
    }

    /**
     * Vanilla reduction for the same effective armor: {@code min(armor, 20) / 25}.
     * Used as the reference curve in the preview and as the divisor when recovering the
     * enchantment/breach modifier.
     */
    public static float vanillaReduction(float effectiveArmor) {
        return clamp(Math.min(Math.max(0.0F, effectiveArmor), VANILLA_ARMOR_CAP) / VANILLA_DIVIDER,
                0.0F, VANILLA_DR_AT_CAP);
    }

    /**
     * Effective armor after the incoming hit penetrates part of it.
     *
     * <p>Identical to vanilla except that the upper bound stays at the actual armor value instead
     * of 20, which is what lets values above the vanilla cap contribute at all.</p>
     */
    public static float effectiveArmor(float armor, float damage, float toughness) {
        float safeArmor = Math.max(0.0F, armor);
        float safeDamage = Math.max(0.0F, damage);
        float toughnessFactor = BASE_ARMOR_TOUGHNESS + Math.max(0.0F, toughness) / 4.0F;
        return clamp(safeArmor - safeDamage / toughnessFactor, safeArmor * MIN_ARMOR_RATIO, safeArmor);
    }

    /**
     * Final damage after armor for the given curve.
     *
     * <p>{@code vanillaDamage} is what {@code CombatRules.getDamageAfterAbsorb} already returned.
     * Its ratio to the raw vanilla reduction carries the enchantment armor-effectiveness modifier
     * (Breach and friends), so applying that ratio to the curve keeps those effects working
     * instead of reimplementing {@code EnchantmentHelper} here.</p>
     *
     * @param damage        incoming damage
     * @param armor         total armor attribute value
     * @param toughness     total armor toughness attribute value
     * @param vanillaDamage result already produced by vanilla
     * @param curve         resolved curve
     * @return final damage, never negative and never zero for positive incoming damage
     */
    public static float applyCurve(float damage, float armor, float toughness, float vanillaDamage,
                                   Curve curve) {
        if (damage <= 0.0F
                || !Float.isFinite(damage)
                || !Float.isFinite(vanillaDamage)
                || !Float.isFinite(armor)
                || !Float.isFinite(toughness)) {
            return vanillaDamage;
        }

        float effective = effectiveArmor(armor, damage, toughness);
        float referenceReduction = vanillaReduction(effective);
        if (referenceReduction <= 0.0F) {
            return vanillaDamage;
        }

        float vanillaApplied = clamp(1.0F - vanillaDamage / damage, 0.0F, 1.0F);
        float effectivenessRatio = vanillaApplied / referenceReduction;
        float curveReduction = damageReduction(curve, effective);
        float finalReduction = clamp(curveReduction * effectivenessRatio, 0.0F, ABSOLUTE_MAX_DR);

        return clamp(damage * (1.0F - finalReduction), 0.0F, damage);
    }

    /** True when the curve reproduces vanilla exactly, so the mixin can stay out of the way. */
    public static boolean isVanillaEquivalent(Curve curve) {
        return Math.abs(curve.knee() - VANILLA_ARMOR_CAP) < 1.0E-4F
                && Math.abs(curve.drAtKnee() - VANILLA_DR_AT_CAP) < 1.0E-4F
                && Math.abs(curve.asymptote() - VANILLA_DR_AT_CAP) < 1.0E-4F;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
