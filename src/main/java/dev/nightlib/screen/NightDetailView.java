// src/main/java/dev/nightlib/screen/NightDetailView.java
package dev.nightlib.screen;

import dev.nightlib.asset.LucideIcon;
import dev.nightlib.bind.BindMode;
import dev.nightlib.bind.NightInputBind;
import dev.nightlib.bind.NightKeybindProvider;
import dev.nightlib.model.NightCard;
import dev.nightlib.model.NightChoice;
import dev.nightlib.model.NightControl;
import dev.nightlib.model.NightHeaderAccessory;
import dev.nightlib.model.NightHitRect;
import dev.nightlib.model.NightScreenActions;
import dev.nightlib.model.NightSection;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightCardStyle;
import dev.nightlib.theme.NightLayoutStyle;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

final class NightDetailView {
    private record PlacedControl(NightControl control, float x, float relY, float w, float h, int rowIdx) {}

    private sealed interface ClientRowSpec permits ChoicesRowSpec, ControlRowSpec, BindRowSpec {
        float height();
    }

    private record ChoicesRowSpec(float height) implements ClientRowSpec {}
    private record ControlRowSpec(NightControl control, float height) implements ClientRowSpec {}
    private record BindRowSpec(float height) implements ClientRowSpec {}

    private static final class ClientGroup {
        final String heading;
        final String subtitle;
        final List<ClientRowSpec> rows = new ArrayList<>();
        float relY;
        float cardHeight;

        ClientGroup(String heading, String subtitle) {
            this.heading = heading != null ? heading : "";
            this.subtitle = subtitle != null ? subtitle : "";
        }
    }

    private NightDetailView() {
    }

    static void render(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        String cardId,
        float panelW,
        float panelH,
        float lx,
        float ly,
        float animDt,
        float dt,
        float alpha,
        boolean interactive
    ) {
        NightCard card = config.catalog().findCard(cardId);
        if (card == null) {
            return;
        }
        if (config.theme().effectiveCardStyle() == NightCardStyle.CLIENT_TILE) {
            renderClientDetail(graphics, config, state, actions, card, cardId, panelW, panelH, lx, ly, animDt, dt, alpha, interactive);
        } else {
            renderClassicDetail(graphics, config, state, actions, card, cardId, panelW, panelH, lx, ly, animDt, dt, alpha, interactive);
        }
    }

