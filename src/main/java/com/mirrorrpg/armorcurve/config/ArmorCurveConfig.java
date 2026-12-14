package com.mirrorrpg.armorcurve.config;

import com.mirrorrpg.armorcurve.ArmorCurveMath;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server configuration: {@code config/armorcurve-server.toml}.
 *
 * <p>Registered as {@link net.neoforged.fml.config.ModConfig.Type#SERVER} because the damage
 * formula runs on the server and clients must see the same numbers. NeoForge syncs this file to
 * every client on login, so the in-game curve preview always shows what the server applies.</p>
 *
 * <p>Defaults are deliberately inert: {@code enabled = false} means the mod changes nothing until
 * it is asked to, so it can be dropped into an existing pack without rebalancing it.</p>
 */
public final class ArmorCurveConfig {

    /** Ready-made shapes. {@link #CUSTOM} reads the four numbers below. */
    public enum Preset {
        /** Exactly vanilla: linear to 20 points, then flat at 80%. */
        VANILLA,
        /** Linear to the vanilla attribute ceiling (30), then a smooth tail to 95%. */
        RPG,
        /** Whatever the four numbers say. */
        CUSTOM
    }

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.EnumValue<Preset> PRESET;
    public static final ModConfigSpec.DoubleValue MAX_ARMOR;
    public static final ModConfigSpec.DoubleValue KNEE;
    public static final ModConfigSpec.DoubleValue DR_AT_KNEE;
    public static final ModConfigSpec.DoubleValue ASYMPTOTE;
    public static final ModConfigSpec.DoubleValue SOFTNESS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Armor damage reduction curve",
                        "Vanilla clamps armor reduction at 20 points, so armor above 20 does nothing.",
                        "This replaces the clamp with one curve over the whole range.")
                .push("curve");

        ENABLED = builder
                .comment("Master switch. While false the mod is a no-op and vanilla math is untouched.")
                .define("enabled", false);

        PRESET = builder
                .comment("VANILLA - identical to vanilla (safe default).",
                        "RPG     - linear up to the vanilla attribute ceiling of 30, smooth tail to 95%.",
                        "CUSTOM  - use knee, drAtKnee, asymptote and softness below.")
                .defineEnum("preset", Preset.RPG);

        MAX_ARMOR = builder
                .comment("Armor attribute ceiling while the mod is enabled.",
                        "Vanilla caps the attribute at 30; raise this to let gear above 30 count.")
                .defineInRange("maxArmor", 1024.0, 30.0, 1_000_000.0);

        KNEE = builder
                .comment("End of the linear segment. CUSTOM only.",
                        "20 reproduces vanilla; 30 covers the whole vanilla attribute range.")
                .defineInRange("knee", 30.0, 1.0, 10_000.0);

        DR_AT_KNEE = builder
                .comment("Damage reduction at the knee, 0.80 = 80%. CUSTOM only.")
                .defineInRange("drAtKnee", 0.80, 0.0, 1.0);

        ASYMPTOTE = builder
                .comment("Ceiling the tail approaches. Never below drAtKnee. CUSTOM only.")
                .defineInRange("asymptote", 0.95, 0.0, 0.99);

        SOFTNESS = builder
                .comment("How fast the tail saturates. CUSTOM only.",
                        "0 or negative = auto: the tail starts with the slope the linear segment ends with,",
                        "so there is no kink at the knee.")
                .defineInRange("softness", 0.0, -1.0, 10_000.0);

        builder.pop();
        SPEC = builder.build();
    }

    private ArmorCurveConfig() {}

    public static boolean enabled() {
        return SPEC.isLoaded() && ENABLED.get();
    }

    public static Preset preset() {
        return SPEC.isLoaded() ? PRESET.get() : Preset.VANILLA;
    }

    public static double maxArmor() {
        return SPEC.isLoaded() ? MAX_ARMOR.get() : 30.0;
    }

    /** The curve the server applies right now. Never null; vanilla when disabled or unloaded. */
    public static ArmorCurveMath.Curve curve() {
        if (!SPEC.isLoaded()) {
            return ArmorCurveMath.Curve.vanilla();
        }
        return switch (PRESET.get()) {
            case VANILLA -> ArmorCurveMath.Curve.vanilla();
            case RPG -> new ArmorCurveMath.Curve(30.0F, 0.80F, 0.95F, 0.0F);
            case CUSTOM -> new ArmorCurveMath.Curve(
                    KNEE.get().floatValue(),
                    DR_AT_KNEE.get().floatValue(),
                    ASYMPTOTE.get().floatValue(),
                    SOFTNESS.get().floatValue());
        };
    }

    /** The curve currently in effect: vanilla whenever the master switch is off. */
    public static ArmorCurveMath.Curve activeCurve() {
        return enabled() ? curve() : ArmorCurveMath.Curve.vanilla();
    }
}
