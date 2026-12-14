package com.mirrorrpg.armorcurve.client;

import com.mirrorrpg.armorcurve.ArmorCurveMath;
import com.mirrorrpg.armorcurve.config.ArmorCurveConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Read-only preview of the armor damage-reduction curve.
 *
 * <p>Draws the active curve over the vanilla reference, so the difference is visible at a glance:
 * the vanilla line goes flat at 80% and stops, the curve keeps climbing. The hover readout reports
 * the reduction at a given armor value and how much one more point is worth there.</p>
 *
 * <p>Client-only. Values come from the server-synced config, so in multiplayer the picture matches
 * what the server actually applies.</p>
 */
public final class ArmorCurveScreen extends Screen {

    private static final int PANEL_BG = 0xE6100E0B;
    private static final int PANEL_BORDER = 0xFF3A2F25;
    private static final int GRID_COLOR = 0x33F2E9DC;
    private static final int AXIS_COLOR = 0xFF5E4B38;
    private static final int VANILLA_COLOR = 0xFF6E6A63;
    private static final int CURVE_COLOR = 0xFFD9A74A;
    private static final int CURVE_FILL = 0x22D9A74A;
    private static final int KNEE_COLOR = 0x99B0786A;
    private static final int ASYMPTOTE_COLOR = 0x998A7F72;
    private static final int TEXT_COLOR = 0xFFF2E9DC;
    private static final int MUTED_COLOR = 0xFF8A7F72;
    private static final int GOLD_COLOR = 0xFFD9A74A;
    private static final int ACTIVE_COLOR = 0xFF7BD88F;
    private static final int INACTIVE_COLOR = 0xFFB0786A;

    private static final int MARGIN = 18;
    private static final int AXIS_LEFT = 46;
    private static final int AXIS_BOTTOM = 30;
    private static final int TITLE_HEIGHT = 34;

    private final Screen lastScreen;

    public ArmorCurveScreen(Screen lastScreen) {
        super(Component.translatable("gui.armorcurve.title"));
        this.lastScreen = lastScreen;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        ArmorCurveMath.Curve curve = ArmorCurveConfig.curve();
        boolean active = ArmorCurveConfig.enabled();

        int panelW = Math.min(620, this.width - MARGIN * 2);
        int panelH = Math.min(420, this.height - MARGIN * 2);
        int panelX = (this.width - panelW) / 2;
        int panelY = (this.height - panelH) / 2;

        graphics.fill(panelX, panelY, panelX + panelW, panelY + panelH, PANEL_BG);
        graphics.outline(panelX, panelY, panelW, panelH, PANEL_BORDER);

        int plotX = panelX + AXIS_LEFT;
        int plotY = panelY + TITLE_HEIGHT + 10;
        int plotW = panelW - AXIS_LEFT - MARGIN;
        int plotH = panelH - TITLE_HEIGHT - AXIS_BOTTOM - 10;
        int plotBottom = plotY + plotH;
        if (plotW < 40 || plotH < 40) {
            return;
        }

        float viewMax = viewMaxArmor(curve);

        graphics.text(this.font, Component.translatable("gui.armorcurve.title").getString(),
                panelX + MARGIN, panelY + 10, TEXT_COLOR);
        String status = Component.translatable(active
                ? "gui.armorcurve.status.active"
                : "gui.armorcurve.status.disabled").getString();
        graphics.text(this.font, status, panelX + MARGIN, panelY + 22, active ? ACTIVE_COLOR : INACTIVE_COLOR);

        drawGrid(graphics, plotX, plotY, plotW, plotH, viewMax);
        drawAxes(graphics, plotX, plotY, plotW, plotH, viewMax);

        drawCurve(graphics, curve, plotX, plotY, plotW, plotH, viewMax, CURVE_COLOR, CURVE_FILL, true);
        drawVanilla(graphics, plotX, plotY, plotW, plotH, viewMax);

        drawMarkers(graphics, curve, plotX, plotY, plotW, plotH, viewMax);

        if (mouseX >= plotX && mouseX < plotX + plotW && mouseY >= plotY && mouseY <= plotBottom) {
            drawHover(graphics, curve, plotX, plotY, plotW, plotH, viewMax, mouseX, plotBottom);
        }

        graphics.text(this.font, Component.translatable("gui.armorcurve.hint").getString(),
                panelX + MARGIN, panelY + panelH - 14, MUTED_COLOR);
    }

    private static float viewMaxArmor(ArmorCurveMath.Curve curve) {
        float wanted = Math.max(curve.knee() * 2.0F, 60.0F);
        // Round up to a multiple of 10 so the axis labels stay readable.
        return (float) (Math.ceil(wanted / 10.0) * 10.0);
    }

    private void drawGrid(GuiGraphicsExtractor graphics, int x, int y, int w, int h, float viewMax) {
        for (int armor = 0; armor <= (int) viewMax; armor += 10) {
            int px = x + Math.round(armor / viewMax * w);
            graphics.verticalLine(px, y, y + h, GRID_COLOR);
        }
        for (int pct = 0; pct <= 100; pct += 20) {
            int py = y + h - Math.round(pct / 100.0F * h);
            graphics.horizontalLine(x, x + w, py, GRID_COLOR);
            graphics.text(this.font, pct + "%", x - 30, py - 4, MUTED_COLOR);
        }
    }