    private static void renderClientDetail(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        NightCard card,
        String cardId,
        float panelW,
        float panelH,
        float lx,
        float ly,
        float animDt,
        float dt,
        float alpha,
        boolean interactive
    ) {
        NightTheme theme = config.theme();
        boolean clientLayout = theme.layoutStyle() == NightLayoutStyle.CLIENT;
        float rScale = theme.cornerRadiusScale();
        float frost = theme.cardFrostScale();
        int accent = theme.accentColor();
        float groupR = Math.min(8.5f, Math.max(3.5f, 7.2f * rScale));
        float btnR = Math.min(5.0f, 4.8f * rScale);
        float slideY = (1.0f - alpha) * 5.0f;

        float areaX = NightChrome.contentLeftX(theme);
        float areaW = NightChrome.contentWidth(theme, panelW);
        float headerY = 46.0f + slideY;
        float headerH = 36.0f;

        boolean enabledNow = card.isToggleable() && card.isEnabled();
        state.detailMasterToggleAnim = NightRender.approachExp(state.detailMasterToggleAnim, enabledNow ? 1.0f : 0.0f, 16.0f, animDt);

        int cardTopFill = NightColor.argb(Math.clamp(Math.round(192f * frost * alpha), 0, 248), 22, 26, 37);
        int cardBotFill = NightColor.argb(Math.clamp(Math.round(204f * frost * alpha), 0, 250), 19, 23, 33);
        int cardBorder = NightColor.argb(Math.clamp(Math.round(36f * alpha), 0, 255), 220, 230, 248);

        NightRender.drawRoundedGradient(graphics, areaX, headerY, areaW, headerH, groupR, cardTopFill, cardBotFill);
        NightRender.drawRoundedBorder(graphics, areaX, headerY, areaW, headerH, groupR, 0.85f, cardBorder);

        float leftCursorX = areaX + 8.5f;
        if (!clientLayout) {
            float backTextW = SatoshiFont.width("Back", 5.1f, SatoshiWeight.SEMIBOLD);
            float backGroupW = 8.8f + 3.0f + backTextW;
            float backW = backGroupW + 10.0f;
            float backH = 17.0f;
            NightHitRect backBtn = new NightHitRect(leftCursorX, headerY + (headerH - backH) * 0.5f, backW, backH);
            if (interactive) state.detailBackHitbox = backBtn;
            state.detailBackHover = NightRender.approachExp(state.detailBackHover, (interactive && backBtn.contains(lx, ly)) ? 1.0f : 0.0f, 18.0f, animDt);
            NightRender.drawRoundedRect(
                graphics, backBtn.x(), backBtn.y(), backBtn.w(), backBtn.h(), btnR,
                NightColor.argb(Math.round((195f + 30f * state.detailBackHover) * alpha), 13, 16, 24)
            );
            NightRender.drawRoundedBorder(
                graphics, backBtn.x(), backBtn.y(), backBtn.w(), backBtn.h(), btnR, 0.8f,
                NightColor.argb(Math.round((44f + 34f * state.detailBackHover) * alpha), 220, 230, 248)
            );
            float backStartX = backBtn.x() + (backW - backGroupW) * 0.5f;
            NightRender.drawIcon(graphics, LucideIcon.ARROW_LEFT, backStartX, backBtn.y() + (backH - 8.8f) * 0.5f, 8.8f, NightColor.argb(Math.round(230f * alpha), 240, 245, 255));
            SatoshiFont.draw(graphics, "Back", backStartX + 11.8f, backBtn.y() + (backH - 5.1f * 1.04f) * 0.5f, 5.1f, TextGradient.silver(0.95f * alpha, theme), SatoshiWeight.SEMIBOLD);
            leftCursorX = backBtn.x() + backBtn.w() + 8.0f;
        }

        float tileBoxSz = 23.0f;
        float tileBoxY = headerY + (headerH - tileBoxSz) * 0.5f;
        float tileBoxR = Math.min(5.2f, 5.0f * rScale);
        NightRender.drawRoundedRect(graphics, leftCursorX, tileBoxY, tileBoxSz, tileBoxSz, tileBoxR, NightColor.argb(Math.round(210f * alpha), 13, 16, 24));
        NightRender.drawRoundedBorder(
            graphics, leftCursorX, tileBoxY, tileBoxSz, tileBoxSz, tileBoxR, 0.8f,
            NightColor.lerp(
                NightColor.argb(Math.round(38f * alpha), 220, 230, 248),
                NightColor.multiplyAlpha(accent, 0.65f * alpha),
                state.detailMasterToggleAnim
            )
        );
        if (card.icon().isItemIcon()) {
            NightRender.drawIcon(graphics, card.icon(), leftCursorX + (tileBoxSz - 15.5f) * 0.5f, tileBoxY + (tileBoxSz - 15.5f) * 0.5f, 15.5f, NightColor.argb(Math.round(255f * alpha), 255, 255, 255));
        } else {
            int icCol = card.isToggleable()
                ? NightColor.lerp(NightColor.argb(Math.round(215f * alpha), 235, 242, 255), NightColor.multiplyAlpha(accent, alpha), state.detailMasterToggleAnim * 0.85f)
                : NightColor.argb(Math.round(230f * alpha), 240, 245, 255);
            NightRender.drawIcon(graphics, card.icon(), leftCursorX + (tileBoxSz - 12.8f) * 0.5f, tileBoxY + (tileBoxSz - 12.8f) * 0.5f, 12.8f, icCol);
        }

        float titleX = leftCursorX + tileBoxSz + 9.0f;
        float rightEdge = areaX + areaW - 9.5f;

        if (card.onAction() != null && !card.isToggleable()) {
            float runW = Math.max(30.0f, SatoshiFont.width(card.actionLabel(), 5.0f, SatoshiWeight.SEMIBOLD) + 11.5f);
            float runH = 17.0f;
            NightHitRect runBtn = new NightHitRect(rightEdge - runW, headerY + (headerH - runH) * 0.5f, runW, runH);
            if (interactive) state.detailMasterHitbox = runBtn;
            state.detailMasterHover = NightRender.approachExp(state.detailMasterHover, (interactive && runBtn.contains(lx, ly)) ? 1.0f : 0.0f, 16.0f, animDt);
            NightRender.drawRoundedRect(graphics, runBtn.x(), runBtn.y(), runBtn.w(), runBtn.h(), btnR, NightColor.multiplyAlpha(accent, (0.85f + 0.12f * state.detailMasterHover) * alpha));
            SatoshiFont.drawCentered(graphics, card.actionLabel(), runBtn.centerX(), runBtn.y() + (runH - 5.0f * 1.04f) * 0.5f, 5.0f, TextGradient.solid(NightColor.argb(Math.round(255f * alpha), 255, 255, 255)), SatoshiWeight.SEMIBOLD);
            rightEdge = runBtn.x() - 7.0f;
        } else if (card.isToggleable()) {
            String stateText = enabledNow ? "Enabled" : "Disabled";
            float stW = SatoshiFont.width(stateText, 4.85f, SatoshiWeight.SEMIBOLD);
            float swW = 22.0f;
            float swH = 12.0f;
            float swX = rightEdge - swW;
            float swY = headerY + (headerH - swH) * 0.5f;
            float stX = swX - 6.0f - stW;
            NightHitRect mHit = new NightHitRect(stX - 3.5f, headerY + 6.0f, (rightEdge - stX) + 5.5f, headerH - 12.0f);
            if (interactive) state.detailMasterHitbox = mHit;
            state.detailMasterHover = NightRender.approachExp(state.detailMasterHover, (interactive && mHit.contains(lx, ly)) ? 1.0f : 0.0f, 16.0f, animDt);
            SatoshiFont.draw(
                graphics, stateText,
                stX, headerY + (headerH - 4.85f * 1.04f) * 0.5f, 4.85f,
                enabledNow ? TextGradient.accent(0.96f * alpha, accent, theme) : TextGradient.mist(0.76f * alpha, theme),
                SatoshiWeight.SEMIBOLD
            );
            NightRender.drawSwitch(graphics, swX, swY, swW, swH, state.detailMasterToggleAnim, state.detailMasterHover, alpha, theme);
            rightEdge = stX - 7.5f;
        }

        float pinBtnSz = 17.0f;
        NightHitRect pinBtn = new NightHitRect(rightEdge - pinBtnSz, headerY + (headerH - pinBtnSz) * 0.5f, pinBtnSz, pinBtnSz);
        if (interactive) state.detailPinHitbox = pinBtn;
        boolean pinHov = interactive && pinBtn.contains(lx, ly);
        state.detailPinHover = NightRender.approachExp(state.detailPinHover, pinHov ? 1.0f : 0.0f, 18.0f, animDt);
        if (pinHov && actions != null) {
            actions.pushTooltip(card.isPinned() ? "Unpin Module" : "Pin Module", "Pinned items appear in the Pinned filter and Overview.", lx, ly);
        }
        NightRender.drawRoundedRect(
            graphics, pinBtn.x(), pinBtn.y(), pinBtn.w(), pinBtn.h(), btnR,
            card.isPinned()
                ? NightColor.multiplyAlpha(accent, (0.18f + 0.08f * state.detailPinHover) * alpha)
                : NightColor.argb(Math.round((190f + 28f * state.detailPinHover) * alpha), 13, 16, 24)
        );
        NightRender.drawRoundedBorder(
            graphics, pinBtn.x(), pinBtn.y(), pinBtn.w(), pinBtn.h(), btnR, 0.8f,
            card.isPinned()
                ? NightColor.multiplyAlpha(accent, 0.72f * alpha)
                : NightColor.argb(Math.round((38f + 34f * state.detailPinHover) * alpha), 220, 230, 248)
        );
        int pinTint = card.isPinned()
            ? NightColor.multiplyAlpha(NightColor.lerp(accent | 0xFF000000, 0xFFFFFFFF, 0.22f), alpha)
            : NightColor.argb(Math.round((165f + 75f * state.detailPinHover) * alpha), 230, 238, 252);
        NightRender.drawIcon(
            graphics, card.isPinned() ? LucideIcon.PIN_FILLED : LucideIcon.PIN,
            pinBtn.x() + (pinBtnSz - 8.8f) * 0.5f, pinBtn.y() + (pinBtnSz - 8.8f) * 0.5f, 8.8f, pinTint
        );
        rightEdge = pinBtn.x() - 7.0f;

        NightHeaderAccessory accessory = card.headerAccessory();
        if (accessory != null) {
            rightEdge -= accessory.render(graphics, rightEdge, headerY, headerH, alpha, theme);
        }

        String descText = card.summary().isEmpty() ? card.subtitle() : card.summary();
        float maxTitleW = Math.max(70.0f, rightEdge - titleX - 6.0f);
        if (descText.isEmpty()) {
            float titleSz = 6.9f;
            SatoshiFont.draw(
                graphics,
                SatoshiFont.ellipsize(card.title(), maxTitleW, titleSz, SatoshiWeight.SEMIBOLD),
                titleX, headerY + (headerH - titleSz * 1.04f) * 0.5f, titleSz,
                TextGradient.pearl(alpha, accent, 0.16f, theme),
                SatoshiWeight.SEMIBOLD
            );
        } else {
            float titleSz = 6.7f;
            float descSz = 4.55f;
            float gap = 2.6f;
            float totalBlockH = titleSz + gap + descSz * 1.04f;
            float topY = headerY + (headerH - totalBlockH) * 0.5f;
            SatoshiFont.draw(
                graphics,
                SatoshiFont.ellipsize(card.title(), maxTitleW, titleSz, SatoshiWeight.SEMIBOLD),
                titleX, topY, titleSz,
                TextGradient.pearl(alpha, accent, 0.16f, theme),
                SatoshiWeight.SEMIBOLD
            );
            SatoshiFont.draw(
                graphics,
                SatoshiFont.ellipsize(descText, maxTitleW, descSz, SatoshiWeight.MEDIUM),
                titleX, topY + titleSz + gap, descSz,
                TextGradient.mist(0.82f * alpha, theme),
                SatoshiWeight.MEDIUM
            );
        }

        List<NightChoice> choices = card.choices();
        List<NightControl> settings = card.visibleControls();
        boolean hasBindRow = card.isBindable() && config.keybinds() != null;
        NightSection customSection = card.customSection();

        List<ClientGroup> groups = new ArrayList<>();
        ClientGroup currentGroup = new ClientGroup("", "");

        if (!choices.isEmpty()) {
            currentGroup.rows.add(new ChoicesRowSpec(30.0f));
        }
        for (NightControl ctrl : settings) {
            if (ctrl instanceof NightControl.Separator sep) {
                if (!currentGroup.rows.isEmpty()) {
                    groups.add(currentGroup);
                }
                currentGroup = new ClientGroup(sep.label(), sep.description());
            } else {
                currentGroup.rows.add(new ControlRowSpec(ctrl, NightControlsRenderer.measureClientRowHeight(ctrl)));
            }
        }
        if (!currentGroup.rows.isEmpty()) {
            groups.add(currentGroup);
        }

        if (hasBindRow) {
            ClientGroup shortcutGroup = new ClientGroup(groups.isEmpty() ? "" : "Shortcut", "");
            shortcutGroup.rows.add(new BindRowSpec(30.0f));
            groups.add(shortcutGroup);
        }

        float contentStartY = headerY + headerH + 6.5f;
        float gridBottom = panelH - 10.0f;
        float viewportH = Math.max(40.0f, gridBottom - contentStartY);

        if (groups.isEmpty() && customSection == null) {
            state.detailScroller.updateBounds(0f, 100f, 100f);
            SatoshiFont.drawCentered(
                graphics,
                "No configurable options for " + card.title() + ".",
                areaX + areaW * 0.5f, contentStartY + 40.0f, 5.5f,
                TextGradient.mist(0.68f * alpha, theme),
                SatoshiWeight.MEDIUM
            );
            return;
        }

        float cursorY = 0.0f;
        float groupGap = 7.5f;
        float headingH = 13.5f;
        for (int gIdx = 0; gIdx < groups.size(); gIdx++) {
            ClientGroup g = groups.get(gIdx);
            if (!g.heading.isEmpty()) {
                cursorY += headingH;
            }
            g.relY = cursorY;
            float hSum = 0.0f;
            for (ClientRowSpec spec : g.rows) {
                hSum += spec.height();
            }
            g.cardHeight = hSum;
            cursorY += hSum + (gIdx + 1 < groups.size() ? groupGap : 0.0f);
        }

        float customExtraH = customSection != null
            ? ((groups.isEmpty() ? 0.0f : 10.0f) + customSection.measureHeight(new NightSection.MeasureContext(areaW, theme)))
            : 0.0f;
        float totalContentH = cursorY + customExtraH + 2.0f;
        state.detailScroller.updateBounds(Math.max(0.0f, totalContentH - viewportH), viewportH, totalContentH);

        if (state.pendingScrollToControlId != null) {
            String targetId = state.pendingScrollToControlId;
            state.pendingScrollToControlId = null;
            outer:
            for (ClientGroup g : groups) {
                float rOff = g.relY;
                for (ClientRowSpec spec : g.rows) {
                    if (spec instanceof ControlRowSpec crs && crs.control.id().equals(targetId)) {
                        crs.control.animHighlight = 1.0f;
                        state.detailScroller.scrollTo(Math.max(0.0f, rOff - viewportH * 0.3f));
                        break outer;
                    }
                    rOff += spec.height();
                }
            }
        }

        float scrollOff = state.detailScroller.visualOffset();
        NightRender.enableScissor(graphics, (int) areaX - 2, (int) contentStartY, (int) (areaX + areaW + 10f), (int) gridBottom);

        for (ClientGroup g : groups) {
            float gy = contentStartY + g.relY - scrollOff;
            if (!g.heading.isEmpty()) {
                float headY = gy - headingH + 2.5f;
                if (headY + 12f >= contentStartY - 4f && headY <= gridBottom + 4f) {
                    SatoshiFont.draw(
                        graphics, g.heading,
                        areaX + 3.0f, headY, 5.1f,
                        TextGradient.silver(0.86f * alpha, theme),
                        SatoshiWeight.SEMIBOLD
                    );
                    if (!g.subtitle.isEmpty()) {
                        float hw = SatoshiFont.width(g.heading, 5.1f, SatoshiWeight.SEMIBOLD);
                        SatoshiFont.draw(
                            graphics, "•  " + g.subtitle,
                            areaX + 3.0f + hw + 6.0f, headY + 0.6f, 4.35f,
                            TextGradient.mist(0.62f * alpha, theme),
                            SatoshiWeight.MEDIUM
                        );
                    }
                }
            }

            if (gy + g.cardHeight < contentStartY - 6.0f || gy > gridBottom + 6.0f) {
                continue;
            }

            NightRender.drawRoundedGradient(graphics, areaX, gy, areaW, g.cardHeight, groupR, cardTopFill, cardBotFill);
            NightRender.drawRoundedBorder(graphics, areaX, gy, areaW, g.cardHeight, groupR, 0.85f, cardBorder);

            float ry = gy;
            int nRows = g.rows.size();
            for (int rIdx = 0; rIdx < nRows; rIdx++) {
                ClientRowSpec spec = g.rows.get(rIdx);
                float rh = spec.height();
                boolean roundTop = rIdx == 0;
                boolean roundBot = rIdx == nRows - 1;

                if (ry + rh >= contentStartY - 4.0f && ry <= gridBottom + 4.0f) {
                    switch (spec) {
                        case ChoicesRowSpec ignored -> renderClientChoicesRow(
                            graphics, theme, state, card, cardId, choices,
                            areaX, ry, areaW, rh, rScale, lx, ly, animDt, alpha, interactive
                        );
                        case ControlRowSpec crs -> NightControlsRenderer.renderClientControlRow(
                            graphics, config, state, actions, crs.control,
                            areaX, ry, areaW, rh, roundTop, roundBot, groupR,
                            lx, ly, animDt, dt, alpha, interactive
                        );
                        case BindRowSpec ignored -> renderClientBindRow(
                            graphics, config, state, actions, card, cardId,
                            areaX, ry, areaW, rh, rScale, lx, ly, animDt, alpha, interactive
                        );
                    }
                }

                if (rIdx + 1 < nRows) {
                    NightRender.drawRoundedRect(
                        graphics, areaX + 12.0f, ry + rh - 0.35f, areaW - 24.0f, 0.7f, 0.0f,
                        NightColor.argb(Math.round(18f * alpha), 220, 230, 248)
                    );
                }
                ry += rh;
            }
        }

        if (customSection != null) {
            float sectionStartY = contentStartY + cursorY + (groups.isEmpty() ? 0.0f : 10.0f) - scrollOff;
            customSection.render(new NightSection.RenderContext(
                graphics, state.detailScroller, areaX, areaW, sectionStartY,
                contentStartY, gridBottom, lx, ly, animDt, alpha, interactive, actions
            ));
        }

        state.detailScroller.drawScrollbar(graphics, areaX + areaW + 3.8f, contentStartY, gridBottom, lx, ly, animDt, alpha, interactive, theme);
        NightRender.disableScissor(graphics);
    }

