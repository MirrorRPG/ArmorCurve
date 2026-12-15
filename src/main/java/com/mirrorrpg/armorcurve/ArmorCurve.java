package com.mirrorrpg.armorcurve;

import com.mirrorrpg.armorcurve.client.ArmorCurveClient;
import com.mirrorrpg.armorcurve.config.ArmorCurveConfig;
import com.mirrorrpg.armorcurve.network.CurveEditPayload;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;

/**
 * Armor Curve — makes armor above the vanilla ceiling matter.
 *
 * <p>Two mixins and a config. {@code CombatRulesMixin} replaces the vanilla reduction clamp with a
 * configurable curve over the whole armor range; {@code RangedAttributeMixin} raises the armor
 * attribute ceiling so values above 30 can exist at all. The server config is synced to clients,
 * so the in-game preview shows the same numbers the server applies.</p>
 */
@Mod(ArmorCurve.MODID)
public final class ArmorCurve {

    public static final String MODID = "armorcurve";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ArmorCurve(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SYNCED, ArmorCurveConfig.SPEC, "armorcurve-server.toml");
        modEventBus.addListener(ArmorCurve::registerPayloads);

        if (FMLEnvironment.getDist().isClient()) {
            ArmorCurveClient.registerConfigScreen(modContainer);
            ArmorCurveClient.init(modEventBus, NeoForge.EVENT_BUS);
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(
                CurveEditPayload.TYPE,
                CurveEditPayload.STREAM_CODEC,
                CurveEditPayload::handle);
    }
}
