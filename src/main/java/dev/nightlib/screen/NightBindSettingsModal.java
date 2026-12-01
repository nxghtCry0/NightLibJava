// src/main/java/dev/nightlib/screen/NightBindSettingsModal.java
package dev.nightlib.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.asset.NightIcon;
import dev.nightlib.bind.BindMode;
import dev.nightlib.bind.NightInputBind;
import dev.nightlib.bind.NightKeybindProvider;
import dev.nightlib.model.NightCard;
import dev.nightlib.model.NightControl;
import dev.nightlib.model.NightHitRect;
import dev.nightlib.model.NightModal;
import dev.nightlib.model.NightScreenActions;
import dev.nightlib.model.NightSessionTracker;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightCardStyle;
import dev.nightlib.theme.NightLayoutStyle;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

import java.util.EnumMap;
import java.util.Map;

final class NightBindSettingsModal implements NightModal {
    private static final String[] SHORT_DESCRIPTIONS = {
        "Press once to turn on, press again to turn off",
        "Stays active only while held down",
        "Tap to toggle, or hold to release when let go"
    };

    private final NightUiConfig config;
    private final NightScreenState state;
    private final String targetId;
    private final NightControl.Keybind standaloneControl;
    private final String title;
    private final NightIcon icon;
    private final boolean allowModeSwitch;
    private final float anchorX;
    private final float anchorY;

    private NightHitRect modalRect = NightHitRect.EMPTY;
    private NightHitRect closeBtnRect = NightHitRect.EMPTY;
    private NightHitRect keyBtnRect = NightHitRect.EMPTY;
    private NightHitRect clearBtnRect = NightHitRect.EMPTY;
    private final Map<BindMode, NightHitRect> modeRects = new EnumMap<>(BindMode.class);

    static NightBindSettingsModal forCardOrTarget(
        NightUiConfig config,
        NightScreenState state,
        String targetId,
        float anchorX,
        float anchorY
    ) {
        NightCard card = config.catalog().findCard(targetId);
        String resolvedTitle = card != null ? card.title() : config.catalog().itemTitle(targetId);
        NightIcon resolvedIcon = card != null ? card.icon() : LucideIcon.MOUSE;
        boolean canSwitchMode = card == null || card.isToggleable();
        return new NightBindSettingsModal(config, state, targetId, null, resolvedTitle, resolvedIcon, canSwitchMode, anchorX, anchorY);
    }

    static NightBindSettingsModal forControl(
        NightUiConfig config,
        NightScreenState state,
        NightControl.Keybind control,
        float anchorX,
        float anchorY
    ) {
        NightKeybindProvider provider = config.keybinds();
        NightControl.Keybind standalone = provider == null ? control : null;
        return new NightBindSettingsModal(
            config,
            state,
            control.bindTargetId(),
            standalone,
            control.label(),
            control.icon(),
            control.allowModeSwitch(),
            anchorX,
            anchorY
        );
    }

    private NightBindSettingsModal(
        NightUiConfig config,
        NightScreenState state,
        String targetId,
        NightControl.Keybind standaloneControl,
        String title,
        NightIcon icon,
        boolean allowModeSwitch,
        float anchorX,
        float anchorY
    ) {
        this.config = config;
        this.state = state;
        this.targetId = targetId;
        this.standaloneControl = standaloneControl;
        this.title = title;
        this.icon = icon != null ? icon : LucideIcon.MOUSE;
        this.allowModeSwitch = allowModeSwitch;
        this.anchorX = anchorX;
        this.anchorY = anchorY;
    }

    private NightInputBind currentBind() {
        if (standaloneControl != null) {
            return standaloneControl.standaloneBind();
        }
        NightKeybindProvider provider = config.keybinds();
        return provider != null ? provider.getBind(targetId) : NightInputBind.NONE;
    }

    private BindMode currentMode() {
        if (standaloneControl != null) {
            return standaloneControl.standaloneMode();
        }
        NightKeybindProvider provider = config.keybinds();
        return provider != null ? provider.getBindMode(targetId) : BindMode.TOGGLE;
    }