    private static void renderClientChoicesRow(
        GuiGraphicsExtractor graphics,
        NightTheme theme,
        NightScreenState state,
        NightCard card,
        String cardId,
        List<NightChoice> choices,
        float x,
        float y,
        float w,
        float h,
        float rScale,
        float lx,
        float ly,
        float animDt,
        float alpha,
        boolean interactive
    ) {
        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();
        float rightEdge = x + w - 11.5f;
        float wellPad = 1.5f;
        float boxH = 16.5f;
        float segH = boxH - wellPad * 2.0f;
        float wellY = y + (h - boxH) * 0.5f;
        float segGap = 1.0f;
        float lblSize = 4.8f;

        int count = choices.size();
        float[] segWidths = new float[count];
        float totalSegW = wellPad * 2.0f + Math.max(0, count - 1) * segGap;
        for (int i = 0; i < count; i++) {
            NightChoice ch = choices.get(i);
            float iconExtra = ch.icon() != null ? (ch.icon().isItemIcon() ? 12.0f : 10.2f) : 0.0f;
            float sw = Math.max(24.0f, SatoshiFont.width(ch.label(), lblSize, SatoshiWeight.SEMIBOLD) + iconExtra + 9.2f);
            segWidths[i] = sw;
            totalSegW += sw;
        }

        float maxAllowedWellW = w * 0.58f;
        if (totalSegW > maxAllowedWellW && totalSegW > 1.0f) {
            float ratio = maxAllowedWellW / totalSegW;
            totalSegW = wellPad * 2.0f + Math.max(0, count - 1) * segGap;
            for (int i = 0; i < count; i++) {
                segWidths[i] = Math.max(22.0f, segWidths[i] * ratio);
                totalSegW += segWidths[i];
            }
        }

        float[] segRelX = new float[count];
        float rCursor = wellPad;
        for (int i = 0; i < count; i++) {
            segRelX[i] = rCursor;
            rCursor += segWidths[i] + segGap;
        }

        int selIdx = Math.clamp(card.selectedChoice(), 0, Math.max(0, count - 1));
        float targetRelX = count > 0 ? segRelX[selIdx] : wellPad;
        float targetW = count > 0 ? segWidths[selIdx] : 24.0f;

        if (!cardId.equals(state.detailChoiceIndicatorCardId) || state.detailChoiceIndicatorX < 0.0f || state.detailChoiceIndicatorW <= 0.0f) {
            state.detailChoiceIndicatorCardId = cardId;
            state.detailChoiceIndicatorX = targetRelX;
            state.detailChoiceIndicatorW = targetW;
        } else {
            state.detailChoiceIndicatorX = NightRender.approachExp(state.detailChoiceIndicatorX, targetRelX, 20.0f, animDt);
            state.detailChoiceIndicatorW = NightRender.approachExp(state.detailChoiceIndicatorW, targetW, 20.0f, animDt);
        }
        state.detailChoicePressAnim = NightRender.approachExp(state.detailChoicePressAnim, 0.0f, 14.0f, animDt);

        float wellX = rightEdge - totalSegW;
        float wellR = Math.min(4.8f, 4.8f * rScale);
        float segR = Math.min(3.5f, 3.5f * rScale);
        NightRender.drawRoundedRect(graphics, wellX, wellY, totalSegW, boxH, wellR, NightColor.argb(Math.round(212f * alpha), 11, 14, 21));
        NightRender.drawRoundedBorder(graphics, wellX, wellY, totalSegW, boxH, wellR, 0.8f, NightColor.argb(Math.round(38f * alpha), 220, 230, 248));

        float deltaX = targetRelX - state.detailChoiceIndicatorX;
        float travel = Math.abs(deltaX);
        float stretch = Math.min(4.2f, travel * 0.24f);
        float pressPadX = state.detailChoicePressAnim * 0.7f;
        float squishY = Math.min(0.75f, travel * 0.025f + state.detailChoicePressAnim * 0.50f);
        float rawIndX = wellX + state.detailChoiceIndicatorX - (deltaX < 0f ? stretch : 0f) - pressPadX;
        float rawIndRight = wellX + state.detailChoiceIndicatorX + state.detailChoiceIndicatorW + (deltaX > 0f ? stretch : 0f) + pressPadX;
        float indX = Math.max(wellX + wellPad, rawIndX);
        float indW = Math.max(4.0f, Math.min(wellX + totalSegW - wellPad, rawIndRight) - indX);
        float indY = wellY + wellPad + squishY * 0.5f;
        float indH = segH - squishY;

        int hoveredIdx = -1;
        float sy = wellY + wellPad;
        for (int idx = 0; idx < count; idx++) {
            NightChoice ch = choices.get(idx);
            float sx = wellX + segRelX[idx];
            float sw = segWidths[idx];
            NightHitRect sHit = new NightHitRect(sx, sy, sw, segH);
            if (interactive) state.detailModeHitboxes.add(new NightScreenState.DetailModeRect(cardId, idx, sHit));

            boolean hov = interactive && sHit.contains(lx, ly);
            if (hov) hoveredIdx = idx;
            ch.animSelected = NightRender.approachExp(ch.animSelected, (selIdx == idx) ? 1.0f : 0.0f, 18.0f, animDt);
            ch.animHover = NightRender.approachExp(ch.animHover, hov ? 1.0f : 0.0f, 18.0f, animDt);

            float overlapStart = Math.max(sx, indX);
            float overlapEnd = Math.min(sx + sw, indX + indW);
            float cover = Math.clamp((overlapEnd - overlapStart) / Math.max(1.0f, sw), 0.0f, 1.0f);

            if (ch.animHover > 0.02f && cover < 0.85f) {
                NightRender.drawRoundedRect(
                    graphics, sx, sy, sw, segH, segR,
                    NightColor.argb(Math.round(30f * ch.animHover * (1.0f - cover) * alpha), 220, 230, 250)
                );
            }

            if (idx + 1 < count) {
                float divX = sx + sw + segGap * 0.5f - 0.35f;
                float distToPill = Math.min(Math.abs(divX - indX), Math.abs(divX - (indX + indW)));
                boolean coveredByPill = divX >= indX - 1.5f && divX <= indX + indW + 1.5f;
                float divVis = coveredByPill ? 0.0f : Math.clamp(distToPill / 4.0f, 0.0f, 1.0f);
                if (divVis > 0.05f) {
                    NightRender.drawRoundedRect(
                        graphics, divX, wellY + (boxH - 6.5f) * 0.5f, 0.7f, 6.5f, 0.0f,
                        NightColor.argb(Math.round(24f * divVis * alpha), 220, 230, 248)
                    );
                }
            }
        }

        if (count > 0) {
            int pillLeft = NightColor.multiplyAlpha(accent, 0.95f * alpha);
            int pillRight = NightColor.multiplyAlpha(NightColor.lerp(accent, secondary, 0.22f), 0.93f * alpha);
            NightRender.drawRoundedShadow(
                graphics, indX, indY + 0.5f, indW, indH, segR, 3.5f,
                NightColor.multiplyAlpha(accent, (0.22f + 0.12f * state.detailChoicePressAnim) * alpha)
            );
            NightRender.drawRoundedHorizontalGradient(graphics, indX, indY, indW, indH, segR, pillLeft, pillRight);
        }

        for (int idx = 0; idx < count; idx++) {
            NightChoice ch = choices.get(idx);
            float sx = wellX + segRelX[idx];
            float sw = segWidths[idx];

            float overlapStart = Math.max(sx, indX);
            float overlapEnd = Math.min(sx + sw, indX + indW);
            float cover = Math.clamp((overlapEnd - overlapStart) / Math.max(1.0f, sw), 0.0f, 1.0f);

            boolean hasIcon = ch.icon() != null;
            float icSz = hasIcon ? (ch.icon().isItemIcon() ? 9.8f : 8.0f) : 0.0f;
            String lbl = SatoshiFont.ellipsize(ch.label(), sw - (hasIcon ? 15f : 6f), lblSize, SatoshiWeight.SEMIBOLD);
            SatoshiWeight drawWeight = cover > 0.5f ? SatoshiWeight.SEMIBOLD : SatoshiWeight.MEDIUM;
            float semiboldW = SatoshiFont.width(lbl, lblSize, SatoshiWeight.SEMIBOLD);
            float actualW = SatoshiFont.width(lbl, lblSize, drawWeight);
            float groupW = (hasIcon ? (icSz + 3.2f) : 0.0f) + semiboldW;
            float startX = sx + (sw - groupW) * 0.5f;

            if (hasIcon) {
                int icCol = ch.icon().isItemIcon()
                    ? NightColor.argb(Math.round(255f * alpha), 255, 255, 255)
                    : NightColor.lerp(
                        NightColor.argb(Math.round((175f + 60f * ch.animHover) * alpha), 225, 233, 248),
                        NightColor.argb(Math.round(255f * alpha), 255, 255, 255),
                        cover
                    );
                NightRender.drawIcon(graphics, ch.icon(), startX, sy + (segH - icSz) * 0.5f, icSz, icCol);
                startX += icSz + 3.2f;
            }

            TextGradient baseGrad = TextGradient.silver((0.80f + 0.16f * ch.animHover) * alpha, theme);
            TextGradient txtGrad = TextGradient.lerp(
                baseGrad,
                TextGradient.solid(NightColor.argb(Math.round(255f * alpha), 255, 255, 255)),
                cover
            );
            SatoshiFont.draw(
                graphics, lbl,
                startX + (semiboldW - actualW) * 0.5f,
                sy + (segH - lblSize * 1.05f) * 0.5f, lblSize,
                txtGrad, drawWeight
            );
        }

        int expIdx = hoveredIdx >= 0 ? hoveredIdx : selIdx;
        String expDesc = count > 0 ? choices.get(expIdx).description() : "";
        drawClientRowLabel(graphics, "Mode", expDesc, x + 12.0f, y, h, Math.max(60.0f, wellX - (x + 12.0f) - 10.0f), alpha, theme);
    }

