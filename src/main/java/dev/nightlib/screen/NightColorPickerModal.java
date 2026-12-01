// src/main/java/dev/nightlib/screen/NightColorPickerModal.java
package dev.nightlib.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.model.NightControl;
import dev.nightlib.model.NightHitRect;
import dev.nightlib.model.NightModal;
import dev.nightlib.model.NightScreenActions;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.AccentPreset;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

import java.util.ArrayList;
import java.util.List;

public final class NightColorPickerModal implements NightModal {
    private enum DragPart { NONE, SB_BOX, HUE_BAR, ALPHA_BAR }

    private static final int[] QUICK_SWATCHES = {
        AccentPreset.OCEAN_SKY.baseColor(),
        AccentPreset.EMERALD.baseColor(),
        AccentPreset.ROSE_PINK.baseColor(),
        AccentPreset.AMETHYST.baseColor(),
        AccentPreset.AMBER_GOLD.baseColor(),
        AccentPreset.CRIMSON.baseColor(),
        AccentPreset.ICE_CYAN.baseColor(),
        0xFFFFFFFF
    };

    private final NightControl.ColorPicker control;
    private final float anchorX;
    private final float anchorY;

    private float hue;
    private float sat;
    private float bri;
    private float alphaVal;

    private DragPart dragPart = DragPart.NONE;
    private boolean hexEditing = false;
    private String hexBuffer = "";

    private NightHitRect modalRect = NightHitRect.EMPTY;
    private NightHitRect sbRect = NightHitRect.EMPTY;
    private NightHitRect hueRect = NightHitRect.EMPTY;
    private NightHitRect alphaRect = NightHitRect.EMPTY;
    private float sliderBarX;
    private float sliderBarW = 1.0f;
    private NightHitRect hexBoxRect = NightHitRect.EMPTY;
    private NightHitRect copyBtnRect = NightHitRect.EMPTY;
    private NightHitRect closeBtnRect = NightHitRect.EMPTY;
    private final List<NightScreenState.IndexedRect> swatchRects = new ArrayList<>();

    public NightColorPickerModal(NightControl.ColorPicker control, float anchorX, float anchorY) {
        this.control = control;
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        syncFromControl();
    }

    private void syncFromControl() {
        float[] hsba = NightColor.argbToHsba(control.get());
        this.hue = hsba[0];
        this.sat = hsba[1];
        this.bri = hsba[2];
        this.alphaVal = control.allowAlpha() ? hsba[3] : 1.0f;
        this.hexBuffer = control.hexLabel();
    }

    private void pushToControl(NightScreenActions actions) {
        int argb = NightColor.hsbToArgb(hue, sat, bri, Math.round(alphaVal * 255.0f));
        control.set(argb);
        if (!hexEditing) {
            hexBuffer = control.hexLabel();
        }
    }

