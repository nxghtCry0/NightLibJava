// src/main/java/dev/nightlib/hud/NightHudEditorScreen.java
package dev.nightlib.hud;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.audio.NightSoundSink;
import dev.nightlib.model.NightControl;
import dev.nightlib.model.NightHitRect;
import dev.nightlib.render.BlockIconRenderer;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class NightHudEditorScreen extends Screen {
    private enum GridMode {
        FINE("Fine"),
        THIRDS("Thirds"),
        OFF("Off");

        private final String label;

        GridMode(String label) {
            this.label = label;
        }

        GridMode next() {
            GridMode[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }
    }

    private enum DragSliderKind {
        NONE,
        OPACITY,
        SCALE,
        CUSTOM
    }

    private record PlacedBox(NightHudElement element, NightHitRect rect, float baseW, float baseH) {}
    private record CustomToggleRow(NightControl.Toggle control, NightHitRect rect) {}
    private record CustomSliderRow(NightControl.Slider control, NightHitRect rect, float trackX, float trackW) {}
    private record CustomSelectRow(NightControl.Select control, NightHitRect rect) {}

    private static GridMode savedGridMode = GridMode.FINE;
    private static boolean savedSnapEnabled = true;

    private final NightHudManager hudManager;
    private final Screen parentScreen;
    private final NightSoundSink sounds;
    private final Runnable onSave;

    private final List<PlacedBox> boxes = new ArrayList<>();
    private NightHudElement draggingElement;
    private float dragGrabDX;
    private float dragGrabDY;
    private Float activeSnapX;
    private Float activeSnapY;

    private NightHudElement inspectedElement;
    private float inspectAnchorX;
    private float inspectAnchorY;
    private float inspectAnim;
    private long lastFrameNanos = System.nanoTime();

    private NightHitRect popoverRect = NightHitRect.EMPTY;
    private NightHitRect popoverCloseHit = NightHitRect.EMPTY;
    private NightHitRect visibleRowHit = NightHitRect.EMPTY;
    private NightHitRect opacityRowHit = NightHitRect.EMPTY;
    private float opacityTrackX;
    private float opacityTrackW;
    private NightHitRect scaleRowHit = NightHitRect.EMPTY;
    private float scaleTrackX;
    private float scaleTrackW;
    private NightHitRect centreXBtnHit = NightHitRect.EMPTY;
    private NightHitRect centreYBtnHit = NightHitRect.EMPTY;
    private NightHitRect resetElemBtnHit = NightHitRect.EMPTY;

    private final List<CustomToggleRow> customToggleRows = new ArrayList<>();
    private final List<CustomSliderRow> customSliderRows = new ArrayList<>();
    private final List<CustomSelectRow> customSelectRows = new ArrayList<>();

    private DragSliderKind activeSliderDrag = DragSliderKind.NONE;
    private NightControl.Slider activeCustomSlider;
    private float activeCustomTrackX;
    private float activeCustomTrackW;

    private NightHitRect backBtnHit = NightHitRect.EMPTY;
    private NightHitRect gridBtnHit = NightHitRect.EMPTY;
    private NightHitRect snapBtnHit = NightHitRect.EMPTY;
    private NightHitRect resetBtnHit = NightHitRect.EMPTY;

    public NightHudEditorScreen(
        NightHudManager hudManager,
        Screen parentScreen,
        NightSoundSink sounds,
        Runnable onSave
    ) {
        super(Component.literal("Edit HUD"));
        this.hudManager = hudManager;
        this.parentScreen = parentScreen;
        this.sounds = sounds != null ? sounds : NightSoundSink.SILENT;
        this.onSave = onSave;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (onSave != null) {
            onSave.run();
        }
        minecraft.gui.setScreen(parentScreen);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        graphics.fill(0, 0, width, height, NightColor.argb(108, 9, 11, 16));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        BlockIconRenderer.beginGuiFrame();
        long now = System.nanoTime();
        float dt = Math.clamp(Math.max(0L, now - lastFrameNanos) / 1_000_000_000.0f, 0.0005f, 0.05f);
        lastFrameNanos = now;

        NightTheme theme = hudManager.theme();
        int accent = theme.accentColor();
        boxes.clear();

        inspectAnim = NightRender.approachExp(inspectAnim, inspectedElement != null ? 1.0f : 0.0f, 18.0f, dt);

        renderAlignmentGrid(graphics, accent);

        if (activeSnapX != null) {
            int snapCol = NightColor.multiplyAlpha(accent, 0.88f);
            NightRender.drawLine(graphics, activeSnapX, 0f, activeSnapX, height, 1.3f, snapCol, snapCol, 0.35f);
        }
        if (activeSnapY != null) {
            int snapCol = NightColor.multiplyAlpha(accent, 0.88f);
            NightRender.drawLine(graphics, 0f, activeSnapY, width, activeSnapY, 1.3f, snapCol, snapCol, 0.35f);
        }

        boolean overPopover = inspectedElement != null && popoverRect.contains(mouseX, mouseY);

        for (NightHudElement elem : hudManager.elements()) {
            float baseW = Math.max(48.0f, elem.measureWidth(theme, true));
            float baseH = Math.max(18.0f, elem.measureHeight(theme, true));
            float sw = baseW * elem.scale();
            float sh = baseH * elem.scale();
            float sx = Math.clamp(elem.anchor().computeScreenX(width, sw, elem.offsetX()), 2.0f, Math.max(2.0f, width - sw - 2.0f));
            float sy = Math.clamp(elem.anchor().computeScreenY(height, sh, elem.offsetY()), 2.0f, Math.max(2.0f, height - sh - 2.0f));
            NightHitRect rect = new NightHitRect(sx, sy, sw, sh);
            boxes.add(new PlacedBox(elem, rect, baseW, baseH));

            boolean hovered = (!overPopover && rect.contains(mouseX, mouseY)) || draggingElement == elem;
            boolean selected = inspectedElement == elem || draggingElement == elem;
            boolean visibleInHud = elem.isEnabled() && elem.opacity() > 0.01f;
            float previewAlpha = visibleInHud ? Math.max(0.14f, elem.opacity()) : 0.28f;

            var pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(sx, sy);
            pose.scale(elem.scale(), elem.scale());
            try {
                elem.renderContent(graphics, theme, baseW, baseH, previewAlpha, true);
            } finally {
                pose.popMatrix();
            }

            int borderCol;
            if (selected) {
                borderCol = NightColor.multiplyAlpha(accent, 0.96f);
            } else if (hovered) {
                borderCol = NightColor.argb(225, 240, 245, 255);
            } else if (!visibleInHud) {
                borderCol = NightColor.argb(72, 200, 210, 230);
            } else {
                borderCol = NightColor.argb(98, 220, 228, 245);
            }
            NightRender.drawRoundedBorder(graphics, sx - 2f, sy - 2f, sw + 4f, sh + 4f, 6f, (selected || hovered) ? 1.25f : 0.85f, borderCol);

            if (hovered || selected || !visibleInHud) {
                int opPct = Math.round(elem.opacity() * 100f);
                int scPct = Math.round(elem.scale() * 100f);
                String statusSuffix;
                if (!elem.isEnabled() || opPct == 0) {
                    statusSuffix = "  •  Hidden";
                } else if (opPct < 100) {
                    statusSuffix = String.format(Locale.ROOT, "  •  %d%% size  •  %d%% opacity", scPct, opPct);
                } else {
                    statusSuffix = String.format(Locale.ROOT, "  •  %d%%", scPct);
                }
                String tag = elem.title() + statusSuffix;
                float tw = SatoshiFont.width(tag, 4.6f, SatoshiWeight.SEMIBOLD) + 9f;
                float tx = Math.clamp(sx, 4f, Math.max(4f, width - tw - 4f));
                float ty = sy >= 16f ? (sy - 13.5f) : (sy + sh + 3.5f);
                NightRender.drawRoundedRect(graphics, tx, ty, tw, 11.0f, 5.5f, NightColor.argb(228, 13, 15, 22));
                NightRender.drawRoundedBorder(graphics, tx, ty, tw, 11.0f, 5.5f, 0.75f, selected ? NightColor.multiplyAlpha(accent, 0.75f) : NightColor.argb(54, 255, 255, 255));
                SatoshiFont.drawCentered(
                    graphics, tag, tx + tw * 0.5f, ty + (11.0f - 4.6f) * 0.5f, 4.6f,
                    visibleInHud ? TextGradient.pearl(1f, accent, 0.28f, theme) : TextGradient.mist(0.82f, theme),
                    SatoshiWeight.SEMIBOLD
                );
            }
        }

        renderBottomToolbar(graphics, theme, accent, mouseX, mouseY);

        if (inspectedElement != null) {
            renderInspectorPopover(graphics, theme, accent, mouseX, mouseY, dt);
        } else {
            popoverRect = NightHitRect.EMPTY;
        }
    }

    private void renderAlignmentGrid(GuiGraphicsExtractor graphics, int accent) {
        if (savedGridMode == GridMode.OFF) {
            return;
        }
        float margin = 10.0f;
        int marginCol = NightColor.argb(34, 185, 200, 230);
        NightRender.drawRoundedBorder(graphics, margin, margin, width - margin * 2f, height - margin * 2f, 3f, 0.75f, marginCol);

        float cx = width * 0.5f;
        float cy = height * 0.5f;

        if (savedGridMode == GridMode.FINE) {
            int minorCol = NightColor.argb(14, 195, 210, 240);
            int majorCol = NightColor.argb(28, 205, 220, 248);
            float step = 16.0f;

            for (int i = 1; cx + i * step < width - margin; i++) {
                boolean major = (i % 4) == 0;
                int col = major ? majorCol : minorCol;
                float thickness = major ? 0.8f : 0.6f;
                float xPos = cx + i * step;
                float xNeg = cx - i * step;
                NightRender.drawLine(graphics, xPos, margin, xPos, height - margin, thickness, col, col, 0f);
                NightRender.drawLine(graphics, xNeg, margin, xNeg, height - margin, thickness, col, col, 0f);
            }

            for (int i = 1; cy + i * step < height - margin; i++) {
                boolean major = (i % 4) == 0;
                int col = major ? majorCol : minorCol;
                float thickness = major ? 0.8f : 0.6f;
                float yPos = cy + i * step;
                float yNeg = cy - i * step;
                NightRender.drawLine(graphics, margin, yPos, width - margin, yPos, thickness, col, col, 0f);
                NightRender.drawLine(graphics, margin, yNeg, width - margin, yNeg, thickness, col, col, 0f);
            }
        } else if (savedGridMode == GridMode.THIRDS) {
            int thirdCol = NightColor.argb(30, 205, 220, 248);
            float x1 = width / 3.0f;
            float x2 = width * 2.0f / 3.0f;
            float y1 = height / 3.0f;
            float y2 = height * 2.0f / 3.0f;
            NightRender.drawLine(graphics, x1, margin, x1, height - margin, 0.8f, thirdCol, thirdCol, 0f);
            NightRender.drawLine(graphics, x2, margin, x2, height - margin, 0.8f, thirdCol, thirdCol, 0f);
            NightRender.drawLine(graphics, margin, y1, width - margin, y1, 0.8f, thirdCol, thirdCol, 0f);
            NightRender.drawLine(graphics, margin, y2, width - margin, y2, 0.8f, thirdCol, thirdCol, 0f);
        }

        int axisCol = NightColor.lerp(NightColor.argb(52, 220, 232, 255), NightColor.multiplyAlpha(accent, 0.36f), 0.45f);
        NightRender.drawLine(graphics, cx, 0f, cx, height, 0.95f, axisCol, axisCol, 0f);
        NightRender.drawLine(graphics, 0f, cy, width, cy, 0.95f, axisCol, axisCol, 0f);
        NightRender.drawCircleOutline(graphics, cx, cy, 4.0f, 0.85f, NightColor.multiplyAlpha(accent, 0.50f));
    }

    private void renderBottomToolbar(GuiGraphicsExtractor graphics, NightTheme theme, int accent, int mouseX, int mouseY) {
        float btnFont = 5.0f;
        float btnH = 18.0f;
        float barPad = 4.5f;
        float barH = btnH + barPad * 2.0f;

        float doneW = 5.5f + 9.2f + 3.2f + SatoshiFont.width("Done", btnFont, SatoshiWeight.SEMIBOLD) + 6.2f;
        String gridTxt = "Grid: " + savedGridMode.label;
        float gridW = SatoshiFont.width(gridTxt, btnFont, SatoshiWeight.SEMIBOLD) + 11.5f;
        String snapTxt = savedSnapEnabled ? "Snap: On" : "Snap: Off";
        float snapW = SatoshiFont.width(snapTxt, btnFont, SatoshiWeight.SEMIBOLD) + 11.5f;
        float resetW = SatoshiFont.width("Reset", btnFont, SatoshiWeight.SEMIBOLD) + 11.5f;

        String rawHint = "Drag to move  •  Right click for settings  •  Scroll to resize";
        float hintFont = 4.75f;
        float fullHintW = SatoshiFont.width(rawHint, hintFont, SatoshiWeight.MEDIUM);
        float buttonsTotalW = barPad + doneW + 10.0f + 10.0f + gridW + 4.0f + snapW + 4.0f + resetW + barPad;
        float desiredBarW = buttonsTotalW + fullHintW;
        float barW = Math.min(width - 20.0f, desiredBarW);
        float barX = (width - barW) * 0.5f;
        float barY = height - barH - 12.0f;
        float r = Math.min(barH * 0.5f, 10.0f * theme.cornerRadiusScale());
        float btnR = Math.min(btnH * 0.5f, 6.8f * theme.cornerRadiusScale());
        float btnY = barY + barPad;
        float btnTextY = btnY + (btnH - btnFont) * 0.5f;

        NightRender.drawRoundedShadow(graphics, barX, barY + 1.5f, barW, barH, r, 8f, NightColor.argb(120, 0, 0, 0));
        NightRender.drawGlassCard(
            graphics, barX, barY, barW, barH, r,
            theme.windowTopColor(242), theme.windowBottomColor(250),
            NightColor.argb(72, 225, 234, 252), NightColor.argb(28, 205, 216, 238)
        );

        backBtnHit = new NightHitRect(barX + barPad, btnY, doneW, btnH);
        boolean backHov = backBtnHit.contains(mouseX, mouseY);
        NightRender.drawThemedGlassCard(graphics, backBtnHit.x(), backBtnHit.y(), backBtnHit.w(), backBtnHit.h(), btnR, 36f, 20f, 58f, 26f, 1f, backHov ? 0.5f : 0f, backHov ? 1f : 0f, theme);
        NightRender.drawIcon(graphics, LucideIcon.ARROW_LEFT, backBtnHit.x() + 5.5f, btnY + (btnH - 9.2f) * 0.5f, 9.2f, 0xFFFFFFFF);
        SatoshiFont.draw(graphics, "Done", backBtnHit.x() + 17.9f, btnTextY, btnFont, TextGradient.pearl(1f, accent, 0.25f, theme), SatoshiWeight.SEMIBOLD);

        float rightX = barX + barW - barPad;

        resetBtnHit = new NightHitRect(rightX - resetW, btnY, resetW, btnH);
        boolean resHov = resetBtnHit.contains(mouseX, mouseY);
        NightRender.drawThemedGlassCard(graphics, resetBtnHit.x(), resetBtnHit.y(), resetBtnHit.w(), resetBtnHit.h(), btnR, 34f, 18f, 54f, 24f, 1f, resHov ? 0.4f : 0f, resHov ? 1f : 0f, theme);
        SatoshiFont.drawCentered(graphics, "Reset", resetBtnHit.centerX(), btnTextY, btnFont, TextGradient.pearl(1f, accent, 0.22f, theme), SatoshiWeight.SEMIBOLD);
        rightX = resetBtnHit.x() - 4.0f;

        snapBtnHit = new NightHitRect(rightX - snapW, btnY, snapW, btnH);
        boolean snapHov = snapBtnHit.contains(mouseX, mouseY);
        NightRender.drawThemedGlassCard(graphics, snapBtnHit.x(), snapBtnHit.y(), snapBtnHit.w(), snapBtnHit.h(), btnR, 34f, 18f, 54f, 24f, 1f, savedSnapEnabled ? 0.55f : 0f, snapHov ? 1f : 0f, theme);
        SatoshiFont.drawCentered(
            graphics, snapTxt, snapBtnHit.centerX(), btnTextY, btnFont,
            savedSnapEnabled ? TextGradient.accent(0.98f, accent, theme) : TextGradient.mist(0.84f, theme),
            SatoshiWeight.SEMIBOLD
        );
        rightX = snapBtnHit.x() - 4.0f;

        gridBtnHit = new NightHitRect(rightX - gridW, btnY, gridW, btnH);
        boolean gridHov = gridBtnHit.contains(mouseX, mouseY);
        NightRender.drawThemedGlassCard(graphics, gridBtnHit.x(), gridBtnHit.y(), gridBtnHit.w(), gridBtnHit.h(), btnR, 34f, 18f, 54f, 24f, 1f, savedGridMode != GridMode.OFF ? 0.45f : 0f, gridHov ? 1f : 0f, theme);
        SatoshiFont.drawCentered(
            graphics, gridTxt, gridBtnHit.centerX(), btnTextY, btnFont,
            savedGridMode != GridMode.OFF ? TextGradient.pearl(1f, accent, 0.25f, theme) : TextGradient.mist(0.84f, theme),
            SatoshiWeight.SEMIBOLD
        );
        rightX = gridBtnHit.x() - 9.0f;

        float leftHintX = backBtnHit.x() + backBtnHit.w() + 9.0f;
        float availHintW = rightX - leftHintX;
        if (availHintW > 48f) {
            String hint = SatoshiFont.ellipsize(rawHint, availHintW, hintFont, SatoshiWeight.MEDIUM);
            SatoshiFont.drawCentered(
                graphics, hint,
                leftHintX + availHintW * 0.5f,
                barY + (barH - hintFont) * 0.5f,
                hintFont,
                TextGradient.silver(0.88f, theme),
                SatoshiWeight.MEDIUM
            );
        }
    }

    private void renderInspectorPopover(GuiGraphicsExtractor graphics, NightTheme theme, int accent, int mouseX, int mouseY, float dt) {
        NightHudElement elem = inspectedElement;
        if (elem == null) {
            return;
        }
        customToggleRows.clear();
        customSliderRows.clear();
        customSelectRows.clear();

        List<NightControl> customList = elem.settings().stream().filter(NightControl::isVisible).toList();
        float customHeight = 0.0f;
        for (NightControl ctrl : customList) {
            if (ctrl instanceof NightControl.Slider) {
                customHeight += 28.0f;
            } else if (ctrl instanceof NightControl.Toggle || ctrl instanceof NightControl.Select) {
                customHeight += 21.0f;
            }
        }
        if (customHeight > 0.0f) {
            customHeight += 6.0f;
        }

        float popW = 196.0f;
        float popH = 26.0f + 21.0f + 28.0f + 28.0f + customHeight + 25.0f;
        float px = inspectAnchorX;
        if (px + popW > width - 8.0f) {
            px = Math.max(8.0f, width - popW - 8.0f);
        }
        float py = Math.clamp(inspectAnchorY, 8.0f, Math.max(8.0f, height - popH - 52.0f));
        float anim = Math.clamp(inspectAnim, 0.05f, 1.0f);
        float slideY = (1.0f - NightRender.easeOutCubic(anim)) * 5.0f;
        py += slideY;

        popoverRect = new NightHitRect(px, py, popW, popH);
        float r = 11.5f * theme.cornerRadiusScale();

        NightRender.drawRoundedShadow(graphics, px, py + 2f, popW, popH, r, 11f, NightColor.argb(Math.round(140f * anim), 0, 0, 0));
        NightRender.drawGlassCard(
            graphics, px, py, popW, popH, r,
            theme.windowTopColor(Math.round(248f * anim)),
            theme.windowBottomColor(Math.round(252f * anim)),
            NightColor.multiplyAlpha(accent, 0.72f * anim),
            NightColor.argb(Math.round(32f * anim), 210, 220, 242)
        );

        NightRender.drawIcon(graphics, elem.icon(), px + 9.5f, py + 7.5f, 10.5f, NightColor.multiplyAlpha(accent, anim));
        SatoshiFont.draw(
            graphics,
            SatoshiFont.ellipsize(elem.title(), popW - 44f, 6.0f, SatoshiWeight.SEMIBOLD),
            px + 24f, py + 8.0f, 6.0f,
            TextGradient.pearl(anim, accent, 0.28f, theme),
            SatoshiWeight.SEMIBOLD
        );

        popoverCloseHit = new NightHitRect(px + popW - 22f, py + 5.5f, 15f, 15f);
        boolean closeHov = popoverCloseHit.contains(mouseX, mouseY);
        NightRender.drawIcon(
            graphics, LucideIcon.X_CLOSE, popoverCloseHit.x() + 3f, popoverCloseHit.y() + 3f, 9f,
            NightColor.argb(Math.round((closeHov ? 255f : 170f) * anim), 255, 255, 255)
        );

        NightRender.drawRoundedRect(graphics, px + 9f, py + 23.5f, popW - 18f, 0.7f, 0.35f, NightColor.argb(Math.round(26f * anim), 255, 255, 255));

        float rowY = py + 27.0f;

        visibleRowHit = new NightHitRect(px + 8f, rowY, popW - 16f, 19f);
        boolean visHov = visibleRowHit.contains(mouseX, mouseY);
        SatoshiFont.draw(graphics, "Visible", px + 11f, rowY + 6.2f, 5.3f, TextGradient.silver(0.95f * anim, theme), SatoshiWeight.MEDIUM);
        NightRender.drawSwitch(graphics, px + popW - 32f, rowY + 3.5f, 21f, 11.5f, elem.isEnabled() ? 1f : 0f, visHov ? 1f : 0f, anim, theme);
        rowY += 21.0f;

        opacityRowHit = new NightHitRect(px + 8f, rowY, popW - 16f, 26f);
        opacityTrackX = px + 11f;
        opacityTrackW = popW - 22f;
        renderMiniSlider(
            graphics, theme, accent, anim,
            "Opacity", Math.round(elem.opacity() * 100f) + "%",
            elem.opacity(),
            opacityTrackX, rowY, opacityTrackW,
            opacityRowHit.contains(mouseX, mouseY) || activeSliderDrag == DragSliderKind.OPACITY
        );
        rowY += 28.0f;

        scaleRowHit = new NightHitRect(px + 8f, rowY, popW - 16f, 26f);
        scaleTrackX = px + 11f;
        scaleTrackW = popW - 22f;
        float scaleNorm = Math.clamp((elem.scale() - 0.5f) / 1.5f, 0.0f, 1.0f);
        renderMiniSlider(
            graphics, theme, accent, anim,
            "Size", Math.round(elem.scale() * 100f) + "%",
            scaleNorm,
            scaleTrackX, rowY, scaleTrackW,
            scaleRowHit.contains(mouseX, mouseY) || activeSliderDrag == DragSliderKind.SCALE
        );
        rowY += 28.0f;

        if (!customList.isEmpty()) {
            NightRender.drawRoundedRect(graphics, px + 9f, rowY + 1.5f, popW - 18f, 0.7f, 0.35f, NightColor.argb(Math.round(24f * anim), 255, 255, 255));
            rowY += 6.0f;
            for (NightControl ctrl : customList) {
                switch (ctrl) {
                    case NightControl.Toggle t -> {
                        t.animToggle = NightRender.approachExp(t.animToggle, t.get() ? 1f : 0f, 18f, dt);
                        NightHitRect rHit = new NightHitRect(px + 8f, rowY, popW - 16f, 19f);
                        customToggleRows.add(new CustomToggleRow(t, rHit));
                        SatoshiFont.draw(graphics, t.label(), px + 11f, rowY + 6.2f, 5.2f, TextGradient.silver(0.94f * anim, theme), SatoshiWeight.MEDIUM);
                        NightRender.drawSwitch(graphics, px + popW - 32f, rowY + 3.5f, 21f, 11.5f, t.animToggle, rHit.contains(mouseX, mouseY) ? 1f : 0f, anim, theme);
                        rowY += 21.0f;
                    }
                    case NightControl.Slider s -> {
                        s.animNorm = NightRender.approachExp(s.animNorm, s.normalized(), 22f, dt);
                        NightHitRect rHit = new NightHitRect(px + 8f, rowY, popW - 16f, 26f);
                        float tx = px + 11f;
                        float tw = popW - 22f;
                        customSliderRows.add(new CustomSliderRow(s, rHit, tx, tw));
                        renderMiniSlider(
                            graphics, theme, accent, anim,
                            s.label(), s.formattedValue(),
                            s.animNorm, tx, rowY, tw,
                            rHit.contains(mouseX, mouseY) || activeCustomSlider == s
                        );
                        rowY += 28.0f;
                    }
                    case NightControl.Select sel -> {
                        NightHitRect rHit = new NightHitRect(px + 8f, rowY, popW - 16f, 19f);
                        customSelectRows.add(new CustomSelectRow(sel, rHit));
                        boolean hov = rHit.contains(mouseX, mouseY);
                        SatoshiFont.draw(graphics, sel.label(), px + 11f, rowY + 6.2f, 5.2f, TextGradient.silver(0.94f * anim, theme), SatoshiWeight.MEDIUM);
                        String opt = sel.selectedOption();
                        float pw = Math.max(42f, SatoshiFont.width(opt, 4.7f, SatoshiWeight.SEMIBOLD) + 12f);
                        float pillX = px + popW - 10f - pw;
                        NightRender.drawThemedGlassCard(graphics, pillX, rowY + 2.5f, pw, 14f, 7f, 34f, 18f, 54f, 24f, anim, hov ? 0.5f : 0.2f, hov ? 1f : 0f, theme);
                        SatoshiFont.drawCentered(graphics, opt, pillX + pw * 0.5f, rowY + 2.5f + (14f - 4.7f) * 0.5f, 4.7f, TextGradient.accent(0.98f * anim, accent, theme), SatoshiWeight.SEMIBOLD);
                        rowY += 21.0f;
                    }
                    default -> {}
                }
            }
        }

        float btnY = py + popH - 22.0f;
        float gap = 5.0f;
        float btnW = (popW - 20.0f - gap * 2f) / 3.0f;
        centreXBtnHit = new NightHitRect(px + 10f, btnY, btnW, 15.5f);
        centreYBtnHit = new NightHitRect(px + 10f + btnW + gap, btnY, btnW, 15.5f);
        resetElemBtnHit = new NightHitRect(px + 10f + (btnW + gap) * 2f, btnY, btnW, 15.5f);

        drawMiniActionBtn(graphics, theme, accent, anim, centreXBtnHit, "Centre X", centreXBtnHit.contains(mouseX, mouseY));
        drawMiniActionBtn(graphics, theme, accent, anim, centreYBtnHit, "Centre Y", centreYBtnHit.contains(mouseX, mouseY));
        drawMiniActionBtn(graphics, theme, accent, anim, resetElemBtnHit, "Reset", resetElemBtnHit.contains(mouseX, mouseY));
    }

    private static void renderMiniSlider(
        GuiGraphicsExtractor graphics,
        NightTheme theme,
        int accent,
        float alpha,
        String label,
        String valueText,
        float norm,
        float trackX,
        float rowY,
        float trackW,
        boolean focused
    ) {
        SatoshiFont.draw(graphics, label, trackX, rowY + 3.2f, 5.2f, TextGradient.silver(0.94f * alpha, theme), SatoshiWeight.MEDIUM);
        SatoshiFont.drawRight(graphics, valueText, trackX + trackW, rowY + 3.2f, 5.1f, TextGradient.accent(0.98f * alpha, accent, theme), SatoshiWeight.SEMIBOLD);

        float trackY = rowY + 15.2f;
        float trackH = 4.2f;
        float clamped = Math.clamp(norm, 0.0f, 1.0f);
        NightRender.drawRoundedRect(graphics, trackX, trackY, trackW, trackH, trackH * 0.5f, NightColor.argb(Math.round(44f * alpha), 220, 230, 250));
        if (clamped > 0.005f) {
            float fillW = Math.max(trackH, trackW * clamped);
            int fillCol = NightColor.lerp(accent, theme.secondaryAccentColor(), clamped * 0.45f);
            NightRender.drawRoundedRect(graphics, trackX, trackY, fillW, trackH, trackH * 0.5f, NightColor.multiplyAlpha(fillCol, alpha));
        }
        float thumbCx = (trackX + trackH * 0.5f) + (trackW - trackH) * clamped;
        float thumbCy = trackY + trackH * 0.5f;
        float thumbR = focused ? 4.0f : 3.4f;
        NightRender.drawRoundedRect(graphics, thumbCx - thumbR, thumbCy - thumbR, thumbR * 2f, thumbR * 2f, thumbR, NightColor.argb(Math.round(255f * alpha), 255, 255, 255));
    }

    private static void drawMiniActionBtn(
        GuiGraphicsExtractor graphics,
        NightTheme theme,
        int accent,
        float alpha,
        NightHitRect rect,
        String label,
        boolean hovered
    ) {
        NightRender.drawThemedGlassCard(
            graphics, rect.x(), rect.y(), rect.w(), rect.h(), 6.5f,
            34f + (hovered ? 20f : 0f), 18f, 54f, 24f,
            alpha, hovered ? 0.5f : 0f, hovered ? 1f : 0f, theme
        );
        SatoshiFont.drawCentered(
            graphics, label, rect.centerX(), rect.y() + (rect.h() - 4.55f) * 0.5f, 4.55f,
            hovered ? TextGradient.accent(alpha, accent, theme) : TextGradient.pearl(0.94f * alpha, accent, 0.2f, theme),
            SatoshiWeight.SEMIBOLD
        );
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        float mx = (float) event.x();
        float my = (float) event.y();
        int btn = event.button();

        if (inspectedElement != null && popoverRect.contains(mx, my)) {
            return handlePopoverClick(mx, my, btn);
        }

        if (btn == InputConstants.MOUSE_BUTTON_LEFT) {
            if (backBtnHit.contains(mx, my)) {
                sounds.playTab(0.96f);
                onClose();
                return true;
            }
            if (gridBtnHit.contains(mx, my)) {
                savedGridMode = savedGridMode.next();
                sounds.playTab(1.06f);
                return true;
            }
            if (snapBtnHit.contains(mx, my)) {
                savedSnapEnabled = !savedSnapEnabled;
                sounds.playToggle(savedSnapEnabled);
                return true;
            }
            if (resetBtnHit.contains(mx, my)) {
                hudManager.resetAllPlacements();
                sounds.playNotify();
                if (onSave != null) onSave.run();
                return true;
            }

            inspectedElement = null;
            for (int i = boxes.size() - 1; i >= 0; i--) {
                PlacedBox box = boxes.get(i);
                if (box.rect.contains(mx, my)) {
                    draggingElement = box.element;
                    dragGrabDX = mx - box.rect.x();
                    dragGrabDY = my - box.rect.y();
                    sounds.playClick(1.06f);
                    return true;
                }
            }
        } else if (btn == InputConstants.MOUSE_BUTTON_RIGHT) {
            for (int i = boxes.size() - 1; i >= 0; i--) {
                PlacedBox box = boxes.get(i);
                if (box.rect.contains(mx, my)) {
                    openInspectorFor(box);
                    sounds.playTab(1.08f);
                    return true;
                }
            }
            if (inspectedElement != null) {
                inspectedElement = null;
                sounds.playTab(0.94f);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void openInspectorFor(PlacedBox box) {
        inspectedElement = box.element;
        inspectAnim = 0.0f;
        float popW = 196.0f;
        float rightSide = box.rect.x() + box.rect.w() + 8.0f;
        if (rightSide + popW <= width - 8.0f) {
            inspectAnchorX = rightSide;
        } else {
            inspectAnchorX = Math.max(8.0f, box.rect.x() - popW - 8.0f);
        }
        inspectAnchorY = box.rect.y();
    }

    private boolean handlePopoverClick(float mx, float my, int btn) {
        NightHudElement elem = inspectedElement;
        if (elem == null) return false;

        if (btn == InputConstants.MOUSE_BUTTON_RIGHT) {
            for (CustomSelectRow sr : customSelectRows) {
                if (sr.rect.contains(mx, my)) {
                    sr.control.cycleBackward();
                    sounds.playTab(0.94f);
                    if (onSave != null) onSave.run();
                    return true;
                }
            }
            inspectedElement = null;
            sounds.playTab(0.94f);
            return true;
        }

        if (btn != InputConstants.MOUSE_BUTTON_LEFT) {
            return true;
        }

        if (popoverCloseHit.contains(mx, my)) {
            inspectedElement = null;
            sounds.playTab(0.95f);
            return true;
        }

        if (visibleRowHit.contains(mx, my)) {
            boolean next = !elem.isEnabled();
            elem.setEnabled(next);
            if (next && elem.opacity() <= 0.02f) {
                elem.setOpacity(1.0f);
            }
            sounds.playToggle(next);
            if (onSave != null) onSave.run();
            return true;
        }

        if (opacityRowHit.contains(mx, my)) {
            activeSliderDrag = DragSliderKind.OPACITY;
            updatePopoverSliderDrag(mx);
            return true;
        }

        if (scaleRowHit.contains(mx, my)) {
            activeSliderDrag = DragSliderKind.SCALE;
            updatePopoverSliderDrag(mx);
            return true;
        }

        for (CustomToggleRow tr : customToggleRows) {
            if (tr.rect.contains(mx, my)) {
                boolean next = !tr.control.get();
                tr.control.set(next);
                sounds.playClick(next ? 1.12f : 0.92f);
                if (onSave != null) onSave.run();
                return true;
            }
        }

        for (CustomSliderRow sr : customSliderRows) {
            if (sr.rect.contains(mx, my)) {
                activeSliderDrag = DragSliderKind.CUSTOM;
                activeCustomSlider = sr.control;
                activeCustomTrackX = sr.trackX;
                activeCustomTrackW = sr.trackW;
                updatePopoverSliderDrag(mx);
                return true;
            }
        }

        for (CustomSelectRow sr : customSelectRows) {
            if (sr.rect.contains(mx, my)) {
                sr.control.cycleForward();
                sounds.playTab(1.10f);
                if (onSave != null) onSave.run();
                return true;
            }
        }

        NightTheme theme = hudManager.theme();
        float sw = Math.max(48.0f, elem.measureWidth(theme, true)) * elem.scale();
        float sh = Math.max(18.0f, elem.measureHeight(theme, true)) * elem.scale();

        if (centreXBtnHit.contains(mx, my)) {
            float curY = elem.anchor().computeScreenY(height, sh, elem.offsetY());
            float targetX = (width - sw) * 0.5f;
            applyElementScreenPosition(elem, targetX, curY, sw, sh);
            sounds.playClick(1.08f);
            if (onSave != null) onSave.run();
            return true;
        }

        if (centreYBtnHit.contains(mx, my)) {
            float curX = elem.anchor().computeScreenX(width, sw, elem.offsetX());
            float targetY = (height - sh) * 0.5f;
            applyElementScreenPosition(elem, curX, targetY, sw, sh);
            sounds.playClick(1.08f);
            if (onSave != null) onSave.run();
            return true;
        }

        if (resetElemBtnHit.contains(mx, my)) {
            elem.resetPlacement();
            sounds.playNotify();
            if (onSave != null) onSave.run();
            return true;
        }

        return true;
    }

    private void updatePopoverSliderDrag(float mx) {
        if (inspectedElement == null) return;
        switch (activeSliderDrag) {
            case OPACITY -> {
                float norm = Math.clamp((mx - opacityTrackX) / Math.max(1f, opacityTrackW), 0.0f, 1.0f);
                float quantized = Math.round(norm * 20.0f) / 20.0f;
                inspectedElement.setOpacity(quantized);
                if (quantized > 0.01f && !inspectedElement.isEnabled()) {
                    inspectedElement.setEnabled(true);
                }
                sounds.playSliderScrub(quantized);
            }
            case SCALE -> {
                float norm = Math.clamp((mx - scaleTrackX) / Math.max(1f, scaleTrackW), 0.0f, 1.0f);
                float raw = 0.5f + norm * 1.5f;
                float quantized = Math.round(raw * 20.0f) / 20.0f;
                inspectedElement.setScale(quantized);
                sounds.playSliderScrub(norm);
            }
            case CUSTOM -> {
                if (activeCustomSlider != null) {
                    float norm = Math.clamp((mx - activeCustomTrackX) / Math.max(1f, activeCustomTrackW), 0.0f, 1.0f);
                    activeCustomSlider.setFromNormalized(norm);
                    sounds.playSliderScrub(activeCustomSlider.normalized());
                }
            }
            case NONE -> {}
        }
    }

    private void applyElementScreenPosition(NightHudElement elem, float screenX, float screenY, float sw, float sh) {
        NightHudAnchor anchor = NightHudAnchor.nearestFor(screenX, screenY, sw, sh, width, height);
        elem.setAnchor(anchor);
        elem.setOffsetX(screenX - (width - sw) * anchor.normX());
        elem.setOffsetY(screenY - (height - sh) * anchor.normY());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (activeSliderDrag != DragSliderKind.NONE) {
            updatePopoverSliderDrag((float) event.x());
            return true;
        }
        if (draggingElement == null) {
            return super.mouseDragged(event, dragX, dragY);
        }
        NightTheme theme = hudManager.theme();
        float sw = Math.max(48.0f, draggingElement.measureWidth(theme, true)) * draggingElement.scale();
        float sh = Math.max(18.0f, draggingElement.measureHeight(theme, true)) * draggingElement.scale();
        float targetX = Math.clamp((float) event.x() - dragGrabDX, 2.0f, Math.max(2.0f, width - sw - 2.0f));
        float targetY = Math.clamp((float) event.y() - dragGrabDY, 2.0f, Math.max(2.0f, height - sh - 2.0f));

        activeSnapX = null;
        activeSnapY = null;

        if (savedSnapEnabled && !event.hasShiftDown()) {
            SnapResult sxRes = findBestSnapX(targetX, sw);
            if (sxRes != null) {
                targetX = sxRes.adjustedPos;
                activeSnapX = sxRes.guideLine;
            }
            SnapResult syRes = findBestSnapY(targetY, sh);
            if (syRes != null) {
                targetY = syRes.adjustedPos;
                activeSnapY = syRes.guideLine;
            }
        }

        applyElementScreenPosition(draggingElement, targetX, targetY, sw, sh);
        return true;
    }

    private record SnapResult(float adjustedPos, float guideLine, float dist) {}

    private SnapResult findBestSnapX(float x, float sw) {
        float threshold = 5.0f;
        SnapResult best = null;

        List<Float> guides = new ArrayList<>(12);
        guides.add(10.0f);
        guides.add(width * 0.5f);
        guides.add(width - 10.0f);
        if (savedGridMode == GridMode.THIRDS) {
            guides.add(width / 3.0f);
            guides.add(width * 2.0f / 3.0f);
        }
        for (PlacedBox other : boxes) {
            if (other.element == draggingElement) continue;
            guides.add(other.rect.x());
            guides.add(other.rect.centerX());
            guides.add(other.rect.x() + other.rect.w());
        }

        float[] offsets = {0.0f, sw * 0.5f, sw};
        for (float g : guides) {
            for (float off : offsets) {
                float d = Math.abs((x + off) - g);
                if (d < threshold && (best == null || d < best.dist)) {
                    float candidateX = g - off;
                    if (candidateX >= 1.5f && candidateX + sw <= width - 1.5f) {
                        best = new SnapResult(candidateX, g, d);
                    }
                }
            }
        }

        if (best == null && savedGridMode == GridMode.FINE) {
            float cx = width * 0.5f;
            float gridStep = 8.0f;
            float nearestLeft = cx + Math.round((x - cx) / gridStep) * gridStep;
            float dLeft = Math.abs(x - nearestLeft);
            if (dLeft < 3.2f && nearestLeft >= 2.0f && nearestLeft + sw <= width - 2.0f) {
                best = new SnapResult(nearestLeft, nearestLeft, dLeft);
            }
        }
        return best;
    }

    private SnapResult findBestSnapY(float y, float sh) {
        float threshold = 5.0f;
        SnapResult best = null;

        List<Float> guides = new ArrayList<>(12);
        guides.add(10.0f);
        guides.add(height * 0.5f);
        guides.add(height - 10.0f);
        if (savedGridMode == GridMode.THIRDS) {
            guides.add(height / 3.0f);
            guides.add(height * 2.0f / 3.0f);
        }
        for (PlacedBox other : boxes) {
            if (other.element == draggingElement) continue;
            guides.add(other.rect.y());
            guides.add(other.rect.centerY());
            guides.add(other.rect.y() + other.rect.h());
        }

        float[] offsets = {0.0f, sh * 0.5f, sh};
        for (float g : guides) {
            for (float off : offsets) {
                float d = Math.abs((y + off) - g);
                if (d < threshold && (best == null || d < best.dist)) {
                    float candidateY = g - off;
                    if (candidateY >= 1.5f && candidateY + sh <= height - 1.5f) {
                        best = new SnapResult(candidateY, g, d);
                    }
                }
            }
        }

        if (best == null && savedGridMode == GridMode.FINE) {
            float cy = height * 0.5f;
            float gridStep = 8.0f;
            float nearestTop = cy + Math.round((y - cy) / gridStep) * gridStep;
            float dTop = Math.abs(y - nearestTop);
            if (dTop < 3.2f && nearestTop >= 2.0f && nearestTop + sh <= height - 2.0f) {
                best = new SnapResult(nearestTop, nearestTop, dTop);
            }
        }
        return best;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (activeSliderDrag != DragSliderKind.NONE) {
            activeSliderDrag = DragSliderKind.NONE;
            activeCustomSlider = null;
            if (onSave != null) onSave.run();
            return true;
        }
        if (draggingElement != null) {
            draggingElement = null;
            activeSnapX = null;
            activeSnapY = null;
            if (onSave != null) onSave.run();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        float mx = (float) mouseX;
        float my = (float) mouseY;
        int dir = scrollY > 0 ? 1 : -1;

        if (inspectedElement != null && popoverRect.contains(mx, my)) {
            if (opacityRowHit.contains(mx, my)) {
                inspectedElement.setOpacity(inspectedElement.opacity() + dir * 0.05f);
                if (inspectedElement.opacity() > 0.01f && !inspectedElement.isEnabled()) {
                    inspectedElement.setEnabled(true);
                }
                sounds.playSliderScrub(inspectedElement.opacity());
                if (onSave != null) onSave.run();
                return true;
            }
            if (scaleRowHit.contains(mx, my)) {
                inspectedElement.setScale(inspectedElement.scale() + dir * 0.05f);
                sounds.playSliderScrub((inspectedElement.scale() - 0.5f) / 1.5f);
                if (onSave != null) onSave.run();
                return true;
            }
            for (CustomSliderRow sr : customSliderRows) {
                if (sr.rect.contains(mx, my)) {
                    sr.control.stepBy(dir);
                    sounds.playSliderScrub(sr.control.normalized());
                    if (onSave != null) onSave.run();
                    return true;
                }
            }
            return true;
        }

        for (int i = boxes.size() - 1; i >= 0; i--) {
            PlacedBox box = boxes.get(i);
            if (box.rect.contains(mx, my)) {
                box.element.setScale(box.element.scale() + (float) scrollY * 0.05f);
                sounds.playSliderScrub((box.element.scale() - 0.5f) / 1.5f);
                if (onSave != null) onSave.run();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            if (inspectedElement != null) {
                inspectedElement = null;
                sounds.playTab(0.95f);
                return true;
            }
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