    private static void renderClientBindRow(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        NightCard card,
        String cardId,
        float x,
        float y,
        float w,
        float h,
        float rScale,
        float lx,
        float ly,
        float animDt,
        float alpha,
        boolean interactive
    ) {
        NightKeybindProvider kbProvider = config.keybinds();
        if (kbProvider == null) {
            return;
        }
        NightTheme theme = config.theme();
        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();
        NightInputBind curBind = kbProvider.getBind(cardId);
        BindMode curMode = kbProvider.getBindMode(cardId);
        boolean listening = cardId.equals(state.listeningBindId);

        float rightEdge = x + w - 11.5f;
        float boxH = 16.5f;
        float boxY = y + (h - boxH) * 0.5f;
        float ctrlR = Math.min(4.6f, 4.6f * rScale);

        if (curBind.isBound() && !listening) {
            NightHitRect clrHit = new NightHitRect(rightEdge - boxH, boxY, boxH, boxH);
            if (interactive) {
                state.detailBindClearHitbox = clrHit;
            }
            boolean clrHov = interactive && clrHit.contains(lx, ly);
            int danger = theme.dangerColor();
            NightRender.drawRoundedRect(
                graphics, clrHit.x(), clrHit.y(), clrHit.w(), clrHit.h(), ctrlR,
                clrHov ? NightColor.multiplyAlpha(danger, 0.28f * alpha) : NightColor.argb(Math.round(195f * alpha), 12, 15, 22)
            );
            NightRender.drawRoundedBorder(
                graphics, clrHit.x(), clrHit.y(), clrHit.w(), clrHit.h(), ctrlR, 0.8f,
                clrHov ? NightColor.multiplyAlpha(danger, 0.85f * alpha) : NightColor.argb(Math.round(42f * alpha), 220, 230, 248)
            );
            NightRender.drawIcon(
                graphics, LucideIcon.X_CLOSE, clrHit.x() + (boxH - 8.0f) * 0.5f, clrHit.y() + (boxH - 8.0f) * 0.5f, 8.0f,
                clrHov ? NightColor.multiplyAlpha(danger, alpha) : NightColor.argb(Math.round(180f * alpha), 235, 242, 255)
            );
            if (clrHov && actions != null) {
                actions.pushTooltip("Clear Keybind", "Remove the assigned key for " + card.title() + ".", lx, ly);
            }
            rightEdge = clrHit.x() - 4.5f;
        }

        String keyLbl = listening ? "Press key..." : (curBind.isBound() ? curBind.formatLabel() : "None");
        float keyFont = 4.85f;
        float keyW = Math.max(25.0f, SatoshiFont.width(keyLbl, keyFont, SatoshiWeight.SEMIBOLD) + 9.5f);
        NightHitRect keyHit = new NightHitRect(rightEdge - keyW, boxY, keyW, boxH);
        if (interactive) {
            state.bindBadgeHitboxes.add(new NightScreenState.IdRect(cardId, keyHit));
        }
        boolean keyHov = interactive && keyHit.contains(lx, ly);
        if (keyHov && actions != null) {
            actions.pushTooltip(
                "Keybind",
                card.isToggleable()
                    ? "Left click to assign a key. Right click for keybind options."
                    : "Left click to assign a key.",
                lx, ly
            );
        }

        float pulse = listening ? ((float) Math.sin(state.elapsedSeconds * 7.5f) * 0.5f + 0.5f) : 0.0f;
        int keyBg = listening
            ? NightColor.multiplyAlpha(accent, (0.34f + 0.16f * pulse) * alpha)
            : NightColor.argb(Math.round((keyHov ? 222f : 198f) * alpha), 12, 15, 22);
        int keyRim = (listening || curBind.isBound())
            ? NightColor.multiplyAlpha(accent, (listening ? 0.96f : 0.68f) * alpha)
            : NightColor.argb(Math.round((keyHov ? 76f : 44f) * alpha), 220, 230, 248);
        NightRender.drawRoundedRect(graphics, keyHit.x(), keyHit.y(), keyHit.w(), keyHit.h(), ctrlR, keyBg);
        NightRender.drawRoundedBorder(graphics, keyHit.x(), keyHit.y(), keyHit.w(), keyHit.h(), ctrlR, 0.8f, keyRim);
        SatoshiFont.drawCentered(
            graphics, keyLbl,
            keyHit.centerX(), keyHit.y() + (boxH - keyFont * 1.04f) * 0.5f, keyFont,
            (listening || curBind.isBound()) ? TextGradient.accent(0.98f * alpha, accent, theme) : TextGradient.mist(0.84f * alpha, theme),
            SatoshiWeight.SEMIBOLD
        );
        rightEdge = keyHit.x() - 6.0f;

        BindMode hoveredMode = null;
        if (card.isToggleable()) {
            hoveredMode = renderSlidingBindModeSelector(
                graphics, state, theme, cardId, curMode,
                rightEdge, boxY, boxH, ctrlR, rScale,
                lx, ly, animDt, alpha, interactive
            );
            rightEdge -= measureBindModeWellWidth() + 10.0f;
        }

        BindMode shownMode = hoveredMode != null ? hoveredMode : curMode;
        String desc = card.isToggleable()
            ? shownMode.description()
            : "Runs once each time the bound key is pressed.";
        drawClientRowLabel(graphics, "Keybind", desc, x + 12.0f, y, h, Math.max(60.0f, rightEdge - (x + 12.0f) - 4.0f), alpha, theme);
    }

