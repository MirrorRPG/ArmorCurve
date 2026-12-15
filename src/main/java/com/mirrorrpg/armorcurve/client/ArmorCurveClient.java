package com.mirrorrpg.armorcurve.client;

import com.mirrorrpg.armorcurve.ArmorCurve;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client wiring: one keybind that opens the curve preview.
 *
 * <p>Client-only. Nothing here is referenced from a class a dedicated server loads.</p>
 */
public final class ArmorCurveClient {

    public static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(ArmorCurve.MODID, "armorcurve"));

    public static final KeyMapping OPEN_CURVE = new KeyMapping(
            "key.armorcurve.open",
            InputConstants.KEY_F8,
            CATEGORY);

    private ArmorCurveClient() {}

    public static void init(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener(ArmorCurveClient::registerKeyMappings);
        gameBus.addListener(ArmorCurveClient::onClientTick);
    }

    /** Makes the mod list's Config button open the curve editor. */
    public static void registerConfigScreen(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (modContainer, modListScreen) -> new ArmorCurveScreen(modListScreen));
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(OPEN_CURVE);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (OPEN_CURVE.consumeClick()) {
            if (minecraft.gui.screen() == null) {
                minecraft.setScreenAndShow(new ArmorCurveScreen(null));
            }
        }
    }
}