    @Override
    public void render(
        GuiGraphicsExtractor graphics,
        NightScreenActions actions,
        float panelW,
        float panelH,
        float mouseX,
        float mouseY,
        float animDt,
        float alpha
    ) {
        NightTheme theme = actions.theme();
        float rScale = theme.cornerRadiusScale();
        float w = 186.0f;
        float h = control.allowAlpha() ? 198.0f : 176.0f;
        float minModalX = NightChrome.contentLeftX(theme) - 2.0f;
        float x = Math.clamp(anchorX - w * 0.5f, minModalX, panelW - w - 10.0f);
        float y = Math.clamp(anchorY + 8.0f, 46.0f, panelH - h - 10.0f);
        modalRect = new NightHitRect(x, y, w, h);

        float outerR = (theme.layoutStyle() == dev.nightlib.theme.NightLayoutStyle.CLIENT ? 11.5f : 17.0f) * rScale;
        NightRender.drawRoundedRect(graphics, 0f, 0f, panelW, panelH, outerR, NightColor.argb(Math.round(78f * alpha), 6, 7, 10));

        float r = 12.0f * rScale;
        NightRender.drawRoundedShadow(graphics, x, y + 2f, w, h, r, 12f, NightColor.argb(Math.round(135f * alpha), 0, 0, 0));
        NightRender.drawGlassCard(
            graphics, x, y, w, h, r,
            theme.windowTopColor(Math.round(246f * alpha)),
            theme.windowBottomColor(Math.round(252f * alpha)),
            NightColor.argb(Math.round(92f * alpha), 255, 255, 255),
            NightColor.argb(Math.round(36f * alpha), 255, 255, 255)
        );

        SatoshiFont.draw(
            graphics,
            SatoshiFont.ellipsize(control.label(), w - 36f, 6.0f, SatoshiWeight.SEMIBOLD),
            x + 10f, y + 8.5f, 6.0f,
            TextGradient.pearl(alpha, theme.accentColor(), 0.28f, theme),
            SatoshiWeight.SEMIBOLD
        );

        closeBtnRect = new NightHitRect(x + w - 22f, y + 6f, 15f, 15f);
        boolean closeHov = closeBtnRect.contains(mouseX, mouseY);
        NightRender.drawIcon(
            graphics, LucideIcon.X_CLOSE, closeBtnRect.x() + 3f, closeBtnRect.y() + 3f, 9f,
            NightColor.argb(Math.round((closeHov ? 255f : 175f) * alpha), 255, 255, 255)
        );

        float sbX = x + 10.0f;
        float sbY = y + 24.0f;
        float sbW = w - 20.0f;
        float sbH = 78.0f;
        sbRect = new NightHitRect(sbX, sbY, sbW, sbH);

        int pureHue = NightColor.hsbToArgb(hue, 1.0f, 1.0f, Math.round(255f * alpha));
        int white = NightColor.argb(Math.round(255f * alpha), 255, 255, 255);
        int black = NightColor.argb(Math.round(255f * alpha), 0, 0, 0);
        int zeroBlack = NightColor.argb(0, 0, 0, 0);

        NightRender.drawRoundedHorizontalGradient(graphics, sbX, sbY, sbW, sbH, 6f, white, pureHue);
        NightRender.drawRoundedGradient(graphics, sbX, sbY, sbW, sbH, 6f, zeroBlack, black);
        NightRender.drawRoundedBorder(graphics, sbX, sbY, sbW, sbH, 6f, 0.9f, NightColor.argb(Math.round(68f * alpha), 255, 255, 255));

        float curX = sbX + sat * sbW;
        float curY = sbY + (1.0f - bri) * sbH;
        NightRender.drawCircleFilled(graphics, curX, curY, 4.4f, NightColor.multiplyAlpha(control.get() | 0xFF000000, alpha));
        NightRender.drawCircleOutline(graphics, curX, curY, 4.6f, 1.2f, NightColor.argb(Math.round(250f * alpha), 255, 255, 255));

        float barY = sbY + sbH + 8.0f;
        float barH = 8.0f;
        sliderBarX = sbX;
        sliderBarW = sbW;
        hueRect = new NightHitRect(sbX - 6.0f, barY - 3.5f, sbW + 12.0f, barH + 7.0f);
        NightRender.drawHueRainbowBar(graphics, sbX, barY, sbW, barH, 4.0f, alpha);
        NightRender.drawRoundedBorder(graphics, sbX, barY, sbW, barH, 4.0f, 0.8f, NightColor.argb(Math.round(60f * alpha), 255, 255, 255));
        float hueKnobX = sbX + Math.clamp(hue / 360.0f, 0.0f, 1.0f) * sbW;
        NightRender.drawCircleFilled(graphics, hueKnobX, barY + barH * 0.5f, 4.8f, NightColor.argb(Math.round(255f * alpha), 255, 255, 255));

        barY += barH + 9.0f;
        if (control.allowAlpha()) {
            alphaRect = new NightHitRect(sbX - 6.0f, barY - 3.5f, sbW + 12.0f, barH + 7.0f);
            NightRender.drawCheckerboard(graphics, sbX, barY, sbW, barH, 4.0f, alpha);
            int solidRgb = NightColor.hsbToArgb(hue, sat, bri, Math.round(255f * alpha));
            NightRender.drawRoundedHorizontalGradient(graphics, sbX, barY, sbW, barH, 4.0f, NightColor.withAlpha(solidRgb, 0), solidRgb);
            NightRender.drawRoundedBorder(graphics, sbX, barY, sbW, barH, 4.0f, 0.8f, NightColor.argb(Math.round(60f * alpha), 255, 255, 255));
            float aKnobX = sbX + Math.clamp(alphaVal, 0.0f, 1.0f) * sbW;
            NightRender.drawCircleFilled(graphics, aKnobX, barY + barH * 0.5f, 4.8f, NightColor.argb(Math.round(255f * alpha), 255, 255, 255));
            barY += barH + 8.5f;
        } else {
            alphaRect = NightHitRect.EMPTY;
        }

        swatchRects.clear();
        float swGap = 5.0f;
        float swSize = (sbW - swGap * (QUICK_SWATCHES.length - 1)) / QUICK_SWATCHES.length;
        for (int i = 0; i < QUICK_SWATCHES.length; i++) {
            float sx = sbX + i * (swSize + swGap);
            NightHitRect sHit = new NightHitRect(sx, barY, swSize, 13.0f);
            swatchRects.add(new NightScreenState.IndexedRect(i, sHit));
            boolean sHov = sHit.contains(mouseX, mouseY);
            NightRender.drawRoundedRect(graphics, sx, barY, swSize, 13.0f, 4.5f, NightColor.multiplyAlpha(QUICK_SWATCHES[i], alpha));
            NightRender.drawRoundedBorder(
                graphics, sx, barY, swSize, 13.0f, 4.5f, sHov ? 1.2f : 0.75f,
                NightColor.argb(Math.round((sHov ? 245f : 110f) * alpha), 255, 255, 255)
            );
        }

        barY += 19.0f;
        float previewSz = 18.0f;
        NightRender.drawCheckerboard(graphics, sbX, barY, previewSz, previewSz, 4.5f, alpha);
        NightRender.drawRoundedRect(graphics, sbX, barY, previewSz, previewSz, 5.5f, NightColor.multiplyAlpha(control.get(), alpha));
        NightRender.drawRoundedBorder(graphics, sbX, barY, previewSz, previewSz, 5.5f, 0.9f, NightColor.argb(Math.round(150f * alpha), 255, 255, 255));

        float copyW = 36.0f;
        copyBtnRect = new NightHitRect(sbX + sbW - copyW, barY, copyW, previewSz);
        boolean cpHov = copyBtnRect.contains(mouseX, mouseY);
        NightRender.drawThemedGlassCard(
            graphics, copyBtnRect.x(), copyBtnRect.y(), copyBtnRect.w(), copyBtnRect.h(), 6f,
            34f + 22f * (cpHov ? 1f : 0f), 20f, 54f, 24f, alpha, cpHov ? 0.4f : 0f, cpHov ? 1f : 0f, theme
        );
        SatoshiFont.drawCentered(
            graphics, "Copy", copyBtnRect.centerX(), copyBtnRect.y() + (previewSz - 5.0f) * 0.5f, 5.0f,
            TextGradient.pearl(alpha, theme.accentColor(), 0.25f, theme), SatoshiWeight.SEMIBOLD
        );

        float hxX = sbX + previewSz + 6.0f;
        float hxW = copyBtnRect.x() - hxX - 6.0f;
        hexBoxRect = new NightHitRect(hxX, barY, hxW, previewSz);
        NightRender.drawRoundedRect(graphics, hxX, barY, hxW, previewSz, 6f, NightColor.argb(Math.round(135f * alpha), 14, 15, 18));
        NightRender.drawRoundedBorder(
            graphics, hxX, barY, hxW, previewSz, 6f, 0.9f,
            hexEditing ? NightColor.multiplyAlpha(theme.accentColor(), alpha) : NightColor.argb(Math.round(52f * alpha), 255, 255, 255)
        );
        String shownHex = hexEditing ? hexBuffer : control.hexLabel();
        SatoshiFont.draw(
            graphics, shownHex, hxX + 7f, barY + (previewSz - 5.3f) * 0.5f, 5.3f,
            hexEditing ? TextGradient.accent(alpha, theme.accentColor(), theme) : TextGradient.silver(0.95f * alpha, theme),
            SatoshiWeight.SEMIBOLD
        );
    }

