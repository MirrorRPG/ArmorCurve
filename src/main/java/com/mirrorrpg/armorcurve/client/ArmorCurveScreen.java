package com.mirrorrpg.armorcurve.client;

import com.mirrorrpg.armorcurve.ArmorCurveMath;
import com.mirrorrpg.armorcurve.config.ArmorCurveConfig;
import com.mirrorrpg.armorcurve.network.CurveEditPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

/**
 * Curve preview and editor.
 *
 * <p>The graph draws the draft curve over the vanilla reference, so the difference is visible at
 * a glance: the vanilla line goes flat at 80% and stops, the curve keeps climbing. The hover
 * readout reports the reduction at a given armor value and how much one more point is worth
 * there. The controls on the right edit the draft live; nothing is written to disk until Apply
 * is pressed.</p>
 *
 * <p>Client-only. On a local (singleplayer or LAN host) world the screen edits the config directly
 * and saves it. Connected to a remote server the config is owned by the server: operators
 * (gamemaster command level) and creative players can still edit, and Apply sends the draft to
 * the server, which re-checks permission, saves the config and re-syncs it to everyone. Other
 * players see the synced curve read-only.</p>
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

    private static final int ROW_STEP = 23;
    private static final int WIDGET_HEIGHT = 20;

    private final Screen lastScreen;

    // Draft state: what the editor currently shows and what Apply would write.
    private boolean draftEnabled;
    private ArmorCurveConfig.Preset draftPreset;
    private double draftKnee;
    private double draftDrAtKnee;
    private double draftAsymptote;
    private double draftSoftness;

    private boolean editable;
    private boolean settingsHidden;
    private Button enabledButton;
    private CycleButton<ArmorCurveConfig.Preset> presetButton;
    private CurveSlider kneeSlider;
    private CurveSlider drSlider;
    private CurveSlider asymptoteSlider;
    private CurveSlider softnessSlider;
    private Button applyButton;
    private Button resetButton;
    private Button doneButton;
    private Button settingsToggle;

    public ArmorCurveScreen(Screen lastScreen) {
        super(Component.translatable("gui.armorcurve.title"));
        this.lastScreen = lastScreen;
        loadFromConfig();
    }

    private void loadFromConfig() {
        draftEnabled = ArmorCurveConfig.enabled();
        draftPreset = ArmorCurveConfig.preset();
        if (draftPreset == ArmorCurveConfig.Preset.CUSTOM) {
            draftKnee = ArmorCurveConfig.knee();
            draftDrAtKnee = ArmorCurveConfig.drAtKnee();
            draftAsymptote = ArmorCurveConfig.asymptote();
            draftSoftness = Math.max(0.0, ArmorCurveConfig.softness());
        } else {
            loadPresetNumbers(draftPreset);
        }
    }

    private void loadPresetNumbers(ArmorCurveConfig.Preset preset) {
        switch (preset) {
            case VANILLA -> {
                draftKnee = ArmorCurveConfig.VANILLA_KNEE;
                draftDrAtKnee = ArmorCurveConfig.VANILLA_DR_AT_KNEE;
                draftAsymptote = ArmorCurveConfig.VANILLA_DR_AT_KNEE;
                draftSoftness = 0.0;
            }
            case RPG -> {
                draftKnee = ArmorCurveConfig.RPG_KNEE;
                draftDrAtKnee = ArmorCurveConfig.RPG_DR_AT_KNEE;
                draftAsymptote = ArmorCurveConfig.RPG_ASYMPTOTE;
                draftSoftness = 0.0;
            }
            case CUSTOM -> {
                // Keep the numbers currently on the sliders as the starting point.
            }
        }
    }

    private ArmorCurveMath.Curve draftCurve() {
        return new ArmorCurveMath.Curve(
                (float) draftKnee, (float) draftDrAtKnee, (float) draftAsymptote, (float) draftSoftness);
    }

    private boolean canEdit(Minecraft minecraft) {
        if (minecraft == null || !ArmorCurveConfig.isLoaded()) {
            return false;
        }
        if (minecraft.hasSingleplayerServer()) {
            // The host owns the integrated server's config, published to LAN or not.
            return true;
        }
        // Remote server: mirror its rule so the controls are active only when the request will pass.
        var player = minecraft.player;
        return player != null
                && (player.isCreative() || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
    }

    @Override
    protected void init() {
        editable = canEdit(this.minecraft);
        Layout l = layout();
        int rowY = l.ctrlY();

        enabledButton = Button.builder(enabledLabel(), button -> {
            if (!editable) {
                return;
            }
            draftEnabled = !draftEnabled;
            refreshControls();
        }).bounds(l.ctrlX(), rowY, l.ctrlW(), WIDGET_HEIGHT).build();
        addRenderableWidget(enabledButton);
        rowY += ROW_STEP;

        presetButton = CycleButton.<ArmorCurveConfig.Preset>builder(ArmorCurveScreen::presetLabel, draftPreset)
                .withValues(ArmorCurveConfig.Preset.values())
                .create(l.ctrlX(), rowY, l.ctrlW(), WIDGET_HEIGHT,
                        Component.translatable("gui.armorcurve.preset"),
                        (button, value) -> {
                            if (!editable) {
                                return;
                            }
                            draftPreset = value;
                            if (value != ArmorCurveConfig.Preset.CUSTOM) {
                                loadPresetNumbers(value);
                                syncSliders();
                            }
                            refreshControls();
                        });
        addRenderableWidget(presetButton);
        rowY += ROW_STEP;

        kneeSlider = new CurveSlider(l.ctrlX(), rowY, l.ctrlW(), WIDGET_HEIGHT, 1.0, 100.0, 1.0, draftKnee,
                value -> Component.translatable("gui.armorcurve.slider.knee",
                        Integer.toString((int) Math.round(value))),
                value -> {
                    draftKnee = value;
                    markCustom();
                });
        addRenderableWidget(kneeSlider);
        rowY += ROW_STEP;

        drSlider = new CurveSlider(l.ctrlX(), rowY, l.ctrlW(), WIDGET_HEIGHT, 0.0, 0.99, 0.01, draftDrAtKnee,
                value -> Component.translatable("gui.armorcurve.slider.dr_at_knee",
                        Integer.toString((int) Math.round(value * 100.0))),
                value -> {
                    draftDrAtKnee = value;
                    if (draftAsymptote < draftDrAtKnee) {
                        draftAsymptote = draftDrAtKnee;
                        if (asymptoteSlider != null) {
                            asymptoteSlider.setModelValue(draftAsymptote);
                        }
                    }
                    markCustom();
                });
        addRenderableWidget(drSlider);
        rowY += ROW_STEP;

        asymptoteSlider = new CurveSlider(l.ctrlX(), rowY, l.ctrlW(), WIDGET_HEIGHT, 0.0, 0.99, 0.01, draftAsymptote,
                value -> Component.translatable("gui.armorcurve.slider.asymptote",
                        Integer.toString((int) Math.round(value * 100.0))),
                value -> {
                    draftAsymptote = value;
                    if (draftDrAtKnee > draftAsymptote) {
                        draftDrAtKnee = draftAsymptote;
                        if (drSlider != null) {
                            drSlider.setModelValue(draftDrAtKnee);
                        }
                    }
                    markCustom();
                });
        addRenderableWidget(asymptoteSlider);
        rowY += ROW_STEP;

        softnessSlider = new CurveSlider(l.ctrlX(), rowY, l.ctrlW(), WIDGET_HEIGHT, 0.0, 200.0, 1.0, draftSoftness,
                value -> value <= 0.0
                        ? Component.translatable("gui.armorcurve.slider.softness.auto")
                        : Component.translatable("gui.armorcurve.slider.softness",
                                Integer.toString((int) Math.round(value))),
                value -> {
                    draftSoftness = value;
                    markCustom();
                });
        addRenderableWidget(softnessSlider);
        rowY += ROW_STEP;

        int gap = 4;
        int buttonW = Math.max(36, (l.ctrlW() - gap * 2) / 3);
        applyButton = Button.builder(Component.translatable("gui.armorcurve.button.apply"), button -> applyDraft())
                .bounds(l.ctrlX(), rowY, buttonW, WIDGET_HEIGHT).build();
        addRenderableWidget(applyButton);
        resetButton = Button.builder(Component.translatable("gui.armorcurve.button.reset"), button -> resetDraft())
                .bounds(l.ctrlX() + buttonW + gap, rowY, buttonW, WIDGET_HEIGHT).build();
        addRenderableWidget(resetButton);
        doneButton = Button.builder(Component.translatable("gui.armorcurve.button.done"), button -> onClose())
                .bounds(l.ctrlX() + (buttonW + gap) * 2, rowY, l.ctrlW() - (buttonW + gap) * 2, WIDGET_HEIGHT).build();
        addRenderableWidget(doneButton);

        settingsToggle = Button.builder(settingsToggleLabel(), button -> toggleSettings())
                .bounds(0, 0, 10, 18).build();
        addRenderableWidget(settingsToggle);

        applySettingsVisibility();
        updateSettingsToggle();
        refreshControls();
    }

    private void toggleSettings() {
        settingsHidden = !settingsHidden;
        applySettingsVisibility();
        updateSettingsToggle();
    }

    private void applySettingsVisibility() {
        boolean show = !settingsHidden;
        for (AbstractWidget widget : new AbstractWidget[] {
                enabledButton, presetButton, kneeSlider, drSlider, asymptoteSlider,
                softnessSlider, applyButton, resetButton, doneButton}) {
            if (widget != null) {
                widget.visible = show;
            }
        }
    }

    private Component settingsToggleLabel() {
        return Component.translatable(settingsHidden
                ? "gui.armorcurve.button.show_settings"
                : "gui.armorcurve.button.hide_settings");
    }

    private void updateSettingsToggle() {
        if (settingsToggle == null) {
            return;
        }
        settingsToggle.setMessage(settingsToggleLabel());
        int textWidth = Math.max(
                this.font.width(Component.translatable("gui.armorcurve.button.hide_settings")),
                this.font.width(Component.translatable("gui.armorcurve.button.show_settings")));
        int width = textWidth + 16;
        Layout l = layout();
        settingsToggle.setWidth(width);
        settingsToggle.setX(l.panelX() + l.panelW() - 12 - width);
        settingsToggle.setY(l.panelY() + 5);
    }

    private void markCustom() {
        if (draftPreset != ArmorCurveConfig.Preset.CUSTOM) {
            draftPreset = ArmorCurveConfig.Preset.CUSTOM;
            if (presetButton != null) {
                presetButton.setValue(ArmorCurveConfig.Preset.CUSTOM);
            }
        }
        refreshControls();
    }

    private void syncSliders() {
        if (kneeSlider != null) {
            kneeSlider.setModelValue(draftKnee);
        }
        if (drSlider != null) {
            drSlider.setModelValue(draftDrAtKnee);
        }
        if (asymptoteSlider != null) {
            asymptoteSlider.setModelValue(draftAsymptote);
        }
        if (softnessSlider != null) {
            softnessSlider.setModelValue(draftSoftness);
        }
    }

    private void refreshControls() {
        if (enabledButton != null) {
            enabledButton.setMessage(enabledLabel());
        }
        if (presetButton != null && presetButton.getValue() != draftPreset) {
            presetButton.setValue(draftPreset);
        }
        boolean canEdit = editable;
        if (enabledButton != null) {
            enabledButton.active = canEdit;
        }
        if (presetButton != null) {
            presetButton.active = canEdit;
        }
        if (kneeSlider != null) {
            kneeSlider.active = canEdit;
        }
        if (drSlider != null) {
            drSlider.active = canEdit;
        }
        if (asymptoteSlider != null) {
            asymptoteSlider.active = canEdit;
        }
        if (softnessSlider != null) {
            softnessSlider.active = canEdit;
        }
        if (applyButton != null) {
            applyButton.active = canEdit && isDirty();
        }
        if (resetButton != null) {
            resetButton.active = canEdit && !isDefaultDraft();
        }
    }

    private boolean isDirty() {
        if (draftEnabled != ArmorCurveConfig.enabled()) {
            return true;
        }
        if (draftPreset != ArmorCurveConfig.preset()) {
            return true;
        }
        if (draftPreset != ArmorCurveConfig.Preset.CUSTOM) {
            return false;
        }
        return Math.abs(draftKnee - ArmorCurveConfig.knee()) > 1.0E-3
                || Math.abs(draftDrAtKnee - ArmorCurveConfig.drAtKnee()) > 1.0E-4
                || Math.abs(draftAsymptote - ArmorCurveConfig.asymptote()) > 1.0E-4
                || Math.abs(draftSoftness - Math.max(0.0, ArmorCurveConfig.softness())) > 1.0E-3;
    }

    private boolean isDefaultDraft() {
        return !draftEnabled
                && draftPreset == ArmorCurveConfig.Preset.RPG
                && Math.abs(draftKnee - ArmorCurveConfig.RPG_KNEE) < 1.0E-3
                && Math.abs(draftDrAtKnee - ArmorCurveConfig.RPG_DR_AT_KNEE) < 1.0E-4
                && Math.abs(draftAsymptote - ArmorCurveConfig.RPG_ASYMPTOTE) < 1.0E-4
                && Math.abs(draftSoftness) < 1.0E-3;
    }

    private void applyDraft() {
        if (!editable) {
            return;
        }
        if (this.minecraft != null && this.minecraft.hasSingleplayerServer()) {
            ArmorCurveConfig.apply(draftEnabled, draftPreset, draftKnee, draftDrAtKnee, draftAsymptote, draftSoftness);
        } else {
            ClientPacketDistributor.sendToServer(new CurveEditPayload(
                    draftEnabled, draftPreset.name(), draftKnee, draftDrAtKnee, draftAsymptote, draftSoftness));
        }
        refreshControls();
    }

    private void resetDraft() {
        draftEnabled = false;
        draftPreset = ArmorCurveConfig.Preset.RPG;
        loadPresetNumbers(ArmorCurveConfig.Preset.RPG);
        syncSliders();
        refreshControls();
    }

    private Component enabledLabel() {
        return Component.translatable(draftEnabled
                ? "gui.armorcurve.enabled.on"
                : "gui.armorcurve.enabled.off");
    }

    private static Component presetLabel(ArmorCurveConfig.Preset preset) {
        return Component.translatable("gui.armorcurve.preset." + preset.name().toLowerCase(Locale.ROOT));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        Layout l = layout();
        ArmorCurveMath.Curve curve = draftCurve();

        graphics.fill(l.panelX(), l.panelY(), l.panelX() + l.panelW(), l.panelY() + l.panelH(), PANEL_BG);
        graphics.outline(l.panelX(), l.panelY(), l.panelW(), l.panelH(), PANEL_BORDER);

        graphics.text(this.font, Component.translatable("gui.armorcurve.title").getString(),
                l.panelX() + 12, l.panelY() + 8, TEXT_COLOR);
        graphics.text(this.font, statusText(), l.panelX() + 12, l.panelY() + 19, statusColor());

        int plotX = l.plotX();
        int plotY = l.plotY();
        int plotW = l.plotW();
        int plotH = l.plotH();
        int plotBottom = plotY + plotH;
        if (plotW >= 40 && plotH >= 40) {
            float viewMax = viewMaxArmor(curve);
            drawGrid(graphics, plotX, plotY, plotW, plotH, viewMax);
            drawAxes(graphics, plotX, plotY, plotW, plotH, viewMax);
            drawCurve(graphics, curve, plotX, plotY, plotW, plotH, viewMax, CURVE_COLOR, CURVE_FILL, true);
            drawVanilla(graphics, plotX, plotY, plotW, plotH, viewMax);
            drawMarkers(graphics, curve, plotX, plotY, plotW, plotH, viewMax);

            if (mouseX >= plotX && mouseX < plotX + plotW && mouseY >= plotY && mouseY <= plotBottom) {
                drawHover(graphics, curve, plotX, plotY, plotW, plotH, viewMax, mouseX, plotBottom);
            }
        }

        super.extractRenderState(graphics, mouseX, mouseY, a);
    }

    private Component statusText() {
        if (!ArmorCurveConfig.isLoaded()) {
            return Component.translatable("gui.armorcurve.status.not_loaded");
        }
        if (!editable) {
            return Component.translatable("gui.armorcurve.status.no_permission");
        }
        if (isDirty()) {
            return Component.translatable("gui.armorcurve.status.unapplied");
        }
        return Component.translatable(ArmorCurveConfig.enabled()
                ? "gui.armorcurve.status.active"
                : "gui.armorcurve.status.disabled");
    }

    private int statusColor() {
        if (!ArmorCurveConfig.isLoaded() || !editable) {
            return MUTED_COLOR;
        }
        if (isDirty()) {
            return GOLD_COLOR;
        }
        return ArmorCurveConfig.enabled() ? ACTIVE_COLOR : INACTIVE_COLOR;
    }

    @Override
    public void tick() {
        boolean nowEditable = canEdit(this.minecraft);
        boolean applyShouldBeActive = nowEditable && isDirty();
        if (nowEditable != editable || (applyButton != null && applyButton.active != applyShouldBeActive)) {
            editable = nowEditable;
            refreshControls();
        }
    }

    private float viewMaxArmor(ArmorCurveMath.Curve curve) {
        if (settingsHidden) {
            return 100.0F;
        }
        float wanted = Math.max(curve.knee() * 2.0F, 60.0F);
        // Round up to a multiple of 10 so the axis labels stay readable.
        return (float) (Math.ceil(wanted / 10.0) * 10.0);
    }

    private int gridStep(float viewMax) {
        return viewMax > 120.0F ? 20 : 10;
    }

    private void drawGrid(GuiGraphicsExtractor graphics, int x, int y, int w, int h, float viewMax) {
        int step = gridStep(viewMax);
        for (int armor = 0; armor <= (int) viewMax; armor += step) {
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
        int step = gridStep(viewMax);
        graphics.horizontalLine(x, x + w, y + h, AXIS_COLOR);
        graphics.verticalLine(x, y, y + h, AXIS_COLOR);
        graphics.text(this.font, "0", x - 4, y + h + 6, MUTED_COLOR);
        for (int armor = step; armor <= (int) viewMax; armor += step) {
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

    private Layout layout() {
        int margin = 8;
        int panelW = Math.min(760, Math.max(280, this.width - margin * 2));
        int panelH = Math.min(460, Math.max(200, this.height - margin * 2));
        int panelX = (this.width - panelW) / 2;
        int panelY = (this.height - panelH) / 2;
        int pad = 12;
        int headerH = 30;
        int ctrlW = Math.min(250, Math.max(150, panelW / 3));
        int ctrlX = panelX + panelW - pad - ctrlW;
        int ctrlY = panelY + headerH;
        int plotX = panelX + 42;
        int plotY = panelY + headerH + 8;
        int plotRight = settingsHidden ? panelX + panelW - pad : ctrlX - 10;
        int plotBottom = panelY + panelH - 28;
        return new Layout(panelX, panelY, panelW, panelH,
                plotX, plotY, plotRight - plotX, plotBottom - plotY,
                ctrlX, ctrlY, ctrlW);
    }

    private record Layout(int panelX, int panelY, int panelW, int panelH,
                          int plotX, int plotY, int plotW, int plotH,
                          int ctrlX, int ctrlY, int ctrlW) {}

    /** Slider that maps its 0..1 handle position onto a model range with a fixed step. */
    private static final class CurveSlider extends AbstractSliderButton {

        private final double min;
        private final double max;
        private final double step;
        private final DoubleFunction<Component> formatter;
        private final DoubleConsumer onChange;

        CurveSlider(int x, int y, int width, int height, double min, double max, double step,
                    double initial, DoubleFunction<Component> formatter, DoubleConsumer onChange) {
            super(x, y, width, height, Component.empty(), toNormalized(initial, min, max));
            this.min = min;
            this.max = max;
            this.step = step;
            this.formatter = formatter;
            this.onChange = onChange;
            this.updateMessage();
        }

        double modelValue() {
            double raw = min + this.value * (max - min);
            double clamped = Math.max(min, Math.min(max, raw));
            double snapped = min + Math.round((clamped - min) / step) * step;
            return Math.max(min, Math.min(max, snapped));
        }

        /** Moves the handle without firing the change callback (used when a preset is loaded). */
        void setModelValue(double model) {
            this.value = toNormalized(model, min, max);
            this.updateMessage();
        }

        private static double toNormalized(double model, double min, double max) {
            if (max <= min) {
                return 0.0;
            }
            return Math.max(0.0, Math.min(1.0, (model - min) / (max - min)));
        }

        @Override
        protected void updateMessage() {
            this.setMessage(this.formatter.apply(modelValue()));
        }

        @Override
        protected void applyValue() {
            double snapped = modelValue();
            this.value = toNormalized(snapped, min, max);
            this.onChange.accept(snapped);
        }
    }
}