    private boolean isListening() {
        if (standaloneControl != null) {
            return state.listeningStandaloneControl == standaloneControl;
        }
        return targetId != null && targetId.equals(state.listeningBindId);
    }

    private void setListening(boolean listen) {
        if (!listen) {
            state.listeningBindId = null;
            state.listeningStandaloneControl = null;
            return;
        }
        if (standaloneControl != null) {
            state.listeningStandaloneControl = standaloneControl;
            state.listeningBindId = null;
        } else {
            state.listeningBindId = targetId;
            state.listeningStandaloneControl = null;
        }
    }

    private void applyBind(NightScreenActions actions, NightInputBind nextBind) {
        if (standaloneControl != null) {
            standaloneControl.setStandalone(nextBind, standaloneControl.standaloneMode(), true);
        } else if (config.keybinds() != null) {
            config.keybinds().setBind(targetId, nextBind);
        }
        actions.triggerAutoSave();
    }

    private void applyMode(NightScreenActions actions, BindMode nextMode) {
        if (standaloneControl != null) {
            standaloneControl.setStandalone(standaloneControl.standaloneBind(), nextMode, true);
        } else if (config.keybinds() != null) {
            config.keybinds().setBindMode(targetId, nextMode);
        }
        NightSessionTracker.recordEvent(title + " bind mode", "Set to " + nextMode.label(), LucideIcon.MOUSE);
        actions.triggerAutoSave();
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
        int accent = theme.accentColor();

        float w = 194.0f;
        float h = allowModeSwitch ? 145.5f : 61.5f;
        float minX = NightChrome.contentLeftX(theme) - 2.0f;
        float x = Math.clamp(anchorX - w * 0.5f, minX, panelW - w - 10.0f);
        float y = Math.clamp(anchorY + 6.0f, 44.0f, panelH - h - 10.0f);
        modalRect = new NightHitRect(x, y, w, h);

        float outerR = (theme.layoutStyle() == NightLayoutStyle.CLIENT ? 11.5f : 17.0f) * rScale;
        NightRender.drawRoundedRect(graphics, 0f, 0f, panelW, panelH, outerR, NightColor.argb(Math.round(72f * alpha), 6, 7, 11));

        boolean clientStyle = theme.effectiveCardStyle() == NightCardStyle.CLIENT_TILE;
        float r = Math.min(clientStyle ? 8.0f : 11.0f, (clientStyle ? 7.5f : 11.0f) * rScale);
        NightRender.drawRoundedShadow(graphics, x, y + 2f, w, h, r, 11f, NightColor.argb(Math.round(138f * alpha), 0, 0, 0));
        NightRender.drawGlassCard(
            graphics, x, y, w, h, r,
            theme.windowTopColor(Math.round(248f * alpha)),
            theme.windowBottomColor(Math.round(253f * alpha)),
            clientStyle ? NightColor.argb(Math.round(56f * alpha), 220, 230, 248) : NightColor.multiplyAlpha(accent, 0.72f * alpha),
            NightColor.argb(Math.round(34f * alpha), 220, 230, 248)
        );

        float icSz = icon.isItemIcon() ? 12.0f : 9.8f;
        int icCol = icon.isItemIcon()
            ? NightColor.argb(Math.round(255f * alpha), 255, 255, 255)
            : NightColor.multiplyAlpha(accent, alpha);
        NightRender.drawIcon(graphics, icon, x + 9.5f, y + (22.5f - icSz) * 0.5f, icSz, icCol);
        SatoshiFont.draw(
            graphics,
            SatoshiFont.ellipsize(title, w - 44.0f, 5.75f, SatoshiWeight.SEMIBOLD),
            x + 23.0f, y + 8.4f, 5.75f,
            TextGradient.pearl(alpha, accent, 0.28f, theme),
            SatoshiWeight.SEMIBOLD
        );

        closeBtnRect = new NightHitRect(x + w - 21.5f, y + 4.5f, 14.0f, 14.0f);
        boolean closeHov = closeBtnRect.contains(mouseX, mouseY);
        NightRender.drawIcon(
            graphics, LucideIcon.X_CLOSE, closeBtnRect.x() + 2.75f, closeBtnRect.y() + 2.75f, 8.5f,
            NightColor.argb(Math.round((closeHov ? 255f : 168f) * alpha), 255, 255, 255)
        );

        NightRender.drawRoundedRect(graphics, x + 9.5f, y + 22.5f, w - 19.0f, 0.7f, 0.35f, NightColor.argb(Math.round(22f * alpha), 220, 230, 248));

        NightInputBind bind = currentBind();
        boolean listening = isListening();
        float keyRowY = y + 27.0f;
        float keyRowH = 16.0f;

        SatoshiFont.draw(graphics, "Assigned Key", x + 9.5f, keyRowY + (keyRowH - 5.1f) * 0.5f, 5.1f, TextGradient.silver(0.92f * alpha, theme), SatoshiWeight.MEDIUM);

        float rightX = x + w - 9.5f;
        if (bind.isBound() && !listening) {
            float clrFont = 4.65f;
            float clrW = SatoshiFont.width("Clear", clrFont, SatoshiWeight.SEMIBOLD) + 9.5f;
            clearBtnRect = new NightHitRect(rightX - clrW, keyRowY, clrW, keyRowH);
            boolean clrHov = clearBtnRect.contains(mouseX, mouseY);
            float cr = Math.min(5.5f, 5.5f * rScale);
            int danger = theme.dangerColor();
            NightRender.drawRoundedRect(
                graphics, clearBtnRect.x(), clearBtnRect.y(), clearBtnRect.w(), clearBtnRect.h(), cr,
                clrHov ? NightColor.multiplyAlpha(danger, 0.28f * alpha) : NightColor.argb(Math.round(22f * alpha), 220, 230, 248)
            );
            NightRender.drawRoundedBorder(
                graphics, clearBtnRect.x(), clearBtnRect.y(), clearBtnRect.w(), clearBtnRect.h(), cr, 0.8f,
                clrHov ? NightColor.multiplyAlpha(danger, 0.82f * alpha) : NightColor.argb(Math.round(42f * alpha), 220, 230, 248)
            );
            SatoshiFont.drawCentered(
                graphics, "Clear", clearBtnRect.centerX(), clearBtnRect.y() + (keyRowH - clrFont) * 0.5f, clrFont,
                clrHov ? TextGradient.pearl(alpha, danger, 0.35f, theme) : TextGradient.mist(0.86f * alpha, theme),
                SatoshiWeight.SEMIBOLD
            );
            rightX = clearBtnRect.x() - 4.5f;
        } else {
            clearBtnRect = NightHitRect.EMPTY;
        }

        String keyLbl = listening ? "Press key..." : (bind.isBound() ? bind.formatLabel() : "Click to bind");
        float keyFont = 4.85f;
        float keyW = Math.max(32.0f, SatoshiFont.width(keyLbl, keyFont, SatoshiWeight.SEMIBOLD) + 11.0f);
        keyBtnRect = new NightHitRect(rightX - keyW, keyRowY, keyW, keyRowH);
        boolean keyHov = keyBtnRect.contains(mouseX, mouseY);
        float kr = Math.min(5.5f, 5.5f * rScale);
        float pulse = listening ? ((float) Math.sin(actions.elapsedSeconds() * 7.5f) * 0.5f + 0.5f) : 0.0f;

        int keyBg = listening
            ? NightColor.multiplyAlpha(accent, (0.34f + 0.16f * pulse) * alpha)
            : (bind.isBound()
                ? NightColor.multiplyAlpha(accent, (0.18f + (keyHov ? 0.10f : 0.0f)) * alpha)
                : NightColor.argb(Math.round((28f + (keyHov ? 22f : 0f)) * alpha), 215, 226, 248));
        int keyRim = (listening || bind.isBound())
            ? NightColor.multiplyAlpha(accent, (listening ? 0.96f : (0.68f + (keyHov ? 0.22f : 0.0f))) * alpha)
            : NightColor.argb(Math.round((48f + (keyHov ? 32f : 0f)) * alpha), 220, 230, 248);

        NightRender.drawRoundedRect(graphics, keyBtnRect.x(), keyBtnRect.y(), keyBtnRect.w(), keyBtnRect.h(), kr, keyBg);
        NightRender.drawRoundedBorder(graphics, keyBtnRect.x(), keyBtnRect.y(), keyBtnRect.w(), keyBtnRect.h(), kr, 0.85f, keyRim);
        SatoshiFont.drawCentered(
            graphics, keyLbl, keyBtnRect.centerX(), keyBtnRect.y() + (keyRowH - keyFont) * 0.5f, keyFont,
            (listening || bind.isBound()) ? TextGradient.accent(0.98f * alpha, accent, theme) : TextGradient.pearl(0.92f * alpha, accent, 0.18f, theme),
            SatoshiWeight.SEMIBOLD
        );

        modeRects.clear();
        if (!allowModeSwitch) {
            SatoshiFont.draw(
                graphics, "Runs once each time the bound key is pressed.",
                x + 9.5f, y + 49.0f, 4.4f,
                TextGradient.mist(0.76f * alpha, theme),
                SatoshiWeight.MEDIUM
            );
            return;
        }

        SatoshiFont.draw(
            graphics, "Behaviour",
            x + 9.5f, y + 48.2f, 4.55f,
            TextGradient.mist(0.68f * alpha, theme),
            SatoshiWeight.SEMIBOLD
        );

        BindMode activeMode = currentMode();
        BindMode[] allModes = BindMode.values();
        float rowX = x + 9.5f;
        float rowW = w - 19.0f;
        float rowH = 24.0f;
        float rowGap = 4.0f;
        float rowY = y + 57.0f;
        float rowR = Math.min(6.5f, 6.5f * rScale);

        for (int i = 0; i < allModes.length; i++) {
            BindMode mode = allModes[i];
            NightHitRect mHit = new NightHitRect(rowX, rowY, rowW, rowH);
            modeRects.put(mode, mHit);
            boolean selected = mode == activeMode;
            boolean hov = mHit.contains(mouseX, mouseY);

            int rowBg = selected
                ? NightColor.multiplyAlpha(accent, (0.20f + (hov ? 0.08f : 0.0f)) * alpha)
                : NightColor.argb(Math.round((20f + (hov ? 18f : 0f)) * alpha), 215, 226, 248);
            int rowRim = selected
                ? NightColor.multiplyAlpha(accent, 0.82f * alpha)
                : NightColor.argb(Math.round((30f + (hov ? 26f : 0f)) * alpha), 220, 230, 248);
            NightRender.drawRoundedRect(graphics, rowX, rowY, rowW, rowH, rowR, rowBg);
            NightRender.drawRoundedBorder(graphics, rowX, rowY, rowW, rowH, rowR, 0.8f, rowRim);

            float radCx = rowX + 9.5f;
            float radCy = rowY + rowH * 0.5f;
            int ringCol = selected
                ? NightColor.multiplyAlpha(accent, alpha)
                : NightColor.argb(Math.round(115f * alpha), 215, 226, 248);
            NightRender.drawCircleOutline(graphics, radCx, radCy, 3.6f, 0.95f, ringCol);
            if (selected) {
                NightRender.drawCircleFilled(graphics, radCx, radCy, 1.85f, NightColor.multiplyAlpha(accent, alpha));
            }

            SatoshiFont.draw(
                graphics, mode.label(),
                rowX + 18.0f, rowY + 4.4f, 5.15f,
                selected ? TextGradient.pearl(alpha, accent, 0.30f, theme) : TextGradient.silver(0.94f * alpha, theme),
                SatoshiWeight.SEMIBOLD
            );
            SatoshiFont.draw(
                graphics,
                SatoshiFont.ellipsize(SHORT_DESCRIPTIONS[i], rowW - 38.0f, 4.2f, SatoshiWeight.MEDIUM),
                rowX + 18.0f, rowY + 13.6f, 4.2f,
                TextGradient.mist((selected ? 0.88f : 0.72f) * alpha, theme),
                SatoshiWeight.MEDIUM
            );

            float tagW = 12.5f;
            float tagH = 10.0f;
            float tagX = rowX + rowW - tagW - 6.0f;
            float tagY = rowY + (rowH - tagH) * 0.5f;
            NightRender.drawRoundedRect(
                graphics, tagX, tagY, tagW, tagH, 3.5f,
                selected ? NightColor.multiplyAlpha(accent, 0.30f * alpha) : NightColor.argb(Math.round(22f * alpha), 220, 230, 248)
            );
            SatoshiFont.drawCentered(
                graphics, mode.shortTag(),
                tagX + tagW * 0.5f, tagY + (tagH - 4.3f) * 0.5f, 4.3f,
                selected ? TextGradient.accent(alpha, accent, theme) : TextGradient.mist(0.75f * alpha, theme),
                SatoshiWeight.SEMIBOLD
            );

            rowY += rowH + rowGap;
        }
    }