    private static float measureBindModeWellWidth() {
        BindMode[] modes = BindMode.values();
        float wellPad = 1.5f;
        float segGap = 1.0f;
        float wellW = wellPad * 2.0f + segGap * (modes.length - 1);
        for (BindMode m : modes) {
            wellW += SatoshiFont.width(m.label(), 4.75f, SatoshiWeight.SEMIBOLD) + 8.6f;
        }
        return wellW;
    }

    private static BindMode renderSlidingBindModeSelector(
        GuiGraphicsExtractor graphics,
        NightScreenState state,
        NightTheme theme,
        String cardId,
        BindMode curMode,
        float rightEdgeX,
        float boxY,
        float boxH,
        float wellR,
        float rScale,
        float lx,
        float ly,
        float animDt,
        float alpha,
        boolean interactive
    ) {
        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();
        BindMode[] modes = BindMode.values();
        float wellPad = 1.5f;
        float segGap = 1.0f;
        float segH = boxH - wellPad * 2.0f;
        float segFont = 4.75f;

        float[] mWidths = new float[modes.length];
        float[] mRelX = new float[modes.length];
        float relCursor = wellPad;
        for (int i = 0; i < modes.length; i++) {
            float mw = SatoshiFont.width(modes[i].label(), segFont, SatoshiWeight.SEMIBOLD) + 8.6f;
            mWidths[i] = mw;
            mRelX[i] = relCursor;
            relCursor += mw + segGap;
        }
        float wellW = relCursor - segGap + wellPad;
        float wellX = rightEdgeX - wellW;

        int selOrd = Math.clamp(curMode.ordinal(), 0, modes.length - 1);
        float targetRelX = mRelX[selOrd];
        float targetW = mWidths[selOrd];

        if (!cardId.equals(state.detailBindIndicatorCardId) || state.detailBindIndicatorX < 0.0f || state.detailBindIndicatorW <= 0.0f) {
            state.detailBindIndicatorCardId = cardId;
            state.detailBindIndicatorX = targetRelX;
            state.detailBindIndicatorW = targetW;
        } else {
            state.detailBindIndicatorX = NightRender.approachExp(state.detailBindIndicatorX, targetRelX, 20.0f, animDt);
            state.detailBindIndicatorW = NightRender.approachExp(state.detailBindIndicatorW, targetW, 20.0f, animDt);
        }
        state.detailBindPressAnim = NightRender.approachExp(state.detailBindPressAnim, 0.0f, 14.0f, animDt);

        NightRender.drawRoundedRect(graphics, wellX, boxY, wellW, boxH, wellR, NightColor.argb(Math.round(212f * alpha), 11, 14, 21));
        NightRender.drawRoundedBorder(graphics, wellX, boxY, wellW, boxH, wellR, 0.8f, NightColor.argb(Math.round(38f * alpha), 220, 230, 248));

        float deltaX = targetRelX - state.detailBindIndicatorX;
        float travel = Math.abs(deltaX);
        float stretch = Math.min(4.2f, travel * 0.24f);
        float pressPadX = state.detailBindPressAnim * 0.7f;
        float squishY = Math.min(0.75f, travel * 0.025f + state.detailBindPressAnim * 0.50f);
        float rawIndX = wellX + state.detailBindIndicatorX - (deltaX < 0f ? stretch : 0f) - pressPadX;
        float rawIndRight = wellX + state.detailBindIndicatorX + state.detailBindIndicatorW + (deltaX > 0f ? stretch : 0f) + pressPadX;
        float indX = Math.max(wellX + wellPad, rawIndX);
        float indW = Math.max(4.0f, Math.min(wellX + wellW - wellPad, rawIndRight) - indX);
        float indY = boxY + wellPad + squishY * 0.5f;
        float indH = segH - squishY;
        float segR = Math.min(3.3f, 3.3f * rScale);

        BindMode hoveredMode = null;
        float my = boxY + wellPad;
        for (int i = 0; i < modes.length; i++) {
            BindMode m = modes[i];
            float mx = wellX + mRelX[i];
            float mw = mWidths[i];
            NightHitRect mHit = new NightHitRect(mx, my, mw, segH);
            if (interactive) {
                state.detailBindModeHitboxes.add(new NightScreenState.DetailBindModeRect(cardId, m, mHit));
            }
            boolean mHov = interactive && mHit.contains(lx, ly);
            if (mHov) hoveredMode = m;

            float overlapStart = Math.max(mx, indX);
            float overlapEnd = Math.min(mx + mw, indX + indW);
            float cover = Math.clamp((overlapEnd - overlapStart) / Math.max(1.0f, mw), 0.0f, 1.0f);

            if (mHov && cover < 0.85f) {
                NightRender.drawRoundedRect(
                    graphics, mx, my, mw, segH, segR,
                    NightColor.argb(Math.round(30f * (1.0f - cover) * alpha), 220, 230, 250)
                );
            }

            if (i + 1 < modes.length) {
                float divX = mx + mw + segGap * 0.5f - 0.35f;
                float distToPill = Math.min(Math.abs(divX - indX), Math.abs(divX - (indX + indW)));
                boolean coveredByPill = divX >= indX - 1.5f && divX <= indX + indW + 1.5f;
                float divVis = coveredByPill ? 0.0f : Math.clamp(distToPill / 4.0f, 0.0f, 1.0f);
                if (divVis > 0.05f) {
                    NightRender.drawRoundedRect(
                        graphics, divX, boxY + (boxH - 6.5f) * 0.5f, 0.7f, 6.5f, 0.0f,
                        NightColor.argb(Math.round(24f * divVis * alpha), 220, 230, 248)
                    );
                }
            }
        }

        int pillLeft = NightColor.multiplyAlpha(accent, 0.95f * alpha);
        int pillRight = NightColor.multiplyAlpha(NightColor.lerp(accent, secondary, 0.22f), 0.93f * alpha);
        NightRender.drawRoundedShadow(
            graphics, indX, indY + 0.5f, indW, indH, segR, 3.5f,
            NightColor.multiplyAlpha(accent, (0.22f + 0.12f * state.detailBindPressAnim) * alpha)
        );
        NightRender.drawRoundedHorizontalGradient(graphics, indX, indY, indW, indH, segR, pillLeft, pillRight);

        for (int i = 0; i < modes.length; i++) {
            BindMode m = modes[i];
            float mx = wellX + mRelX[i];
            float mw = mWidths[i];
            NightHitRect mHit = new NightHitRect(mx, my, mw, segH);
            boolean mHov = interactive && mHit.contains(lx, ly);

            float overlapStart = Math.max(mx, indX);
            float overlapEnd = Math.min(mx + mw, indX + indW);
            float cover = Math.clamp((overlapEnd - overlapStart) / Math.max(1.0f, mw), 0.0f, 1.0f);

            SatoshiWeight weight = cover > 0.5f ? SatoshiWeight.SEMIBOLD : SatoshiWeight.MEDIUM;
            TextGradient baseGrad = TextGradient.silver((mHov ? 0.96f : 0.80f) * alpha, theme);
            TextGradient txtGrad = TextGradient.lerp(
                baseGrad,
                TextGradient.solid(NightColor.argb(Math.round(255f * alpha), 255, 255, 255)),
                cover
            );
            SatoshiFont.drawCentered(
                graphics, m.label(),
                mx + mw * 0.5f, my + (segH - segFont * 1.05f) * 0.5f, segFont,
                txtGrad, weight
            );
        }

        return hoveredMode;
    }

    private static void drawClientRowLabel(
        GuiGraphicsExtractor graphics,
        String title,
        String desc,
        float x,
        float rowY,
        float rowH,
        float maxDescW,
        float alpha,
        NightTheme theme
    ) {
        float titleSz = 5.4f;
        if (desc == null || desc.isEmpty()) {
            SatoshiFont.draw(
                graphics, title,
                x, rowY + (rowH - titleSz * 1.04f) * 0.5f, titleSz,
                TextGradient.silver(0.96f * alpha, theme),
                SatoshiWeight.SEMIBOLD
            );
            return;
        }
        float descSz = 4.25f;
        float gap = 2.5f;
        float totalH = titleSz + gap + descSz * 1.04f;
        float startY = rowY + (rowH - totalH) * 0.5f;
        SatoshiFont.draw(
            graphics, title,
            x, startY, titleSz,
            TextGradient.silver(0.96f * alpha, theme),
            SatoshiWeight.SEMIBOLD
        );
        SatoshiFont.draw(
            graphics,
            SatoshiFont.ellipsize(desc, maxDescW, descSz, SatoshiWeight.MEDIUM),
            x, startY + titleSz + gap, descSz,
            TextGradient.mist(0.76f * alpha, theme),
            SatoshiWeight.MEDIUM
        );
    }

