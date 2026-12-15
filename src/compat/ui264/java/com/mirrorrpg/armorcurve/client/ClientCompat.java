package com.mirrorrpg.armorcurve.client;

import com.mirrorrpg.armorcurve.ArmorCurve;
import com.mirrorrpg.armorcurve.config.ArmorCurveConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.function.Function;

/** Client API shims for 26.4: Identifier key categories, setScreenAndShow and ClientPacketDistributor. */
final class ClientCompat {

    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(ArmorCurve.MODID, "armorcurve"));

    private ClientCompat() {}

    static KeyMapping createOpenKeyMapping() {
        return new KeyMapping("key.armorcurve.open", InputConstants.KEY_F8, CATEGORY);
    }

    static void registerKeyMapping(RegisterKeyMappingsEvent event, KeyMapping mapping) {
        event.registerCategory(CATEGORY);
        event.register(mapping);
    }

    static Screen currentScreen(Minecraft minecraft) {
        return minecraft.gui.screen();
    }

    static void setScreen(Minecraft minecraft, Screen screen) {
        minecraft.setScreenAndShow(screen);
    }

    static void sendToServer(CustomPacketPayload payload) {
        ClientPacketDistributor.sendToServer(payload);
    }

    static void setWidgetVisible(AbstractWidget widget, boolean visible) {
        widget.setVisible(visible);
    }

    static CycleButton<ArmorCurveConfig.Preset> createPresetButton(
            Function<ArmorCurveConfig.Preset, Component> labeler,
            ArmorCurveConfig.Preset initial, int x, int y, int width, int height,
            Component title, CycleButton.OnValueChange<ArmorCurveConfig.Preset> onChange) {
        return CycleButton.<ArmorCurveConfig.Preset>builder(labeler, initial)
                .withValues(ArmorCurveConfig.Preset.values())
                .create(x, y, width, height, title, onChange);
    }
}
