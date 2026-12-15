package com.mirrorrpg.armorcurve.compat;

import com.mirrorrpg.armorcurve.ArmorCurve;
import com.mirrorrpg.armorcurve.network.CurveEditPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;

/** Version-specific hooks for 1.21.1: ResourceLocation, permission level 2 and server configs. */
public final class PlatformCompat {

    private PlatformCompat() {}

    public static boolean isClient() {
        return FMLEnvironment.dist.isClient();
    }

    public static ModConfig.Type syncedConfigType() {
        return ModConfig.Type.SERVER;
    }

    /** Operators (permission level 2) and creative players may change the server curve. */
    public static boolean mayEdit(Player player) {
        return player != null && (player.isCreative() || player.hasPermissions(2));
    }

    public static CustomPacketPayload.Type<CurveEditPayload> editCurveType() {
        return new CustomPacketPayload.Type<>(
                ResourceLocation.fromNamespaceAndPath(ArmorCurve.MODID, "edit_curve"));
    }
}
