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

    /** Numbers the VANILLA preset stands for; also the values the editor shows for it. */
    public static final double VANILLA_KNEE = 20.0;
    public static final double VANILLA_DR_AT_KNEE = 0.80;
    /** Numbers the RPG preset stands for; also the values the editor shows for it. */
    public static final double RPG_KNEE = 30.0;
    public static final double RPG_DR_AT_KNEE = 0.80;
    public static final double RPG_ASYMPTOTE = 0.95;

    /** True once the config file has been loaded (false on the main menu before a world starts). */
    public static boolean isLoaded() {
        return SPEC.isLoaded();
    }

    public static boolean enabled() {
        return SPEC.isLoaded() && ENABLED.get();
    }

    public static Preset preset() {
        return SPEC.isLoaded() ? PRESET.get() : Preset.VANILLA;
    }

    public static double maxArmor() {
        return SPEC.isLoaded() ? MAX_ARMOR.get() : 30.0;
    }

    public static double knee() {
        return SPEC.isLoaded() ? KNEE.get() : RPG_KNEE;
    }

    public static double drAtKnee() {
        return SPEC.isLoaded() ? DR_AT_KNEE.get() : RPG_DR_AT_KNEE;
    }

    public static double asymptote() {
        return SPEC.isLoaded() ? ASYMPTOTE.get() : RPG_ASYMPTOTE;
    }

    public static double softness() {
        return SPEC.isLoaded() ? SOFTNESS.get() : 0.0;
    }

    /**
     * Writes the editor's values back to the config file and saves it.
     *
     * <p>Only meaningful while a singleplayer world owns the config; in multiplayer the synced
     * copy is read-only. The numbers are clamped to the spec's own limits so a bad caller cannot
     * produce a config the spec would reject on next load.</p>
     */
    public static void apply(boolean enabled, Preset preset, double knee, double drAtKnee,
                             double asymptote, double softness) {
        if (!SPEC.isLoaded()) {
            return;
        }
        double safeKnee = clamp(knee, 1.0, 10_000.0);
        double safeDr = clamp(drAtKnee, 0.0, 1.0);
        double safeAsymptote = clamp(Math.max(asymptote, safeDr), 0.0, 0.99);
        double safeSoftness = clamp(softness, 0.0, 10_000.0);

        ENABLED.set(enabled);
        PRESET.set(preset);
        KNEE.set(safeKnee);
        DR_AT_KNEE.set(safeDr);
        ASYMPTOTE.set(safeAsymptote);
        SOFTNESS.set(safeSoftness);
        SPEC.save();
    }

    /** The curve the server applies right now. Never null; vanilla when disabled or unloaded. */
    public static ArmorCurveMath.Curve curve() {
        if (!SPEC.isLoaded()) {
            return ArmorCurveMath.Curve.vanilla();
        }
        return switch (PRESET.get()) {
            case VANILLA -> new ArmorCurveMath.Curve(
                    (float) VANILLA_KNEE, (float) VANILLA_DR_AT_KNEE, (float) VANILLA_DR_AT_KNEE, 0.0F);
            case RPG -> new ArmorCurveMath.Curve(
                    (float) RPG_KNEE, (float) RPG_DR_AT_KNEE, (float) RPG_ASYMPTOTE, 0.0F);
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

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