    @Override
    public boolean onMouseClicked(NightScreenActions actions, float localX, float localY, int button) {
        if (!modalRect.contains(localX, localY)) {
            commitHexIfValid();
            actions.closeModal();
            actions.sounds().playTab(0.95f);
            return true;
        }
        if (closeBtnRect.contains(localX, localY)) {
            commitHexIfValid();
            actions.closeModal();
            actions.sounds().playTab(0.95f);
            return true;
        }
        if (sbRect.contains(localX, localY)) {
            hexEditing = false;
            actions.syncTextInput();
            dragPart = DragPart.SB_BOX;
            updateDrag(actions, localX, localY);
            return true;
        }
        if (hueRect.contains(localX, localY)) {
            hexEditing = false;
            actions.syncTextInput();
            dragPart = DragPart.HUE_BAR;
            updateDrag(actions, localX, localY);
            return true;
        }
        if (control.allowAlpha() && alphaRect.contains(localX, localY)) {
            hexEditing = false;
            actions.syncTextInput();
            dragPart = DragPart.ALPHA_BAR;
            updateDrag(actions, localX, localY);
            return true;
        }
        for (NightScreenState.IndexedRect sr : swatchRects) {
            if (sr.rect().contains(localX, localY)) {
                hexEditing = false;
                actions.syncTextInput();
                int presetCol = QUICK_SWATCHES[sr.index()];
                int next = control.allowAlpha() ? NightColor.withAlpha(presetCol, Math.round(alphaVal * 255f)) : presetCol;
                control.set(next);
                syncFromControl();
                actions.sounds().playClick(1.1f);
                actions.triggerAutoSave();
                return true;
            }
        }
        if (copyBtnRect.contains(localX, localY)) {
            Minecraft.getInstance().keyboardHandler.setClipboard(control.hexLabel());
            actions.showToast("Copied " + control.hexLabel());
            actions.sounds().playNotify();
            return true;
        }
        if (hexBoxRect.contains(localX, localY)) {
            hexEditing = true;
            hexBuffer = control.hexLabel();
            actions.syncTextInput();
            actions.sounds().playClick(1.06f);
            return true;
        }
        if (hexEditing) {
            commitHexIfValid();
            hexEditing = false;
            actions.syncTextInput();
        }
        return true;
    }