    private void drawAxes(GuiGraphicsExtractor graphics, int x, int y, int w, int h, float viewMax) {
        graphics.horizontalLine(x, x + w, y + h, AXIS_COLOR);
        graphics.verticalLine(x, y, y + h, AXIS_COLOR);
        graphics.text(this.font, "0", x - 4, y + h + 6, MUTED_COLOR);
        for (int armor = 0; armor <= (int) viewMax; armor += 10) {
            int px = x + Math.round(armor / viewMax * w);
            graphics.text(this.font, Integer.toString(armor), px - 4, y + h + 6, MUTED_COLOR);
        }
        graphics.text(this.font, Component.translatable("gui.armorcurve.axis_armor").getString(),
                x + w / 2 - 10, y + h + 18, MUTED_COLOR);
    }

    private void drawCurve(GuiGraphicsExtractor graphics, ArmorCurveMath.Curve curve,
                           int x, int y, int w, int h, float viewMax, int color, int fillColor,
                           boolean withFill) {
        int bottom = y + h;
        for (int px = x; px < x + w; px++) {
            float armor = (px - x) / (float) w * viewMax;
            float dr = ArmorCurveMath.damageReduction(curve, armor);
            int py = bottom - Math.round(dr * h);
            if (withFill) {
                graphics.fill(px, py, px + 1, bottom, fillColor);
            }
            graphics.fill(px, py, px + 1, py + 2, color);
        }
    }

    private void drawVanilla(GuiGraphicsExtractor graphics, int x, int y, int w, int h, float viewMax) {
        int bottom = y + h;
        for (int px = x; px < x + w; px += 2) {
            float armor = (px - x) / (float) w * viewMax;
            float dr = ArmorCurveMath.vanillaReduction(armor);
            int py = bottom - Math.round(dr * h);
            graphics.fill(px, py, px + 1, py + 1, VANILLA_COLOR);
        }
    }

    private void drawMarkers(GuiGraphicsExtractor graphics, ArmorCurveMath.Curve curve,
                             int x, int y, int w, int h, float viewMax) {
        int bottom = y + h;
        if (curve.knee() <= viewMax) {
            int px = x + Math.round(curve.knee() / viewMax * w);
            for (int py = y; py < bottom; py += 4) {
                graphics.verticalLine(px, py, Math.min(py + 2, bottom), KNEE_COLOR);
            }
            graphics.text(this.font, "knee " + fmt(curve.knee()),
                    px + 3, y + 2, KNEE_COLOR);
        }
        if (curve.asymptote() > curve.drAtKnee() + 1.0E-4F) {
            int py = bottom - Math.round(curve.asymptote() * h);
            for (int px = x; px < x + w; px += 4) {
                graphics.horizontalLine(px, Math.min(px + 2, x + w), py, ASYMPTOTE_COLOR);
            }
            graphics.text(this.font, fmt(curve.asymptote() * 100.0F) + "%",
                    x + 2, py - 9, ASYMPTOTE_COLOR);
        }
    }

    private void drawHover(GuiGraphicsExtractor graphics, ArmorCurveMath.Curve curve,
                           int x, int y, int w, int h, float viewMax, int mouseX, int bottom) {
        float armor = (mouseX - x) / (float) w * viewMax;
        float dr = ArmorCurveMath.damageReduction(curve, armor);
        float next = ArmorCurveMath.damageReduction(curve, armor + 1.0F);
        float vanilla = ArmorCurveMath.vanillaReduction(armor);

        int py = bottom - Math.round(dr * h);
        graphics.verticalLine(mouseX, y, bottom, 0x66F2E9DC);
        graphics.fill(mouseX - 2, py - 2, mouseX + 2, py + 2, CURVE_COLOR);

        String line1 = Component.translatable("gui.armorcurve.hover.armor",
                Math.round(armor), fmt(dr * 100.0F)).getString();
        String line2 = Component.translatable("gui.armorcurve.hover.gain",
                fmt((next - dr) * 100.0F)).getString();
        String line3 = Component.translatable("gui.armorcurve.hover.vanilla",
                fmt(vanilla * 100.0F)).getString();

        int boxW = Math.max(this.font.width(line1), Math.max(this.font.width(line2), this.font.width(line3))) + 8;
        int boxH = 32;
        int boxX = Math.min(mouseX + 8, x + w - boxW);
        int boxY = Math.max(y, py - boxH - 6);
        graphics.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0xF01A1510);
        graphics.outline(boxX, boxY, boxW, boxH, PANEL_BORDER);
        graphics.text(this.font, line1, boxX + 4, boxY + 4, TEXT_COLOR);
        graphics.text(this.font, line2, boxX + 4, boxY + 14, GOLD_COLOR);
        graphics.text(this.font, line3, boxX + 4, boxY + 24, MUTED_COLOR);
    }

    private static String fmt(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreenAndShow(this.lastScreen);
    }
}
