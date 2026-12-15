package com.mirrorrpg.armorcurve.client;

import com.mirrorrpg.armorcurve.config.ArmorCurveConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.function.Function;

/** Client API shims for 1.21.1: string key categories, setScreen and PacketDistributor. */
final class ClientCompat {

    private ClientCompat() {}

    static KeyMapping createOpenKeyMapping() {
        return new KeyMapping("key.armorcurve.open", InputConstants.KEY_F8, "key.categories.armorcurve");
    }

    static void registerKeyMapping(RegisterKeyMappingsEvent event, KeyMapping mapping) {
        event.register(mapping);
    }

    static Screen currentScreen(Minecraft minecraft) {
        return minecraft.screen;
    }

    static void setScreen(Minecraft minecraft, Screen screen) {
        minecraft.setScreen(screen);
    }

    static void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    static void setWidgetVisible(AbstractWidget widget, boolean visible) {
        widget.visible = visible;
    }

    static CycleButton<ArmorCurveConfig.Preset> createPresetButton(
            Function<ArmorCurveConfig.Preset, Component> labeler,
            ArmorCurveConfig.Preset initial, int x, int y, int width, int height,
            Component title, CycleButton.OnValueChange<ArmorCurveConfig.Preset> onChange) {
        return CycleButton.<ArmorCurveConfig.Preset>builder(labeler)
                .withValues(ArmorCurveConfig.Preset.values())
                .withInitialValue(initial)
                .create(x, y, width, height, title, onChange);
    }
}