    @Override
    public boolean onMouseClicked(NightScreenActions actions, float localX, float localY, int button) {
        if (isListening()) {
            if (button == InputConstants.MOUSE_BUTTON_MIDDLE || button >= InputConstants.MOUSE_BUTTON_4) {
                NightInputBind bind = NightInputBind.mouse(button);
                applyBind(actions, bind);
                setListening(false);
                NightSessionTracker.recordEvent("Bound " + title, "Assigned to " + bind.formatLabel(), LucideIcon.MOUSE);
                actions.showToast("Bound " + title + " to " + bind.formatLabel());
                actions.sounds().playNotify();
                return true;
            }
            if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                applyBind(actions, NightInputBind.NONE);
                setListening(false);
                actions.showToast("Cleared " + title + " bind");
                actions.sounds().playClick(0.92f);
                return true;
            }
            setListening(false);
            if (keyBtnRect.contains(localX, localY)) {
                actions.sounds().playClick(0.95f);
                return true;
            }
        }

        if (!modalRect.contains(localX, localY) || closeBtnRect.contains(localX, localY)) {
            setListening(false);
            actions.closeModal();
            actions.sounds().playTab(0.95f);
            return true;
        }

        if (button == InputConstants.MOUSE_BUTTON_RIGHT && keyBtnRect.contains(localX, localY)) {
            applyBind(actions, NightInputBind.NONE);
            actions.showToast("Cleared " + title + " bind");
            actions.sounds().playClick(0.92f);
            return true;
        }

