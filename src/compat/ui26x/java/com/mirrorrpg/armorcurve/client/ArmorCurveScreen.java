package com.mirrorrpg.armorcurve.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** 26.x screen shell: forwards the 26.x render-state callbacks into the shared base. */
public final class ArmorCurveScreen extends ArmorCurveScreenBase {

    public ArmorCurveScreen(Screen lastScreen) {
        super(lastScreen);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        drawScreen(new ModernCurveGraphics(graphics), mouseX, mouseY);
        super.extractRenderState(graphics, mouseX, mouseY, a);
    }
}
