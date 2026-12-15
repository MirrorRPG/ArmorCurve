package com.mirrorrpg.armorcurve.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** 26.4 screen shell: render callbacks no longer take mouse coordinates. */
public final class ArmorCurveScreen extends ArmorCurveScreenBase {

    public ArmorCurveScreen(Screen lastScreen) {
        super(lastScreen);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        drawScreen(new ModernCurveGraphics(graphics), graphics.mouseX(), graphics.mouseY());
        super.extractRenderState(graphics);
    }
}
