package com.mirrorrpg.armorcurve.mixin;

import com.mirrorrpg.armorcurve.ArmorCurveMath;
import com.mirrorrpg.armorcurve.config.ArmorCurveConfig;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces the vanilla armor reduction clamp with the configured curve.
 *
 * <p>Injected at {@code RETURN} rather than at {@code HEAD}: the vanilla result already contains
 * the enchantment armor-effectiveness modifier (Breach and friends), and
 * {@link ArmorCurveMath#applyCurve} carries that modifier over as a ratio instead of
 * reimplementing {@code EnchantmentHelper} here. Another mod that mixes into the same method keeps
 * working, because the injection does not cancel the vanilla body.</p>
 */
@Mixin(CombatRules.class)
public abstract class CombatRulesMixin {

    @Inject(method = "getDamageAfterAbsorb", at = @At("RETURN"), cancellable = true)
    private static void armorcurve$applyCurve(LivingEntity victim, float damage, DamageSource source,
                                              float totalArmor, float armorToughness,
                                              CallbackInfoReturnable<Float> cir) {
        if (!ArmorCurveConfig.enabled()) {
            return;
        }
        ArmorCurveMath.Curve curve = ArmorCurveConfig.curve();
        if (ArmorCurveMath.isVanillaEquivalent(curve)) {
            return;
        }
        cir.setReturnValue(ArmorCurveMath.applyCurve(
                damage, totalArmor, armorToughness, cir.getReturnValue(), curve));
    }
}
