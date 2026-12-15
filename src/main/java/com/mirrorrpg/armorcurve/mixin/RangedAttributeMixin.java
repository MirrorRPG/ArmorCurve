package com.mirrorrpg.armorcurve.mixin;

import com.mirrorrpg.armorcurve.config.ArmorCurveConfig;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Raises the ceiling of the armor attribute while the mod is enabled.
 *
 * <p>Only {@code attribute.name.armor} is touched. Vanilla clamps values inside
 * {@link RangedAttribute#sanitizeValue(double)} against a private {@code maxValue}, so both the
 * sanitizer and the public getter are widened — otherwise a modifier above 30 is silently cut back
 * to 30 and the curve never sees the extra points.</p>
 */
@Mixin(RangedAttribute.class)
public abstract class RangedAttributeMixin {

    private static final String ARMOR_ID = "attribute.name.armor";
    /** 1.21.1 still prefixes attribute ids with "generic.". */
    private static final String LEGACY_ARMOR_ID = "attribute.name.generic.armor";

    @Shadow
    @Final
    private double maxValue;

    @Inject(method = "sanitizeValue", at = @At("HEAD"), cancellable = true)
    private void armorcurve$sanitizeWithRaisedCap(double value, CallbackInfoReturnable<Double> cir) {
        double cap = armorCap();
        if (cap <= this.maxValue) {
            return;
        }
        RangedAttribute self = (RangedAttribute) (Object) this;
        double min = self.getMinValue();
        cir.setReturnValue(Double.isNaN(value) ? min : Math.max(min, Math.min(cap, value)));
    }

    @Inject(method = "getMaxValue", at = @At("RETURN"), cancellable = true)
    private void armorcurve$getRaisedCap(CallbackInfoReturnable<Double> cir) {
        double cap = armorCap();
        if (cap > this.maxValue) {
            cir.setReturnValue(cap);
        }
    }

    /** Zero means "leave the vanilla ceiling alone". */
    private double armorCap() {
        if (!ArmorCurveConfig.enabled()) {
            return 0.0;
        }
        RangedAttribute self = (RangedAttribute) (Object) this;
        String id = self.getDescriptionId();
        if (!ARMOR_ID.equals(id) && !LEGACY_ARMOR_ID.equals(id)) {
            return 0.0;
        }
        return ArmorCurveConfig.maxArmor();
    }
}
