package com.mirrorrpg.armorcurve.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class ModernCurveGraphics implements CurveGraphics {

    private final GuiGraphicsExtractor graphics;

    ModernCurveGraphics(GuiGraphicsExtractor graphics) {
        this.graphics = graphics;
    }

    @Override
    public void fill(int x0, int y0, int x1, int y1, int color) {
        graphics.fill(x0, y0, x1, y1, color);
    }

    @Override
    public void outline(int x, int y, int width, int height, int color) {
        graphics.outline(x, y, width, height, color);
    }

    @Override
    public void text(Font font, String text, int x, int y, int color) {
        graphics.text(font, text, x, y, color);
    }
}