        if (button != InputConstants.MOUSE_BUTTON_LEFT) {
            return true;
        }

        if (clearBtnRect.w() > 0f && clearBtnRect.contains(localX, localY)) {
            applyBind(actions, NightInputBind.NONE);
            actions.spawnRipple(localX, localY, 16f, actions.theme().dangerColor());
            actions.showToast("Cleared " + title + " bind");
            actions.sounds().playClick(0.92f);
            return true;
        }

        if (keyBtnRect.contains(localX, localY)) {
            setListening(true);
            actions.spawnRipple(localX, localY, 16f, actions.theme().accentColor());
            actions.sounds().playClick(1.12f);
            return true;
        }

        for (Map.Entry<BindMode, NightHitRect> entry : modeRects.entrySet()) {
            if (entry.getValue().contains(localX, localY)) {
                BindMode chosen = entry.getKey();
                applyMode(actions, chosen);
                actions.spawnRipple(localX, localY, 18f, actions.theme().accentColor());
                actions.showToast(title + " mode: " + chosen.label());
                actions.sounds().playTab(1.08f);
                return true;
            }
        }

        return true;
    }

    @Override
    public boolean onKeyPressed(NightScreenActions actions, KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            if (isListening()) {
                setListening(false);
                actions.sounds().playClick(0.95f);
                return true;
            }
            actions.closeModal();
            actions.sounds().playTab(0.95f);
            return true;
        }
        return false;
    }

    @Override
    public void onClose(NightScreenActions actions) {
        setListening(false);
    }
}