    private static void renderClassicDetail(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        NightCard card,
        String cardId,
        float panelW,
        float panelH,
        float lx,
        float ly,
        float animDt,
        float dt,
        float alpha,
        boolean interactive
    ) {
        NightTheme theme = config.theme();
        boolean clientLayout = theme.layoutStyle() == NightLayoutStyle.CLIENT;
        float rScale = theme.cornerRadiusScale();
        int accent = theme.accentColor();
        float cardR = (clientLayout ? 9.5f : 12.0f) * rScale;
        float slideY = (1.0f - alpha) * 6.0f;

        float areaX = NightChrome.contentLeftX(theme);
        float areaW = NightChrome.contentWidth(theme, panelW);
        float headerY = 46.0f + slideY;
        float headerH = 35.0f;

        boolean enabledNow = card.isToggleable() && card.isEnabled();
        state.detailMasterToggleAnim = NightRender.approachExp(state.detailMasterToggleAnim, enabledNow ? 1.0f : 0.0f, 16.0f, animDt);

        NightRender.drawThemedGlassCard(
            graphics, areaX, headerY, areaW, headerH, cardR,
            40f, 23f, 62f, 26f, alpha, state.detailMasterToggleAnim * 0.7f, 0f, theme
        );

        float backW = 5.5f + 9.2f + 3.0f + SatoshiFont.width("Back", 5.3f, SatoshiWeight.SEMIBOLD) + 6.0f;
        NightHitRect backBtn = new NightHitRect(areaX + 7.5f, headerY + (headerH - 18.5f) * 0.5f, backW, 18.5f);
        if (interactive) state.detailBackHitbox = backBtn;
        state.detailBackHover = NightRender.approachExp(state.detailBackHover, (interactive && backBtn.contains(lx, ly)) ? 1.0f : 0.0f, 18.0f, animDt);
        NightRender.drawThemedGlassCard(
            graphics, backBtn.x(), backBtn.y(), backBtn.w(), backBtn.h(), Math.min(9.25f, 9.25f * rScale),
            34f + 28f * state.detailBackHover, 20f + 16f * state.detailBackHover,
            56f + 34f * state.detailBackHover, 26f + 16f * state.detailBackHover,
            alpha, 0f, state.detailBackHover, theme
        );
        NightRender.drawIcon(graphics, LucideIcon.ARROW_LEFT, backBtn.x() + 5.5f, backBtn.y() + (backBtn.h() - 9.2f) * 0.5f, 9.2f, NightColor.argb(Math.round(235f * alpha), 255, 255, 255));
        SatoshiFont.draw(graphics, "Back", backBtn.x() + 17.7f, backBtn.y() + (backBtn.h() - 5.3f) * 0.5f, 5.3f, TextGradient.pearl(0.95f * alpha, accent, 0.22f, theme), SatoshiWeight.SEMIBOLD);

        float leadIconX = backBtn.x() + backBtn.w() + 8.0f;
        if (card.icon().isItemIcon()) {
            NightRender.drawIcon(graphics, card.icon(), leadIconX, headerY + (headerH - 15.5f) * 0.5f, 15.5f, NightColor.argb(Math.round(255f * alpha), 255, 255, 255));
        } else {
            NightRender.drawIcon(graphics, card.icon(), leadIconX + 1.0f, headerY + (headerH - 13.5f) * 0.5f, 13.5f, NightColor.multiplyAlpha(accent, alpha));
        }
        float titleTextX = leadIconX + 19.5f;
        SatoshiFont.draw(graphics, card.title(), titleTextX, headerY + 7.4f, 7.2f, TextGradient.pearl(alpha, accent, 0.32f, theme), SatoshiWeight.SEMIBOLD);

        float rightControlEdge = areaX + areaW - 9.5f;
        NightHeaderAccessory accessory = card.headerAccessory();
        if (accessory != null) {
            float consumed = accessory.render(graphics, rightControlEdge, headerY, headerH, alpha, theme);
            rightControlEdge -= consumed;
        }

        if (card.onAction() != null && !card.isToggleable()) {
            float runW = Math.max(26f, SatoshiFont.width(card.actionLabel(), 5.2f, SatoshiWeight.SEMIBOLD) + 12.5f);
            NightHitRect runBtn = new NightHitRect(rightControlEdge - runW, headerY + (headerH - 18.0f) * 0.5f, runW, 18.0f);
            if (interactive) state.detailMasterHitbox = runBtn;
            state.detailMasterHover = NightRender.approachExp(state.detailMasterHover, (interactive && runBtn.contains(lx, ly)) ? 1.0f : 0.0f, 16.0f, animDt);
            NightRender.drawGlassCard(
                graphics, runBtn.x(), runBtn.y(), runBtn.w(), runBtn.h(), Math.min(9.0f, 9.0f * rScale),
                NightColor.multiplyAlpha(accent, (0.35f + 0.25f * state.detailMasterHover) * alpha),
                NightColor.multiplyAlpha(accent, (0.22f + 0.18f * state.detailMasterHover) * alpha),
                NightColor.multiplyAlpha(accent, 0.85f * alpha),
                NightColor.multiplyAlpha(accent, 0.45f * alpha)
            );
            SatoshiFont.drawCentered(graphics, card.actionLabel(), runBtn.centerX(), runBtn.y() + (runBtn.h() - 5.2f) * 0.5f, 5.2f, TextGradient.pearl(alpha, accent, 0.2f, theme), SatoshiWeight.SEMIBOLD);
            rightControlEdge = runBtn.x() - 7.0f;
            if (card.isBindable() && config.keybinds() != null) {
                float consumed = NightCardsView.renderKeybindPill(graphics, config, state, actions, cardId, rightControlEdge, headerY + (headerH - 11.5f) * 0.5f, lx, ly, 1f, alpha, true, interactive);
                rightControlEdge -= consumed;
            }
        } else if (card.isToggleable()) {
            float swX = rightControlEdge - 24.0f;
            float swY = headerY + (headerH - 13.0f) * 0.5f;
            NightHitRect mHit = new NightHitRect(swX - 4f, swY - 4f, 32f, 21f);
            if (interactive) state.detailMasterHitbox = mHit;
            state.detailMasterHover = NightRender.approachExp(state.detailMasterHover, (interactive && mHit.contains(lx, ly)) ? 1.0f : 0.0f, 16.0f, animDt);
            NightRender.drawSwitch(graphics, swX, swY, 24f, 13.0f, state.detailMasterToggleAnim, state.detailMasterHover, alpha, theme);
            rightControlEdge = swX - 7.0f;
            if (card.isBindable() && config.keybinds() != null) {
                float consumed = NightCardsView.renderKeybindPill(graphics, config, state, actions, cardId, rightControlEdge, headerY + (headerH - 11.5f) * 0.5f, lx, ly, 1f, alpha, true, interactive);
                rightControlEdge -= consumed;
            }
        } else if (card.isBindable() && config.keybinds() != null) {
            float consumed = NightCardsView.renderKeybindPill(graphics, config, state, actions, cardId, rightControlEdge, headerY + (headerH - 11.5f) * 0.5f, lx, ly, 1f, alpha, true, interactive);
            rightControlEdge -= consumed;
        }

        List<NightControl> settings = card.visibleControls();
        if (!settings.isEmpty()) {
            long realCount = settings.stream().filter(c -> !(c instanceof NightControl.Separator)).count();
            String countTxt = realCount + (realCount == 1 ? " Setting" : " Settings");
            float countW = SatoshiFont.width(countTxt, 4.55f, SatoshiWeight.SEMIBOLD) + 10.0f;
            float countX = rightControlEdge - countW;
            float countY = headerY + (headerH - 11.5f) * 0.5f;
            if (countX > titleTextX + 140.0f) {
                NightRender.drawRoundedRect(graphics, countX, countY, countW, 11.5f, 5.75f, NightColor.argb(Math.round(24f * alpha), 215, 226, 248));
                SatoshiFont.drawCentered(graphics, countTxt, countX + countW * 0.5f, countY + (11.5f - 4.55f) * 0.5f, 4.55f, TextGradient.silver(0.84f * alpha, theme), SatoshiWeight.SEMIBOLD);
                rightControlEdge = countX - 7.0f;
            }
        }

        SatoshiFont.draw(
            graphics,
            SatoshiFont.ellipsize(card.summary().isEmpty() ? card.subtitle() : card.summary(), Math.max(80f, rightControlEdge - titleTextX - 4f), 4.65f, SatoshiWeight.MEDIUM),
            titleTextX, headerY + 20.0f, 4.65f,
            TextGradient.mist(0.84f * alpha, theme), SatoshiWeight.MEDIUM
        );

        float contentStartY = headerY + headerH + 5.5f;

        boolean hasBuiltInBindRow = card.isBindable() && config.keybinds() != null;
        if (hasBuiltInBindRow) {
            NightKeybindProvider kbProvider = config.keybinds();
            NightInputBind curBind = kbProvider.getBind(cardId);
            BindMode curMode = kbProvider.getBindMode(cardId);
            boolean listening = cardId.equals(state.listeningBindId);

            float bindRowH = 28.5f;
            float bindRowR = (clientLayout ? 8.5f : 10.0f) * rScale;
            NightRender.drawThemedGlassCard(graphics, areaX, contentStartY, areaW, bindRowH, bindRowR, 28f, 17f, 46f, 20f, alpha, curBind.isBound() ? 0.25f : 0f, 0f, theme);

            NightRender.drawIcon(graphics, LucideIcon.MOUSE, areaX + 9.5f, contentStartY + (bindRowH - 9.5f) * 0.5f, 9.5f, NightColor.multiplyAlpha(accent, 0.92f * alpha));

            float bindRightEdge = areaX + areaW - 9.0f;
            float pillH = 15.0f;
            float pillY = contentStartY + (bindRowH - pillH) * 0.5f;

            if (curBind.isBound() && !listening) {
                float clrSz = 15.0f;
                NightHitRect clrHit = new NightHitRect(bindRightEdge - clrSz, pillY, clrSz, clrSz);
                if (interactive) {
                    state.detailBindClearHitbox = clrHit;
                }
                boolean clrHov = interactive && clrHit.contains(lx, ly);
                int danger = theme.dangerColor();
                NightRender.drawRoundedRect(
                    graphics, clrHit.x(), clrHit.y(), clrHit.w(), clrHit.h(), Math.min(5.5f, 5.5f * rScale),
                    clrHov ? NightColor.multiplyAlpha(danger, 0.30f * alpha) : NightColor.argb(Math.round(22f * alpha), 220, 230, 248)
                );
                NightRender.drawRoundedBorder(
                    graphics, clrHit.x(), clrHit.y(), clrHit.w(), clrHit.h(), Math.min(5.5f, 5.5f * rScale), 0.75f,
                    clrHov ? NightColor.multiplyAlpha(danger, 0.85f * alpha) : NightColor.argb(Math.round(38f * alpha), 220, 230, 248)
                );
                NightRender.drawIcon(
                    graphics, LucideIcon.X_CLOSE, clrHit.x() + 3.5f, clrHit.y() + 3.5f, 8.0f,
                    clrHov ? NightColor.multiplyAlpha(danger, alpha) : NightColor.argb(Math.round(180f * alpha), 235, 242, 255)
                );
                if (clrHov && actions != null) {
                    actions.pushTooltip("Clear Keybind", "Remove the assigned key for " + card.title() + ".", lx, ly);
                }
                bindRightEdge = clrHit.x() - 4.5f;
            }

            String keyBtnLbl = listening ? "Press key..." : (curBind.isBound() ? curBind.formatLabel() : "Click to bind");
            float keyBtnFont = 4.8f;
            float keyBtnW = Math.max(26.0f, SatoshiFont.width(keyBtnLbl, keyBtnFont, SatoshiWeight.SEMIBOLD) + 10.5f);
            NightHitRect keyBtnHit = new NightHitRect(bindRightEdge - keyBtnW, pillY, keyBtnW, pillH);
            if (interactive) {
                state.bindBadgeHitboxes.add(new NightScreenState.IdRect(cardId, keyBtnHit));
            }
            boolean keyBtnHov = interactive && keyBtnHit.contains(lx, ly);
            float pulse = listening ? ((float) Math.sin(state.elapsedSeconds * 7.5f) * 0.5f + 0.5f) : 0.0f;
            int kbBg = listening
                ? NightColor.multiplyAlpha(accent, (0.36f + 0.16f * pulse) * alpha)
                : (curBind.isBound()
                    ? NightColor.multiplyAlpha(accent, (0.20f + (keyBtnHov ? 0.10f : 0.0f)) * alpha)
                    : NightColor.argb(Math.round((24f + (keyBtnHov ? 22f : 0f)) * alpha), 215, 226, 248));
            int kbRim = (listening || curBind.isBound())
                ? NightColor.multiplyAlpha(accent, (listening ? 0.96f : 0.72f) * alpha)
                : NightColor.argb(Math.round((44f + (keyBtnHov ? 30f : 0f)) * alpha), 220, 230, 248);
            float kbR = Math.min(5.5f, 5.5f * rScale);
            NightRender.drawRoundedRect(graphics, keyBtnHit.x(), keyBtnHit.y(), keyBtnHit.w(), keyBtnHit.h(), kbR, kbBg);
            NightRender.drawRoundedBorder(graphics, keyBtnHit.x(), keyBtnHit.y(), keyBtnHit.w(), keyBtnHit.h(), kbR, 0.8f, kbRim);
            SatoshiFont.drawCentered(
                graphics, keyBtnLbl, keyBtnHit.centerX(), keyBtnHit.y() + (pillH - keyBtnFont) * 0.5f, keyBtnFont,
                (listening || curBind.isBound()) ? TextGradient.accent(0.98f * alpha, accent, theme) : TextGradient.pearl(0.92f * alpha, accent, 0.20f, theme),
                SatoshiWeight.SEMIBOLD
            );
            bindRightEdge = keyBtnHit.x() - 7.0f;

            BindMode hoveredBindMode = null;
            if (card.isToggleable()) {
                hoveredBindMode = renderSlidingBindModeSelector(
                    graphics, state, theme, cardId, curMode,
                    bindRightEdge, pillY - 0.75f, 16.5f, Math.min(5.5f, 5.5f * rScale), rScale,
                    lx, ly, animDt, alpha, interactive
                );
                bindRightEdge -= measureBindModeWellWidth() + 6.0f;
            }

            BindMode shownMode = hoveredBindMode != null ? hoveredBindMode : curMode;
            String bindDesc = card.isToggleable()
                ? shownMode.description()
                : "Runs once each time the bound key is pressed.";
            float bindTextX = areaX + 23.0f;
            float maxBindTextW = Math.max(60.0f, bindRightEdge - bindTextX - 6.0f);
            float bTotalH = 5.25f + 2.3f + 4.25f * 1.04f;
            float bStartY = contentStartY + (bindRowH - bTotalH) * 0.5f;
            SatoshiFont.draw(graphics, "Keybind", bindTextX, bStartY, 5.25f, TextGradient.pearl(alpha, accent, 0.24f, theme), SatoshiWeight.SEMIBOLD);
            SatoshiFont.draw(
                graphics,
                SatoshiFont.ellipsize(bindDesc, maxBindTextW, 4.25f, SatoshiWeight.MEDIUM),
                bindTextX, bStartY + 5.25f + 2.3f, 4.25f,
                TextGradient.mist(0.80f * alpha, theme),
                SatoshiWeight.MEDIUM
            );

            contentStartY += bindRowH + 5.5f;
        }

        List<NightChoice> choices = card.choices();
        if (!choices.isEmpty()) {
            boolean anyChoiceDesc = choices.stream().anyMatch(c -> !c.description().isEmpty());
            float modeBarH = anyChoiceDesc ? 34.0f : 25.0f;
            NightRender.drawThemedGlassCard(graphics, areaX, contentStartY, areaW, modeBarH, (clientLayout ? 8.5f : 10.0f) * rScale, 28f, 17f, 46f, 20f, alpha, 0f, 0f, theme);
            NightRender.drawIcon(graphics, LucideIcon.LAYERS, areaX + 10f, contentStartY + 8.0f, 9.0f, NightColor.multiplyAlpha(accent, 0.90f * alpha));
            SatoshiFont.draw(graphics, "Mode", areaX + 22f, contentStartY + 9.4f, 5.5f, TextGradient.silver(0.94f * alpha, theme), SatoshiWeight.SEMIBOLD);

            float segAreaX = areaX + 58.0f;
            float segAreaW = areaW - 67.0f;
            float gap = 6.5f;
            int count = choices.size();
            float segW = (segAreaW - gap * (count - 1)) / (float) count;
            float segH = 16.5f;
            float segY = contentStartY + 4.2f;

            int hoveredChoiceIdx = -1;
            for (int idx = 0; idx < count; idx++) {
                NightChoice ch = choices.get(idx);
                float sx = segAreaX + idx * (segW + gap);
                NightHitRect sHit = new NightHitRect(sx, segY, segW, segH);
                if (interactive) state.detailModeHitboxes.add(new NightScreenState.DetailModeRect(cardId, idx, sHit));
                boolean selected = card.selectedChoice() == idx;
                boolean hov = interactive && sHit.contains(lx, ly);
                if (hov) hoveredChoiceIdx = idx;
                ch.animSelected = NightRender.approachExp(ch.animSelected, selected ? 1.0f : 0.0f, 18.0f, animDt);
                ch.animHover = NightRender.approachExp(ch.animHover, hov ? 1.0f : 0.0f, 18.0f, animDt);

                boolean isItem = ch.icon().isItemIcon();
                float pillR = Math.min(8.25f, 8.25f * rScale);

                if (isItem) {
                    int fill = NightColor.lerp(
                        NightColor.argb(Math.round((20f + 20f * ch.animHover) * alpha), 215, 226, 248),
                        NightColor.multiplyAlpha(accent, 0.26f * alpha),
                        ch.animSelected
                    );
                    int border = NightColor.lerp(
                        NightColor.argb(Math.round(44f * alpha), 220, 230, 248),
                        NightColor.multiplyAlpha(accent, 0.92f * alpha),
                        ch.animSelected
                    );
                    NightRender.drawRoundedRect(graphics, sx, segY, segW, segH, pillR, fill);
                    NightRender.drawRoundedBorder(graphics, sx, segY, segW, segH, pillR, 0.9f, border);

                    float iconSz = 11.8f;
                    float lblSize = 5.2f;
                    float lblW = SatoshiFont.width(ch.label(), lblSize, SatoshiWeight.SEMIBOLD);
                    float groupW = iconSz + 4.2f + lblW;
                    float groupStartX = sx + (segW - groupW) * 0.5f;

                    NightRender.drawIcon(graphics, ch.icon(), groupStartX, segY + (segH - iconSz) * 0.5f, iconSz, NightColor.argb(Math.round(255f * alpha), 255, 255, 255));
                    TextGradient textGrad = ch.animSelected > 0.55f
                        ? TextGradient.accent(alpha, accent, theme)
                        : TextGradient.pearl((0.80f + 0.20f * ch.animHover) * alpha, accent, 0.22f, theme);
                    SatoshiFont.draw(graphics, ch.label(), groupStartX + iconSz + 4.2f, segY + (segH - lblSize) * 0.5f, lblSize, textGrad, SatoshiWeight.SEMIBOLD);
                } else {
                    int fill = NightColor.lerp(
                        NightColor.argb(Math.round((20f + 20f * ch.animHover) * alpha), 215, 226, 248),
                        NightColor.argb(Math.round(248f * alpha), 248, 250, 255),
                        ch.animSelected
                    );
                    int border = NightColor.lerp(
                        NightColor.argb(Math.round(44f * alpha), 220, 230, 248),
                        NightColor.argb(Math.round(255f * alpha), 255, 255, 255),
                        ch.animSelected
                    );
                    NightRender.drawRoundedRect(graphics, sx, segY, segW, segH, pillR, fill);
                    NightRender.drawRoundedBorder(graphics, sx, segY, segW, segH, pillR, 0.85f, border);

                    float iconSz = 8.4f;
                    float lblSize = 5.2f;
                    float lblW = SatoshiFont.width(ch.label(), lblSize, SatoshiWeight.SEMIBOLD);
                    float groupW = iconSz + 4.2f + lblW;
                    float groupStartX = sx + (segW - groupW) * 0.5f;

                    int chIconTint = NightColor.lerp(
                        NightColor.argb(Math.round((195f + 50f * ch.animHover) * alpha), 240, 245, 255),
                        NightColor.argb(Math.round(255f * alpha), 17, 20, 28),
                        ch.animSelected
                    );
                    NightRender.drawIcon(graphics, ch.icon(), groupStartX, segY + (segH - iconSz) * 0.5f, iconSz, chIconTint);

                    TextGradient textGrad = ch.animSelected > 0.55f
                        ? new TextGradient(0xFF11141C, 0xFF181C27, 0xFF202634, 0xFF11141C).withOpacity(alpha)
                        : TextGradient.pearl((0.80f + 0.20f * ch.animHover) * alpha, accent, 0.22f, theme);
                    SatoshiFont.draw(graphics, ch.label(), groupStartX + iconSz + 4.2f, segY + (segH - lblSize) * 0.5f, lblSize, textGrad, SatoshiWeight.SEMIBOLD);
                }
            }

            if (anyChoiceDesc) {
                int explainedIdx = hoveredChoiceIdx >= 0 ? hoveredChoiceIdx : Math.clamp(card.selectedChoice(), 0, choices.size() - 1);
                NightChoice explained = choices.get(explainedIdx);
                if (!explained.description().isEmpty()) {
                    float exIconSz = explained.icon().isItemIcon() ? 9.2f : 7.4f;
                    int exIconCol = explained.icon().isItemIcon()
                        ? NightColor.argb(Math.round(255f * alpha), 255, 255, 255)
                        : NightColor.multiplyAlpha(accent, 0.88f * alpha);
                    NightRender.drawIcon(graphics, explained.icon(), areaX + 58.5f, contentStartY + (explained.icon().isItemIcon() ? 22.4f : 23.3f), exIconSz, exIconCol);
                    SatoshiFont.draw(
                        graphics,
                        SatoshiFont.ellipsize(explained.label() + ": " + explained.description(), segAreaW - 14f, 4.45f, SatoshiWeight.MEDIUM),
                        areaX + 70.0f, contentStartY + 24.4f, 4.45f,
                        TextGradient.mist(0.86f * alpha, theme), SatoshiWeight.MEDIUM
                    );
                }
            }
            contentStartY += modeBarH + 5.5f;
        }

        NightSection customSection = card.customSection();
        if (settings.isEmpty() && customSection == null) {
            state.detailScroller.updateBounds(0f, 100f, 100f);
            if (!hasBuiltInBindRow && choices.isEmpty()) {
                SatoshiFont.drawCentered(
                    graphics,
                    "No extra settings for " + card.title() + ".",
                    areaX + areaW * 0.5f, contentStartY + 48f, 5.6f,
                    TextGradient.mist(0.72f * alpha, theme), SatoshiWeight.MEDIUM
                );
            }
            return;
        }

        float gridBottom = panelH - 12.0f;
        float viewportH = Math.max(40.0f, gridBottom - contentStartY);
        float colGap = 8.0f;
        float halfW = (areaW - colGap) * 0.5f;
        float rowGap = 5.5f;

        List<PlacedControl> placed = new ArrayList<>(settings.size());
        float cursorY = 0.0f;
        int rowIndex = 0;
        int i = 0;
        while (i < settings.size()) {
            NightControl c0 = settings.get(i);
            if (c0.isFullWidth() || c0 instanceof NightControl.Separator) {
                float ch = NightControlsRenderer.measureCellHeight(c0);
                placed.add(new PlacedControl(c0, areaX, cursorY, areaW, ch, rowIndex));
                cursorY += ch + rowGap;
                rowIndex++;
                i++;
            } else if (i + 1 < settings.size() && !settings.get(i + 1).isFullWidth() && !(settings.get(i + 1) instanceof NightControl.Separator)) {
                NightControl c1 = settings.get(i + 1);
                float ch = Math.max(NightControlsRenderer.measureCellHeight(c0), NightControlsRenderer.measureCellHeight(c1));
                placed.add(new PlacedControl(c0, areaX, cursorY, halfW, ch, rowIndex));
                placed.add(new PlacedControl(c1, areaX + halfW + colGap, cursorY, halfW, ch, rowIndex));
                cursorY += ch + rowGap;
                rowIndex++;
                i += 2;
            } else {
                float ch = NightControlsRenderer.measureCellHeight(c0);
                placed.add(new PlacedControl(c0, areaX, cursorY, halfW, ch, rowIndex));
                cursorY += ch + rowGap;
                rowIndex++;
                i++;
            }
        }

        float settingsH = placed.isEmpty() ? 0.0f : Math.max(0.0f, cursorY - rowGap);
        float customExtraH = customSection != null ? (customSection.measureHeight(new NightSection.MeasureContext(areaW, theme)) + 10.0f) : 0.0f;
        float totalContentH = settingsH + customExtraH;
        state.detailScroller.updateBounds(Math.max(0.0f, totalContentH - viewportH), viewportH, totalContentH);

        if (state.pendingScrollToControlId != null) {
            String targetCtrlId = state.pendingScrollToControlId;
            state.pendingScrollToControlId = null;
            for (PlacedControl pc : placed) {
                if (pc.control.id().equals(targetCtrlId)) {
                    pc.control.animHighlight = 1.0f;
                    state.detailScroller.scrollTo(Math.max(0.0f, pc.relY - viewportH * 0.3f));
                    break;
                }
            }
        }

        float scrollOff = state.detailScroller.visualOffset();
        int totalRows = Math.max(1, rowIndex);

        NightRender.enableScissor(graphics, (int) areaX - 2, (int) contentStartY, (int) (areaX + areaW + 10f), (int) gridBottom);

        for (PlacedControl pc : placed) {
            float accordion = state.detailScroller.accordionShift(pc.rowIdx, totalRows);
            float lag = Math.clamp(-state.detailScroller.velocity() * 0.0036f * (pc.rowIdx + 1), -2.5f, 2.5f);
            float cy = contentStartY + pc.relY - scrollOff + accordion + lag;
            if (cy + pc.h >= contentStartY - 6f && cy <= gridBottom + 6f) {
                float edgeFade = state.detailScroller.edgeFadeAlpha(cy, pc.h, contentStartY, gridBottom);
                NightControlsRenderer.renderControlCell(
                    graphics, config, state, actions, pc.control,
                    pc.x, cy, pc.w, pc.h, (clientLayout ? 8.5f : 10.0f) * rScale,
                    lx, ly, animDt, dt, alpha * edgeFade, interactive
                );
            }
        }

        if (customSection != null) {
            float sectionStartY = contentStartY + settingsH + (!placed.isEmpty() ? 10.0f : 0.0f) - scrollOff;
            customSection.render(new NightSection.RenderContext(
                graphics, state.detailScroller, areaX, areaW, sectionStartY,
                contentStartY, gridBottom, lx, ly, animDt, alpha, interactive, actions
            ));
        }

        if (state.detailScroller.maxScroll() > 2.0f) {
            if (state.detailScroller.current() > 3.0f) {
                NightRender.drawRoundedGradient(
                    graphics, areaX + 10f, contentStartY, areaW - 20f, 2.5f, 1.25f,
                    NightColor.multiplyAlpha(accent, 0.35f * alpha), NightColor.argb(0, 255, 255, 255)
                );
            }
            if (state.detailScroller.maxScroll() - state.detailScroller.current() > 3.0f) {
                NightRender.drawRoundedGradient(
                    graphics, areaX + 10f, gridBottom - 2.5f, areaW - 20f, 2.5f, 1.25f,
                    NightColor.argb(0, 255, 255, 255), NightColor.multiplyAlpha(accent, 0.42f * alpha)
                );
            }
        }

        state.detailScroller.drawScrollbar(graphics, areaX + areaW + 3.8f, contentStartY, gridBottom, lx, ly, animDt, alpha, interactive, theme);
        NightRender.disableScissor(graphics);
    }
}
