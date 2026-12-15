package com.mirrorrpg.armorcurve.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** 1.21.1 screen shell: forwards the legacy render callbacks into the shared base. */
public final class ArmorCurveScreen extends ArmorCurveScreenBase {

    public ArmorCurveScreen(Screen lastScreen) {
        super(lastScreen);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // The dimmed backdrop is painted in render() before the panel, not over it.
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
        drawScreen(new LegacyCurveGraphics(graphics), mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
