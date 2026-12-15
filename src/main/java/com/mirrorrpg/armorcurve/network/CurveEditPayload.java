package com.mirrorrpg.armorcurve.network;

import com.mirrorrpg.armorcurve.ArmorCurve;
import com.mirrorrpg.armorcurve.config.ArmorCurveConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client request to change the curve on a server that owns the config.
 *
 * <p>The client only sends this from the editor's Apply button when connected to a remote server.
 * The server re-checks permission itself — being an operator (gamemaster command level) or being
 * in creative mode — and ignores the request otherwise, so a modified client cannot bypass the
 * rule. Saving the config on the server fires the reloading event NeoForge listens to, which
 * re-syncs the new file to every connected client.</p>
 */
public record CurveEditPayload(
        boolean enabled,
        String preset,
        double knee,
        double drAtKnee,
        double asymptote,
        double softness
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<CurveEditPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ArmorCurve.MODID, "edit_curve"));

    public static final StreamCodec<ByteBuf, CurveEditPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, CurveEditPayload::enabled,
            ByteBufCodecs.STRING_UTF8, CurveEditPayload::preset,
            ByteBufCodecs.DOUBLE, CurveEditPayload::knee,
            ByteBufCodecs.DOUBLE, CurveEditPayload::drAtKnee,
            ByteBufCodecs.DOUBLE, CurveEditPayload::asymptote,
            ByteBufCodecs.DOUBLE, CurveEditPayload::softness,
            CurveEditPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CurveEditPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) {
                return;
            }
            if (!mayEdit(sender)) {
                return;
            }
            ArmorCurveConfig.Preset preset;
            try {
                preset = ArmorCurveConfig.Preset.valueOf(payload.preset());
            } catch (IllegalArgumentException e) {
                return;
            }
            ArmorCurveConfig.apply(payload.enabled(), preset, payload.knee(), payload.drAtKnee(),
                    payload.asymptote(), payload.softness());
        });
    }

    /** Operators (gamemaster command level) and creative players may change the server curve. */
    private static boolean mayEdit(ServerPlayer player) {
        return player.isCreative() || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }
}