    @Override
    public boolean onMouseDragged(NightScreenActions actions, float localX, float localY, int button) {
        if (dragPart == DragPart.NONE) {
            return false;
        }
        updateDrag(actions, localX, localY);
        return true;
    }

    @Override
    public boolean onMouseReleased(NightScreenActions actions, float localX, float localY, int button) {
        if (dragPart != DragPart.NONE) {
            dragPart = DragPart.NONE;
            actions.triggerAutoSave();
            return true;
        }
        return false;
    }

    private void updateDrag(NightScreenActions actions, float lx, float ly) {
        switch (dragPart) {
            case SB_BOX -> {
                sat = Math.clamp((lx - sbRect.x()) / Math.max(1f, sbRect.w()), 0.0f, 1.0f);
                bri = 1.0f - Math.clamp((ly - sbRect.y()) / Math.max(1f, sbRect.h()), 0.0f, 1.0f);
                pushToControl(actions);
                actions.sounds().playSliderScrub(sat);
            }
            case HUE_BAR -> {
                hue = Math.clamp((lx - sliderBarX) / Math.max(1f, sliderBarW), 0.0f, 1.0f) * 360.0f;
                pushToControl(actions);
                actions.sounds().playSliderScrub(hue / 360.0f);
            }
            case ALPHA_BAR -> {
                alphaVal = Math.clamp((lx - sliderBarX) / Math.max(1f, sliderBarW), 0.0f, 1.0f);
                pushToControl(actions);
                actions.sounds().playSliderScrub(alphaVal);
            }
            case NONE -> {}
        }
    }

    @Override
    public boolean onKeyPressed(NightScreenActions actions, KeyEvent event) {
        int key = event.key();
        if (key == InputConstants.KEY_ESCAPE) {
            if (hexEditing) {
                hexEditing = false;
                hexBuffer = control.hexLabel();
                actions.syncTextInput();
                return true;
            }
            actions.closeModal();
            actions.sounds().playTab(0.95f);
            return true;
        }
        if (!hexEditing) {
            return false;
        }
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
            commitHexIfValid();
            hexEditing = false;
            actions.syncTextInput();
            actions.triggerAutoSave();
            actions.sounds().playClick(1.08f);
            return true;
        }
        if (key == InputConstants.KEY_BACKSPACE) {
            if (!hexBuffer.isEmpty()) {
                hexBuffer = (event.modifiers() & InputConstants.MOD_CONTROL) != 0 ? "#" : hexBuffer.substring(0, hexBuffer.length() - 1);
                actions.sounds().playTypeKey();
            }
            return true;
        }
        if (key == InputConstants.KEY_V && (event.modifiers() & InputConstants.MOD_CONTROL) != 0) {
            String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
            Integer parsed = NightColor.parseHex(clip, control.allowAlpha());
            if (parsed != null) {
                control.set(parsed);
                syncFromControl();
                hexEditing = false;
                actions.syncTextInput();
                actions.triggerAutoSave();
                actions.showToast("Pasted " + control.hexLabel());
                actions.sounds().playNotify();
            }
            return true;
        }
        return true;
    }

    @Override
    public boolean onCharTyped(NightScreenActions actions, CharacterEvent event) {
        if (!hexEditing) {
            return false;
        }
        String s = event.codepointAsString();
        if (s.isEmpty()) return false;
        char c = s.charAt(0);
        boolean valid = (c == '#' && hexBuffer.isEmpty())
            || (c >= '0' && c <= '9')
            || (c >= 'a' && c <= 'f')
            || (c >= 'A' && c <= 'F');
        int maxLen = control.allowAlpha() ? 9 : 7;
        if (valid && hexBuffer.length() < maxLen) {
            hexBuffer += Character.toUpperCase(c);
            actions.sounds().playTypeKey();
            return true;
        }
        return false;
    }

    private void commitHexIfValid() {
        Integer parsed = NightColor.parseHex(hexBuffer, control.allowAlpha());
        if (parsed != null) {
            control.set(parsed);
            syncFromControl();
        } else {
            hexBuffer = control.hexLabel();
        }
    }

    @Override
    public boolean isTextInputFocused() {
        return hexEditing;
    }

    @Override
    public void onClose(NightScreenActions actions) {
        hexEditing = false;
        dragPart = DragPart.NONE;
    }
}
