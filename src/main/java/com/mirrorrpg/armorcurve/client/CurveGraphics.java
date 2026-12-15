package com.mirrorrpg.armorcurve.client;

import net.minecraft.client.gui.Font;

/** Thin drawing surface so the shared screen code runs on both the 26.x and 1.21.1 GUI APIs. */
interface CurveGraphics {

    void fill(int x0, int y0, int x1, int y1, int color);

    void outline(int x, int y, int width, int height, int color);

    void text(Font font, String text, int x, int y, int color);

    default void verticalLine(int x, int y0, int y1, int color) {
        fill(x, y0, x + 1, y1, color);
    }

    default void horizontalLine(int x0, int x1, int y, int color) {
        fill(x0, y, x1, y + 1, color);
    }
}
