package com.mirrorrpg.armorcurve.compat;

import com.mirrorrpg.armorcurve.ArmorCurve;
import com.mirrorrpg.armorcurve.network.CurveEditPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.permissions.Permissions;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;

/** Version-specific hooks. 26.x uses Identifier, permission nodes and synced configs. */
public final class PlatformCompat {

    private PlatformCompat() {}

    public static boolean isClient() {
        return FMLEnvironment.getDist().isClient();
    }

    public static ModConfig.Type syncedConfigType() {
        return ModConfig.Type.SYNCED;
    }

    /** Operators (gamemaster command level) and creative players may change the server curve. */
    public static boolean mayEdit(Player player) {
        return player != null
                && (player.isCreative() || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
    }

    public static CustomPacketPayload.Type<CurveEditPayload> editCurveType() {
        return new CustomPacketPayload.Type<>(
                Identifier.fromNamespaceAndPath(ArmorCurve.MODID, "edit_curve"));
    }
}
