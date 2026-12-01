// src/main/java/dev/nightlib/screen/NightCardsView.java
package dev.nightlib.screen;

import dev.nightlib.asset.LucideIcon;
import dev.nightlib.bind.BindMode;
import dev.nightlib.bind.NightInputBind;
import dev.nightlib.bind.NightKeybindProvider;
import dev.nightlib.model.NightCard;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightCategory;
import dev.nightlib.model.NightChoice;
import dev.nightlib.model.NightControl;
import dev.nightlib.model.NightHitRect;
import dev.nightlib.model.NightScreenActions;
import dev.nightlib.model.NightSection;
import dev.nightlib.model.NightTab;
import dev.nightlib.model.TabLayoutMode;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.BorderStyle;
import dev.nightlib.theme.NightCardStyle;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class NightCardsView {
    private NightCardsView() {
    }

    static void renderClientCategoryView(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        NightCategory category,
        int clientPill,
        float panelW,
        float panelH,
        float lx,
        float ly,
        float animDt,
        float dt,
        float panelAlpha,
        boolean interactive
    ) {
        if (category == null) {
            return;
        }
        List<NightTab> tabs = category.visibleTabs();
        if (clientPill >= 0 && clientPill < tabs.size()) {
            renderActiveTab(graphics, config, state, actions, tabs.get(clientPill), true, panelW, panelH, lx, ly, animDt, dt, panelAlpha, interactive);
            return;
        }
        if (clientPill == NightNavigationMemory.CLIENT_PILL_ALL && tabs.size() == 1) {
            renderActiveTab(graphics, config, state, actions, tabs.get(0), true, panelW, panelH, lx, ly, animDt, dt, panelAlpha, interactive);
            return;
        }

        List<NightCard> cards = new ArrayList<>();
        Set<String> seenIds = new LinkedHashSet<>();

        if (clientPill == NightNavigationMemory.CLIENT_PILL_PINNED) {
            for (NightTab tab : tabs) {
                for (NightCard card : tab.visibleCards()) {
                    if (card.isPinned() && seenIds.add(card.id())) {
                        cards.add(card);
                    }
                }
            }
            if (cards.isEmpty()) {
                for (NightCategory anyCat : config.catalog().visibleCategories()) {
                    for (NightTab tab : anyCat.visibleTabs()) {
                        for (NightCard card : tab.visibleCards()) {
                            if (card.isPinned() && seenIds.add(card.id())) {
                                cards.add(card);
                            }
                        }
                    }
                }
            }
            if (cards.isEmpty()) {
                NightTheme theme = config.theme();
                float areaX = NightChrome.contentLeftX(theme);
                float areaW = NightChrome.contentWidth(theme, panelW);
                state.subtabScroller.updateBounds(0f, 100f, 100f);
                SatoshiFont.drawCentered(
                    graphics,
                    "No pinned cards yet. Hover a card and click the pin icon to pin it.",
                    areaX + areaW * 0.5f, panelH * 0.5f + 4.0f, 5.8f,
                    TextGradient.mist(0.72f * panelAlpha, theme),
                    SatoshiWeight.MEDIUM
                );
                return;
            }
        } else {
            for (NightTab tab : tabs) {
                for (NightCard card : tab.visibleCards()) {
                    if (seenIds.add(card.id())) {
                        cards.add(card);
                    }
                }
            }
        }

        renderCardsLayout(
            graphics, config, state, actions,
            cards, TabLayoutMode.AUTO_GRID, null, null,
            config.theme().effectiveCardStyle() == NightCardStyle.CLIENT_TILE ? null : config.defaultFooterHint(),
            true, panelW, panelH, lx, ly, animDt, dt, panelAlpha, interactive
        );
    }

    static void renderActiveTab(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        NightTab tab,
        boolean pillBarVisible,
        float panelW,
        float panelH,
        float lx,
        float ly,
        float animDt,
        float dt,
        float panelAlpha,
        boolean interactive
    ) {
        if (tab == null) {
            return;
        }
        boolean clientTiles = tab.layoutMode() != TabLayoutMode.COMPACT_LIST
            && config.theme().effectiveCardStyle() == NightCardStyle.CLIENT_TILE;
        String footerText = tab.customSection() == null
            ? (tab.footerHint() != null ? tab.footerHint() : (clientTiles ? null : config.defaultFooterHint()))
            : null;
        renderCardsLayout(
            graphics, config, state, actions,
            tab.visibleCards(), tab.layoutMode(), tab.topSection(), tab.customSection(), footerText,
            pillBarVisible, panelW, panelH, lx, ly, animDt, dt, panelAlpha, interactive
        );
    }

    private static void renderCardsLayout(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        List<NightCard> cards,
        TabLayoutMode mode,
        NightSection topSec,
        NightSection botSec,
        String footerText,
        boolean pillBarVisible,
        float panelW,
        float panelH,
        float lx,
        float ly,
        float animDt,
        float dt,
        float panelAlpha,
        boolean interactive
    ) {
        NightTheme theme = config.theme();
        float rScale = theme.cornerRadiusScale();
        boolean compactRows = mode == TabLayoutMode.COMPACT_LIST;
        boolean useClientTiles = !compactRows && theme.effectiveCardStyle() == NightCardStyle.CLIENT_TILE;

        float areaX = NightChrome.contentLeftX(theme);
        float areaW = NightChrome.contentWidth(theme, panelW);
        float topY = NightChrome.cardsTopY(theme, pillBarVisible);
        float bottomY = panelH - 12.0f;
        float viewportH = Math.max(40.0f, bottomY - topY);

        int cols;
        if (useClientTiles) {
            cols = switch (mode) {
                case SINGLE_COLUMN, COMPACT_LIST -> 1;
                case TWO_COLUMN -> 2;
                case THREE_COLUMN -> 3;
                case AUTO_GRID -> areaW >= 510.0f ? 4 : (areaW >= 365.0f ? 3 : (areaW >= 220.0f ? 2 : 1));
            };
        } else {
            cols = switch (mode) {
                case SINGLE_COLUMN, COMPACT_LIST -> 1;
                case TWO_COLUMN -> 2;
                case THREE_COLUMN -> 3;
                case AUTO_GRID -> areaW >= 690.0f ? 3 : (areaW < 420.0f ? 1 : 2);
            };
        }

        float colGap = useClientTiles ? 8.5f : 10.0f;
        float cardW = cols == 1 ? areaW : (areaW - colGap * (cols - 1)) / (float) cols;
        float rowGap = compactRows ? 6.0f : (useClientTiles ? 8.5f : 9.0f);
        float cardR = (useClientTiles ? 7.2f : 12.5f) * rScale;

        float topExtra = topSec != null ? (topSec.measureHeight(new NightSection.MeasureContext(areaW, theme)) + 10.0f) : 0.0f;
        int totalRows = cards.isEmpty() ? 0 : (cards.size() + cols - 1) / cols;
        float[] rowHeights = new float[totalRows];
        float[] rowRelY = new float[totalRows];
        float cardsTotalH = 0.0f;
        for (int rIdx = 0; rIdx < totalRows; rIdx++) {
            float rh;
            if (compactRows) {
                rh = 43.0f;
            } else if (useClientTiles) {
                rh = 68.0f;
            } else {
                boolean hasBodyWidget = false;
                int startIdx = rIdx * cols;
                int endIdx = Math.min(cards.size(), startIdx + cols);
                for (int k = startIdx; k < endIdx; k++) {
                    NightCard c = cards.get(k);
                    if (!c.choices().isEmpty() || (c.quickControl() != null && c.quickControl().isVisible())) {
                        hasBodyWidget = true;
                        break;
                    }
                }
                rh = hasBodyWidget ? 96.0f : 72.0f;
            }
            rowHeights[rIdx] = rh;
            rowRelY[rIdx] = cardsTotalH;
            cardsTotalH += rh + (rIdx + 1 < totalRows ? rowGap : 0.0f);
        }
        float botExtra = botSec != null ? (botSec.measureHeight(new NightSection.MeasureContext(areaW, theme)) + 10.0f) : 0.0f;
        float hintFoot = botSec != null ? 14.0f : ((footerText != null && !footerText.isEmpty()) ? 18.0f : 6.0f);

        float totalContentH = topExtra + cardsTotalH + botExtra + hintFoot;
        state.subtabScroller.updateBounds(Math.max(0.0f, totalContentH - viewportH), viewportH, totalContentH);
        float scrollOff = state.subtabScroller.visualOffset();

        float curStartY = topY - scrollOff;

        if (topSec != null) {
            float cm = cascadeFactor(state.contentCascadeProgress, 0);
            topSec.render(new NightSection.RenderContext(
                graphics, state.subtabScroller, areaX, areaW, curStartY + (1.0f - cm) * 6.0f,
                topY, bottomY, lx, ly, animDt, panelAlpha * cm, interactive, actions
            ));
            curStartY += topExtra;
        }

        for (int idx = 0; idx < cards.size(); idx++) {
            NightCard card = cards.get(idx);
            int col = idx % cols;
            int row = idx / cols;
            float cardH = rowHeights[row];
            float cm = cascadeFactor(state.contentCascadeProgress, idx);
            float accordion = state.subtabScroller.accordionShift(row, totalRows);
            float lag = Math.clamp(-state.subtabScroller.velocity() * 0.0038f * (row + 1), -3.0f, 3.0f);
            float mx = areaX + col * (cardW + colGap);
            float my = curStartY + rowRelY[row] + accordion + lag + (1.0f - cm) * 6.0f;
            float edgeFade = state.subtabScroller.edgeFadeAlpha(my, cardH, topY, bottomY);
            float mAlpha = panelAlpha * cm * edgeFade;
            if (my + cardH >= topY - 6.0f && my <= bottomY + 6.0f) {
                if (useClientTiles) {
                    renderClientTile(graphics, config, state, actions, card, mx, my, cardW, cardH, cardR, lx, ly, animDt, mAlpha, interactive);
                } else {
                    renderCard(graphics, config, state, actions, card, mx, my, cardW, cardH, cardR, lx, ly, animDt, dt, mAlpha, interactive, compactRows);
                }
            }
        }

        float afterCardsY = curStartY + cardsTotalH + (cards.isEmpty() ? 0.0f : 10.0f);
        if (botSec != null) {
            float cm = cascadeFactor(state.contentCascadeProgress, cards.size());
            botSec.render(new NightSection.RenderContext(
                graphics, state.subtabScroller, areaX, areaW, afterCardsY + (1.0f - cm) * 6.0f,
                topY, bottomY, lx, ly, animDt, panelAlpha * cm, interactive, actions
            ));
        } else if (footerText != null && !footerText.isEmpty()) {
            float hintY = afterCardsY + state.subtabScroller.accordionShift(totalRows, totalRows + 1);
            if (hintY >= topY && hintY <= bottomY - 6.0f) {
                float cHint = cascadeFactor(state.contentCascadeProgress, cards.size());
                SatoshiFont.draw(
                    graphics,
                    SatoshiFont.ellipsize(footerText, areaW - 8f, 4.8f, SatoshiWeight.MEDIUM),
                    areaX + 4.0f, hintY, 4.8f,
                    TextGradient.mist(0.54f * panelAlpha * cHint, theme),
                    SatoshiWeight.MEDIUM
                );
            }
        }

        state.subtabScroller.drawScrollbar(graphics, areaX + areaW + 3.8f, topY, bottomY, lx, ly, animDt, panelAlpha, interactive, theme);
    }

    private static void renderClientTile(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        NightCard card,
        float x,
        float y,
        float w,
        float h,
        float radius,
        float lx,
        float ly,
        float animDt,
        float alpha,
        boolean interactive
    ) {
        NightTheme theme = config.theme();
        float tileR = Math.min(9.0f, Math.max(3.5f, radius));
        float stripH = 17.5f;
        float upperH = h - stripH;
        float stripY = y + upperH;

        NightHitRect fullHit = new NightHitRect(x, y, w, h);
        NightHitRect upperHit = new NightHitRect(x, y, w, upperH);
        NightHitRect stripHit = new NightHitRect(x, stripY, w, stripH);

        if (interactive) {
            state.detailOpenHitboxes.add(new NightScreenState.IdRect(card.id(), fullHit));
            state.clientTileUpperHitboxes.add(new NightScreenState.CardRect(card, upperHit));
            if (card.isToggleable()) {
                state.cardToggleHitboxes.add(new NightScreenState.CardRect(card, stripHit));
            } else if (card.onAction() != null && card.visibleControls().isEmpty() && card.choices().isEmpty() && card.customSection() == null) {
                state.instantActionHitboxes.add(new NightScreenState.CardRect(card, stripHit));
            } else {
                state.openOptionsBtnHitboxes.add(new NightScreenState.IdRect(card.id(), stripHit));
            }
        }

        boolean cardHovered = interactive && fullHit.contains(lx, ly);
        boolean stripHovered = interactive && stripHit.contains(lx, ly);
        card.updateHoverState(cardHovered, (lx - x) / Math.max(1.0f, w), (ly - y) / Math.max(1.0f, h), animDt);
        card.animToggleHover = NightRender.approachExp(card.animToggleHover, stripHovered ? 1.0f : 0.0f, 16.0f, animDt);
        float targetToggle = (card.isToggleable() && card.isEnabled()) ? 1.0f : 0.0f;
        card.animToggle = NightRender.approachExp(card.animToggle, targetToggle, 16.0f, animDt);

        if (cardHovered && actions != null) {
            String desc = !card.subtitle().isEmpty() ? card.subtitle() : card.summary();
            if (!desc.isEmpty()) {
                actions.pushTooltip(card.title(), desc, lx, ly);
            }
        }

        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();
        float frost = theme.cardFrostScale();
        float hoverPhase = state.elapsedSeconds * theme.animationSpeedScale() + card.hoverPhaseOffset();

        int upperTop = NightColor.argb(Math.clamp(Math.round((152f + 16f * card.animHover) * frost * alpha), 0, 246), 24, 28, 39);
        int upperBot = NightColor.argb(Math.clamp(Math.round((168f + 14f * card.animHover) * frost * alpha), 0, 248), 20, 24, 34);
        NightRender.drawTopBottomRoundedGradient(graphics, x, y, w, upperH, tileR, 0.0f, upperTop, upperTop, upperBot, upperBot);
        if (card.animHover > 0.008f) {
            float upperFocusY = Math.clamp((card.animFocusY * h) / Math.max(1.0f, upperH), 0.0f, 1.0f);
            NightRender.drawDynamicHoverFill(
                graphics, x, y, w, upperH, tileR, 0.0f,
                card.animFocusX, upperFocusY, hoverPhase,
                card.animHover, 0.28f, alpha, theme
            );
        }

        int offStripLeft = NightColor.argb(Math.clamp(Math.round((186f + 18f * card.animHover) * frost * alpha), 0, 250), 30, 35, 48);
        int offStripRight = NightColor.argb(Math.clamp(Math.round((186f + 18f * card.animHover) * frost * alpha), 0, 250), 28, 33, 46);
        int onStripLeft = NightColor.multiplyAlpha(accent, Math.clamp((0.92f + 0.06f * card.animToggleHover) * alpha, 0.0f, 1.0f));
        int onStripRight = NightColor.multiplyAlpha(
            NightColor.lerp(accent, secondary, Math.clamp(theme.gradientStrength() * 0.24f, 0.0f, 0.35f)),
            Math.clamp((0.92f + 0.06f * card.animToggleHover) * alpha, 0.0f, 1.0f)
        );

        float stripActiveBlend = card.isToggleable() ? card.animToggle : 0.0f;
        if (stripActiveBlend < 0.995f) {
            NightRender.drawTopBottomRoundedGradient(graphics, x, stripY, w, stripH, 0.0f, tileR, offStripLeft, offStripRight, offStripLeft, offStripRight);
            if (card.animHover > 0.008f) {
                float stripFocusY = Math.clamp((card.animFocusY * h - upperH) / Math.max(1.0f, stripH), 0.0f, 1.0f);
                float stripHoverPeak = 0.24f + 0.16f * card.animToggleHover;
                NightRender.drawDynamicHoverFill(
                    graphics, x, stripY, w, stripH, 0.0f, tileR,
                    card.animFocusX, stripFocusY, hoverPhase + 0.85f,
                    card.animHover, stripHoverPeak, alpha * (1.0f - stripActiveBlend), theme
                );
            }
        }
        if (stripActiveBlend > 0.005f) {
            NightRender.drawDynamicActiveStrip(
                graphics, x, stripY, w, stripH, 0.0f, tileR,
                NightColor.multiplyAlpha(onStripLeft, stripActiveBlend),
                NightColor.multiplyAlpha(onStripRight, stripActiveBlend),
                card.animFocusX, hoverPhase,
                card.animHover, alpha * stripActiveBlend, theme
            );
        }

        if (stripActiveBlend < 0.92f) {
            int sepCol = NightColor.lerp(
                NightColor.argb(Math.round(22f * (1.0f - stripActiveBlend) * alpha), 220, 230, 248),
                NightColor.multiplyAlpha(accent, 0.42f * (1.0f - stripActiveBlend) * alpha),
                card.animHover
            );
            NightRender.drawRoundedRect(graphics, x + 0.5f, stripY, w - 1.0f, 0.7f, 0.0f, sepCol);
        }

        BorderStyle borderStyle = theme.borderStyle();
        float rimMult = switch (borderStyle) {
            case CRISP -> 1.35f;
            case MINIMAL -> 0.50f;
            case GLOW -> 1.25f;
            default -> 0.90f;
        };
        int baseRim = NightColor.argb(Math.clamp(Math.round(34f * rimMult * alpha), 0, 255), 220, 230, 248);
        float rimAccent = switch (borderStyle) {
            case ACCENT, GLOW -> card.animToggle * 0.75f;
            default -> card.animToggle * theme.activeGlowScale() * 0.38f;
        };
        int topRim = NightColor.lerp(baseRim, NightColor.multiplyAlpha(accent, 0.80f * alpha), Math.clamp(rimAccent, 0.0f, 0.90f));
        int botRim = NightColor.lerp(baseRim, NightColor.multiplyAlpha(accent, 0.92f * alpha), Math.clamp(Math.max(rimAccent, card.animToggle * 0.85f), 0.0f, 0.96f));

        if (card.animHover > 0.08f || (borderStyle == BorderStyle.GLOW && card.animToggle > 0.08f)) {
            NightRender.HoverPalette pal = NightRender.resolveHoverPalette(theme);
            int glowCol = NightColor.lerp(pal.primary(), pal.secondary(), 0.5f + 0.5f * (float) Math.sin(hoverPhase * 1.7f));
            float glowStrength = borderStyle == BorderStyle.GLOW
                ? Math.max(card.animToggle * 0.26f, card.animHover * 0.22f)
                : (card.animHover * 0.13f);
            NightRender.drawRoundedShadow(
                graphics, x, y, w, h, tileR, 4.8f,
                NightColor.multiplyAlpha(glowCol, glowStrength * alpha)
            );
        }
        NightRender.drawDynamicHoverBorder(
            graphics, x, y, w, h, tileR, 0.90f,
            topRim, botRim,
            card.animFocusX, card.animFocusY, hoverPhase,
            card.animHover, alpha, theme
        );

        float stageCx = x + w * 0.5f;
        float stageCy = y + upperH * 0.5f;
        if (card.icon().isItemIcon()) {
            float icSz = 26.5f + 1.2f * card.animHover;
            NightRender.drawIcon(
                graphics, card.icon(),
                stageCx - icSz * 0.5f, stageCy - icSz * 0.5f, icSz,
                NightColor.argb(Math.round(255f * alpha), 255, 255, 255)
            );
        } else {
            float icSz = 22.0f + 1.0f * card.animHover;
            int icCol = NightColor.argb(
                Math.round((216f + 39f * Math.max(card.animToggle, card.animHover)) * alpha),
                242, 246, 255
            );
            NightRender.drawIcon(graphics, card.icon(), stageCx - icSz * 0.5f, stageCy - icSz * 0.5f, icSz, icCol);
        }

        float pinVis = card.isPinned() ? 1.0f : card.animHover;
        if (pinVis > 0.04f) {
            float pinSz = 9.0f + 0.5f * card.animPinHover;
            float px = x + 6.2f;
            float py = y + 5.8f;
            NightHitRect pinHit = new NightHitRect(px - 2.5f, py - 2.5f, pinSz + 5f, pinSz + 5f);
            if (interactive) {
                state.cardPinHitboxes.add(new NightScreenState.CardRect(card, pinHit));
            }
            boolean pinHov = interactive && pinHit.contains(lx, ly);
            card.animPinHover = NightRender.approachExp(card.animPinHover, pinHov ? 1.0f : 0.0f, 16f, animDt);
            int pinnedTint = NightColor.lerp(accent | 0xFF000000, 0xFFFFFFFF, 0.22f + 0.18f * card.animPinHover);
            int pinCol = card.isPinned()
                ? NightColor.multiplyAlpha(pinnedTint, alpha)
                : NightColor.argb(Math.round((135f + 110f * card.animPinHover) * pinVis * alpha), 235, 242, 255);
            LucideIcon pinIcon = card.isPinned() ? LucideIcon.PIN_FILLED : LucideIcon.PIN;
            NightRender.drawIcon(graphics, pinIcon, px, py, pinSz, pinCol);
        }

        float rightTopEdge = x + w - 6.0f;
        boolean hasSettings = !card.visibleControls().isEmpty() || !card.choices().isEmpty() || card.customSection() != null;
        if (hasSettings && card.animHover > 0.05f) {
            float gearSz = 8.0f;
            float gx = rightTopEdge - gearSz;
            float gy = y + 6.4f;
            NightRender.drawIcon(
                graphics, LucideIcon.SLIDERS_HORIZONTAL, gx, gy, gearSz,
                NightColor.argb(Math.round(165f * card.animHover * alpha), 225, 234, 250)
            );
            rightTopEdge = gx - 4.0f;
        }
        if (card.isBindable() && config.keybinds() != null) {
            renderKeybindPill(graphics, config, state, actions, card.id(), rightTopEdge, y + 5.0f, lx, ly, card.animHover, alpha, false, interactive);
        }

        TextGradient stripTextGrad = card.animToggle > 0.45f
            ? TextGradient.solid(NightColor.argb(Math.round(255f * alpha), 255, 255, 255))
            : TextGradient.lerp(
                TextGradient.silver(0.88f * alpha, theme),
                TextGradient.solid(NightColor.argb(Math.round(255f * alpha), 255, 255, 255)),
                card.animHover * 0.7f
            );
        String titleTxt = SatoshiFont.ellipsize(card.title(), w - 10.0f, 5.45f, SatoshiWeight.SEMIBOLD);
        SatoshiFont.drawCentered(
            graphics, titleTxt,
            x + w * 0.5f, stripY + (stripH - 5.45f) * 0.5f, 5.45f,
            stripTextGrad,
            SatoshiWeight.SEMIBOLD
        );
    }

    static void renderCard(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        NightCard card,
        float x, float y, float w, float h, float radius,
        float lx, float ly, float animDt, float dt, float alpha,
        boolean interactive, boolean compactRow
    ) {
        NightTheme theme = config.theme();
        NightHitRect cardHit = new NightHitRect(x, y, w, h);
        if (interactive) {
            state.detailOpenHitboxes.add(new NightScreenState.IdRect(card.id(), cardHit));
            state.cardBodyHitboxes.add(new NightScreenState.CardRect(card, cardHit));
        }
        boolean cardHovered = interactive && cardHit.contains(lx, ly);
        card.updateHoverState(cardHovered, (lx - x) / Math.max(1.0f, w), (ly - y) / Math.max(1.0f, h), animDt);
        float targetToggle = (card.isToggleable() && card.isEnabled()) ? 1.0f : 0.0f;
        card.animToggle = NightRender.approachExp(card.animToggle, targetToggle, 16.0f, animDt);

        int accent = theme.accentColor();
        float rScale = theme.cornerRadiusScale();
        float activeLift = card.animToggle * 7.0f;
        float hoverPhase = state.elapsedSeconds * theme.animationSpeedScale() + card.hoverPhaseOffset();

        NightRender.drawDynamicThemedGlassCard(
            graphics, x, y, w, h, radius,
            34f + 6f * card.animHover + activeLift,
            20f + 4f * card.animHover + activeLift * 0.4f,
            52f + activeLift * 1.4f,
            22f,
            alpha, card.animToggle, card.animHover,
            card.animFocusX, card.animFocusY, hoverPhase,
            theme
        );

        boolean headerItemIcon = card.icon().isItemIcon();
        if (headerItemIcon) {
            NightRender.drawIcon(graphics, card.icon(), x + 10.6f, y + 9.0f, 15.2f, NightColor.argb(Math.round(255f * alpha), 255, 255, 255));
        } else {
            int iconColor = NightColor.lerp(
                NightColor.argb(Math.round(215f * alpha), 240, 245, 255),
                NightColor.multiplyAlpha(accent, alpha),
                Math.max(card.animToggle * 0.85f, !card.isToggleable() ? 0.55f : 0.0f)
            );
            NightRender.drawIcon(graphics, card.icon(), x + 12f, y + 10.4f, 12.5f, iconColor);
        }

        TextGradient titleGrad = TextGradient.pearl(0.98f * alpha, accent, 0.16f + 0.22f * card.animToggle, theme);
        SatoshiFont.draw(graphics, card.title(), x + 29f, y + 10.8f, 7.0f, titleGrad, SatoshiWeight.SEMIBOLD);

        float rightHeaderEdge;
        if (card.isToggleable()) {
            float swX = x + w - 35.0f;
            float swY = y + 10.6f;
            NightHitRect swHit = new NightHitRect(swX - 4f, swY - 4f, 31f, 20.5f);
            if (interactive) state.cardToggleHitboxes.add(new NightScreenState.CardRect(card, swHit));
            card.animToggleHover = NightRender.approachExp(card.animToggleHover, (interactive && swHit.contains(lx, ly)) ? 1.0f : 0.0f, 16.0f, animDt);
            NightRender.drawSwitch(graphics, swX, swY, 23f, 12.5f, card.animToggle, card.animToggleHover, alpha, theme);
            rightHeaderEdge = swX - 7.0f;
            if (card.isBindable() && config.keybinds() != null) {
                float consumed = renderKeybindPill(graphics, config, state, actions, card.id(), rightHeaderEdge, y + 11.0f, lx, ly, card.animHover, alpha, true, interactive);
                rightHeaderEdge -= consumed;
            }
        } else if (card.onAction() != null) {
            float castW = Math.max(25f, SatoshiFont.width(card.actionLabel(), 5.0f, SatoshiWeight.SEMIBOLD) + 11.5f);
            float castH = 14.0f;
            float castX = x + w - 12.0f - castW;
            float castY = y + 9.8f;
            NightHitRect cHit = new NightHitRect(castX, castY, castW, castH);
            if (interactive) state.instantActionHitboxes.add(new NightScreenState.CardRect(card, cHit));
            card.animToggleHover = NightRender.approachExp(card.animToggleHover, (interactive && cHit.contains(lx, ly)) ? 1.0f : 0.0f, 16.0f, animDt);
            float pillR = Math.min(7f, 7f * rScale);
            NightRender.drawGlassCard(
                graphics, castX, castY, castW, castH, pillR,
                NightColor.multiplyAlpha(accent, (0.32f + 0.24f * card.animToggleHover) * alpha),
                NightColor.multiplyAlpha(accent, (0.20f + 0.16f * card.animToggleHover) * alpha),
                NightColor.multiplyAlpha(accent, 0.85f * alpha),
                NightColor.multiplyAlpha(accent, 0.45f * alpha)
            );
            SatoshiFont.drawCentered(graphics, card.actionLabel(), castX + castW * 0.5f, castY + (castH - 5.0f) * 0.5f, 5.0f, TextGradient.pearl(alpha, accent, 0.22f, theme), SatoshiWeight.SEMIBOLD);
            rightHeaderEdge = castX - 6.0f;
            if (card.isBindable() && config.keybinds() != null) {
                float consumed = renderKeybindPill(graphics, config, state, actions, card.id(), rightHeaderEdge, y + 11.0f, lx, ly, card.animHover, alpha, true, interactive);
                rightHeaderEdge -= consumed;
            }
        } else {
            float optW = Math.max(25f, SatoshiFont.width(card.optionsLabel(), 4.9f, SatoshiWeight.SEMIBOLD) + 11.5f);
            float optH = 14.0f;
            float optX = x + w - 12.0f - optW;
            float optY = y + 9.8f;
            NightHitRect tHit = new NightHitRect(optX, optY, optW, optH);
            if (interactive) state.openOptionsBtnHitboxes.add(new NightScreenState.IdRect(card.id(), tHit));
            card.animToggleHover = NightRender.approachExp(card.animToggleHover, (interactive && tHit.contains(lx, ly)) ? 1.0f : 0.0f, 16.0f, animDt);
            float pillR = Math.min(7f, 7f * rScale);
            NightRender.drawThemedGlassCard(
                graphics, optX, optY, optW, optH, pillR,
                34f + 26f * card.animToggleHover, 20f + 16f * card.animToggleHover,
                56f + 34f * card.animToggleHover, 26f + 18f * card.animToggleHover,
                alpha, card.animToggleHover * 0.5f, card.animToggleHover, theme
            );
            SatoshiFont.drawCentered(graphics, card.optionsLabel(), optX + optW * 0.5f, optY + (optH - 4.9f) * 0.5f, 4.9f, TextGradient.pearl(alpha, accent, 0.24f, theme), SatoshiWeight.SEMIBOLD);
            rightHeaderEdge = optX - 6.0f;
        }

        float pinVis = card.isPinned() ? 1.0f : card.animHover;
        if (pinVis > 0.04f) {
            float pinSz = 9.2f + 0.5f * card.animPinHover;
            float px = rightHeaderEdge - pinSz - 2.0f;
            float py = y + 11.8f;
            NightHitRect pinHit = new NightHitRect(px - 2.5f, py - 2.5f, pinSz + 5f, pinSz + 5f);
            if (interactive) {
                state.cardPinHitboxes.add(new NightScreenState.CardRect(card, pinHit));
            }
            boolean pinHov = interactive && pinHit.contains(lx, ly);
            card.animPinHover = NightRender.approachExp(card.animPinHover, pinHov ? 1.0f : 0.0f, 16f, animDt);
            int pinnedTint = NightColor.lerp(accent | 0xFF000000, 0xFFFFFFFF, 0.22f + 0.18f * card.animPinHover);
            int pinCol = card.isPinned()
                ? NightColor.multiplyAlpha(pinnedTint, alpha)
                : NightColor.argb(Math.round((130f + 110f * card.animPinHover) * pinVis * alpha), 235, 242, 255);
            LucideIcon pinIcon = card.isPinned() ? LucideIcon.PIN_FILLED : LucideIcon.PIN;
            NightRender.drawIcon(graphics, pinIcon, px, py, pinSz, pinCol);
        }

        if (compactRow) {
            SatoshiFont.draw(
                graphics,
                SatoshiFont.ellipsize(card.subtitle().isEmpty() ? card.summary() : card.subtitle(), w - 52f, 4.8f, SatoshiWeight.MEDIUM),
                x + 29f, y + 26.5f, 4.8f,
                TextGradient.mist(0.76f * alpha, theme), SatoshiWeight.MEDIUM
            );
            return;
        }

        NightRender.drawRoundedRect(graphics, x + 12f, y + 38.5f, w - 24f, 0.7f, 0.35f, NightColor.argb(Math.round(20f * alpha), 220, 230, 248));

        NightChoice hoveredChoice = null;

        List<NightChoice> choices = card.choices();
        if (!choices.isEmpty()) {
            int count = choices.size();
            float startCx = x + 36.0f;
            float stepX = count > 1 ? (w - 72.0f) / (float) (count - 1) : 0.0f;
            float circleCy = y + 60.0f;

            for (int idx = 0; idx < count; idx++) {
                NightChoice choice = choices.get(idx);
                float cx = count == 1 ? x + w * 0.5f : startCx + idx * stepX;
                NightHitRect cHit = new NightHitRect(cx - 18f, circleCy - 14f, 36f, 36f);
                if (interactive) state.cardChoiceHitboxes.add(new NightScreenState.CardChoiceRect(card, idx, cHit));

                boolean isSelected = idx == card.selectedChoice();
                boolean cHovered = interactive && cHit.contains(lx, ly);
                if (cHovered) {
                    hoveredChoice = choice;
                }
                choice.animSelected = NightRender.approachExp(choice.animSelected, isSelected ? 1.0f : 0.0f, 18.0f, animDt);
                choice.animHover = NightRender.approachExp(choice.animHover, cHovered ? 1.0f : 0.0f, 18.0f, animDt);
                choice.animPress = NightRender.approachExp(choice.animPress, 0.0f, 20.0f, animDt);

                boolean isItem = choice.icon().isItemIcon();
                float r = (isItem ? 12.2f : 11.2f) + 0.7f * choice.animHover - 1.0f * choice.animPress;

                if (isItem) {
                    int circleFill = NightColor.lerp(
                        NightColor.argb(Math.round((22f + 18f * choice.animHover) * alpha), 215, 226, 248),
                        NightColor.multiplyAlpha(accent, 0.24f * alpha),
                        choice.animSelected
                    );
                    int circleBorder = NightColor.lerp(
                        NightColor.argb(Math.round((64f + 42f * choice.animHover) * alpha), 220, 230, 248),
                        NightColor.multiplyAlpha(accent, 0.96f * alpha),
                        choice.animSelected
                    );
                    if (choice.animSelected > 0.05f) {
                        NightRender.drawRoundedShadow(graphics, cx - r, circleCy - r + 0.5f, r * 2f, r * 2f, r, 4.5f, NightColor.multiplyAlpha(accent, 0.26f * choice.animSelected * alpha));
                    }
                    NightRender.drawRoundedRect(graphics, cx - r, circleCy - r, r * 2f, r * 2f, r, circleFill);
                    NightRender.drawRoundedBorder(graphics, cx - r, circleCy - r, r * 2f, r * 2f, r, 0.95f + 0.35f * choice.animSelected, circleBorder);

                    float iconSize = 15.2f;
                    NightRender.drawIcon(graphics, choice.icon(), cx - iconSize * 0.5f, circleCy - iconSize * 0.5f, iconSize, NightColor.argb(Math.round(255f * alpha), 255, 255, 255));
                } else {
                    int circleFill = NightColor.lerp(
                        NightColor.argb(Math.round((20f + 20f * choice.animHover) * alpha), 215, 226, 248),
                        NightColor.argb(Math.round(250f * alpha), 248, 250, 255),
                        choice.animSelected
                    );
                    int circleBorder = NightColor.lerp(
                        NightColor.argb(Math.round((68f + 42f * choice.animHover) * alpha), 220, 230, 248),
                        NightColor.argb(Math.round(255f * alpha), 255, 255, 255),
                        choice.animSelected
                    );
                    if (choice.animSelected > 0.05f) {
                        NightRender.drawRoundedShadow(graphics, cx - r, circleCy - r + 1f, r * 2f, r * 2f, r, 4.5f, NightColor.argb(Math.round(70f * choice.animSelected * alpha), 0, 0, 0));
                    }
                    NightRender.drawRoundedRect(graphics, cx - r, circleCy - r, r * 2f, r * 2f, r, circleFill);
                    NightRender.drawRoundedBorder(graphics, cx - r, circleCy - r, r * 2f, r * 2f, r, 0.95f, circleBorder);

                    float iconSize = 10.2f;
                    int chIconColor = NightColor.lerp(
                        NightColor.argb(Math.round(225f * alpha), 240, 245, 255),
                        NightColor.argb(Math.round(255f * alpha), 17, 20, 28),
                        choice.animSelected
                    );
                    NightRender.drawIcon(graphics, choice.icon(), cx - iconSize * 0.5f, circleCy - iconSize * 0.5f, iconSize, chIconColor);
                }

                SatoshiWeight captionWeight = choice.animSelected > 0.5f ? SatoshiWeight.SEMIBOLD : SatoshiWeight.MEDIUM;
                TextGradient captionGrad = TextGradient.lerp(
                    TextGradient.mist((0.68f + 0.20f * choice.animHover) * alpha, theme),
                    TextGradient.pearl(alpha, accent, 0.34f, theme),
                    choice.animSelected
                );
                SatoshiFont.drawCentered(graphics, choice.label(), cx, circleCy + 15.2f, 5.0f, captionGrad, captionWeight);
            }
        } else if (card.quickControl() != null && card.quickControl().isVisible()) {
            NightControl qRow = card.quickControl();
            NightHitRect qRect = new NightHitRect(x, y + 43f, w, 32f);
            boolean qHov = interactive && qRect.contains(lx, ly);
            NightControlsRenderer.renderInlineControlRow(graphics, config, state, actions, qRow, x, y + 43f, w, 32f, lx, ly, animDt, dt, alpha, interactive, true);

            int visibleCtrlCount = card.visibleControls().size();
            String footerText;
            if (qHov && !qRow.description().isEmpty()) {
                footerText = qRow.description();
            } else if (visibleCtrlCount == 1 && !qRow.description().isEmpty()) {
                footerText = qRow.description();
            } else if (visibleCtrlCount > 1) {
                footerText = "Right click card for all " + visibleCtrlCount + " settings";
            } else {
                footerText = "Right click card for more options";
            }
            SatoshiFont.draw(
                graphics,
                SatoshiFont.ellipsize(footerText, w - 24f, 4.55f, SatoshiWeight.MEDIUM),
                x + 12f, y + h - 14.5f, 4.55f,
                qHov ? TextGradient.silver(0.82f * alpha, theme) : TextGradient.mist(0.60f * alpha, theme),
                SatoshiWeight.MEDIUM
            );
        } else {
            List<String> lines = SatoshiFont.wrapLines(card.summary(), w - 24f, 4.9f, SatoshiWeight.MEDIUM);
            float lyText = y + 46.5f;
            for (int i = 0, lim = Math.min(2, lines.size()); i < lim; i++) {
                SatoshiFont.draw(graphics, lines.get(i), x + 12f, lyText, 4.9f, TextGradient.mist(0.74f * alpha, theme), SatoshiWeight.MEDIUM);
                lyText += 7.8f;
            }
        }

        if (hoveredChoice != null && !hoveredChoice.description().isEmpty()) {
            SatoshiFont.draw(
                graphics,
                SatoshiFont.ellipsize(hoveredChoice.label() + ": " + hoveredChoice.description(), w - 24f, 4.85f, SatoshiWeight.MEDIUM),
                x + 12f, y + 26.2f, 4.85f,
                TextGradient.silver(0.90f * alpha, theme), SatoshiWeight.MEDIUM
            );
        } else {
            SatoshiFont.draw(
                graphics,
                SatoshiFont.ellipsize(card.subtitle(), w - 24f, 4.85f, SatoshiWeight.MEDIUM),
                x + 12f, y + 26.2f, 4.85f,
                TextGradient.mist(0.74f * alpha, theme), SatoshiWeight.MEDIUM
            );
        }
    }

    static float renderKeybindPill(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        String itemId,
        float rightEdgeX,
        float topY,
        float lx,
        float ly,
        float parentHover,
        float alpha,
        boolean alwaysVisible,
        boolean registerHitbox
    ) {
        NightKeybindProvider provider = config.keybinds();
        if (provider == null) {
            return 0.0f;
        }
        NightTheme theme = config.theme();
        NightInputBind bind = provider.getBind(itemId);
        BindMode mode = provider.getBindMode(itemId);
        NightCard card = config.catalog().findCard(itemId);
        boolean canMode = card == null || card.isToggleable();
        boolean listening = itemId.equals(state.listeningBindId);
        float showAmount = (listening || bind.isBound() || (canMode && mode != BindMode.TOGGLE) || alwaysVisible) ? 1.0f : parentHover;
        if (showAmount <= 0.03f) {
            return 0.0f;
        }

        String modeSuffix = (canMode && mode != BindMode.TOGGLE) ? (" • " + mode.shortTag()) : "";
        String label;
        if (listening) {
            label = "Press...";
        } else if (bind.isBound()) {
            label = bind.formatLabel() + modeSuffix;
        } else {
            label = "Bind" + modeSuffix;
        }

        float fontSize = 4.65f;
        float pillH = 11.5f;
        float pillW = Math.max(17.5f, SatoshiFont.width(label, fontSize, SatoshiWeight.SEMIBOLD) + 7.8f);
        float px = rightEdgeX - pillW;
        NightHitRect hit = new NightHitRect(px - 2f, topY - 2f, pillW + 4f, pillH + 4f);
        if (registerHitbox) {
            state.bindBadgeHitboxes.add(new NightScreenState.IdRect(itemId, hit));
        }

        boolean hovered = registerHitbox && hit.contains(lx, ly);
        if (hovered && actions != null) {
            String keyDesc = bind.isBound() ? bind.formatLabel() : "Unbound";
            String ttTitle = canMode ? ("Keybind: " + keyDesc + " (" + mode.label() + ")") : ("Keybind: " + keyDesc);
            String ttBody = canMode
                ? "Left click to bind. Right click to choose Toggle, Hold, or Auto."
                : "Left click to bind. Right click for keybind options.";
            actions.pushTooltip(ttTitle, ttBody, lx, ly);
        }
        float visAlpha = alpha * showAmount;
        int accent = theme.accentColor();
        float pulse = listening ? ((float) Math.sin(state.elapsedSeconds * 7.5f) * 0.5f + 0.5f) : 0.0f;
        boolean keycapStyle = theme.effectiveCardStyle() == NightCardStyle.CLIENT_TILE;
        float badgeR = keycapStyle ? Math.min(3.8f, 3.8f * theme.cornerRadiusScale()) : (pillH * 0.5f);

        int bg;
        if (listening) {
            bg = NightColor.multiplyAlpha(accent, (0.36f + 0.18f * pulse) * visAlpha);
        } else if (keycapStyle) {
            bg = NightColor.argb(Math.round((hovered ? 215f : 185f) * visAlpha), 14, 17, 25);
        } else if (hovered) {
            bg = NightColor.argb(Math.round(54f * visAlpha), 220, 230, 248);
        } else if (bind.isBound()) {
            bg = NightColor.argb(Math.round(36f * visAlpha), 215, 226, 248);
        } else {
            bg = NightColor.argb(Math.round(20f * visAlpha), 215, 226, 248);
        }

        int border;
        if (listening) {
            border = NightColor.multiplyAlpha(accent, 0.96f * visAlpha);
        } else if (bind.isBound()) {
            border = NightColor.multiplyAlpha(accent, (0.58f + 0.25f * (hovered ? 1f : 0f)) * visAlpha);
        } else {
            border = NightColor.argb(Math.round((44f + 36f * (hovered ? 1f : 0f)) * visAlpha), 220, 230, 248);
        }

        NightRender.drawRoundedRect(graphics, px, topY, pillW, pillH, badgeR, bg);
        NightRender.drawRoundedBorder(graphics, px, topY, pillW, pillH, badgeR, 0.8f, border);

        TextGradient textGrad;
        if (listening) {
            textGrad = TextGradient.pearl(visAlpha, accent, 0.25f, theme);
        } else if (bind.isBound()) {
            textGrad = TextGradient.accent(0.98f * visAlpha, accent, theme);
        } else if (hovered) {
            textGrad = TextGradient.pearl(0.94f * visAlpha, accent, 0.20f, theme);
        } else {
            textGrad = TextGradient.mist(0.80f * visAlpha, theme);
        }

        SatoshiFont.drawCentered(graphics, label, px + pillW * 0.5f, topY + (pillH - fontSize) * 0.5f, fontSize, textGrad, SatoshiWeight.SEMIBOLD);
        return pillW + 5.0f;
    }

    static void renderSearchResults(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        float panelW,
        float panelH,
        float lx,
        float ly,
        float animDt,
        float panelAlpha,
        boolean interactive
    ) {
        NightTheme theme = config.theme();
        float startX = NightChrome.contentLeftX(theme);
        float areaW = NightChrome.contentWidth(theme, panelW);
        NightCatalog.SearchFilter filter = config.navigationMemory().searchFilter();
        List<NightCatalog.SearchHit> matched = config.catalog().search(state.searchQuery, filter, config.keybinds());

        if (matched.isEmpty()) {
            state.searchScroller.updateBounds(0f, 100f, 100f);
            String emptyMsg = state.searchQuery.isBlank()
                ? "No cards match \"" + filter.label() + "\""
                : "Nothing matched \"" + state.searchQuery + "\"";
            SatoshiFont.drawCentered(
                graphics, emptyMsg,
                startX + areaW * 0.5f, panelH * 0.5f - 6.0f, 7.2f,
                TextGradient.mist(0.75f * panelAlpha, theme), SatoshiWeight.MEDIUM
            );
            return;
        }

        float rScale = theme.cornerRadiusScale();
        float cardR = 11.5f * rScale;
        int accent = theme.accentColor();
        float startY = 48.0f;
        float bottomY = panelH - 12.0f;
        float viewportH = bottomY - startY;
        int cols = areaW >= 690.0f ? 3 : 2;
        float gap = 9.0f;
        float cardW = (areaW - gap * (cols - 1)) / (float) cols;
        float cardH = 56.0f;
        int totalRows = (matched.size() + cols - 1) / cols;
        float totalH = totalRows * cardH + Math.max(0, totalRows - 1) * gap;
        state.searchScroller.updateBounds(Math.max(0f, totalH - viewportH), viewportH, totalH);
        float scrollOff = state.searchScroller.visualOffset();

        for (int idx = 0; idx < matched.size(); idx++) {
            NightCatalog.SearchHit hitEntry = matched.get(idx);
            NightCard card = hitEntry.card();
            int col = idx % cols;
            int row = idx / cols;
            float accordion = state.searchScroller.accordionShift(row, totalRows);
            float lag = Math.clamp(-state.searchScroller.velocity() * 0.0036f * (row + 1), -2.5f, 2.5f);
            float cx = startX + col * (cardW + gap);
            float cy = startY + row * (cardH + gap) - scrollOff + accordion + lag;
            if (cy + cardH < startY - 6f || cy > bottomY + 6f) continue;

            float edgeFade = state.searchScroller.edgeFadeAlpha(cy, cardH, startY, bottomY);
            float cardAlpha = panelAlpha * edgeFade;

            NightHitRect hit = new NightHitRect(cx, cy, cardW, cardH);
            if (interactive) {
                state.searchResultActions.add(new NightScreenState.SearchHitRect(hitEntry, hit));
                state.detailOpenHitboxes.add(new NightScreenState.IdRect(card.id(), hit));
            }
            boolean hov = interactive && hit.contains(lx, ly);
            card.updateHoverState(hov, (lx - cx) / Math.max(1.0f, cardW), (ly - cy) / Math.max(1.0f, cardH), animDt);
            boolean enabled = card.isToggleable() && card.isEnabled();
            float hovBoost = card.animHover * 8.0f;
            float onBoost = enabled ? 9.0f : 0.0f;
            float hoverPhase = state.elapsedSeconds * theme.animationSpeedScale() + card.hoverPhaseOffset();

            NightRender.drawDynamicThemedGlassCard(
                graphics, cx, cy, cardW, cardH, cardR,
                34f + hovBoost + onBoost, 20f + hovBoost * 0.5f,
                50f, 22f,
                cardAlpha, enabled ? 1f : 0f, card.animHover,
                card.animFocusX, card.animFocusY, hoverPhase,
                theme
            );

            if (card.icon().isItemIcon()) {
                NightRender.drawIcon(graphics, card.icon(), cx + 9.8f, cy + 8.0f, 14.2f, NightColor.argb(Math.round(255f * cardAlpha), 255, 255, 255));
            } else {
                int iconTint = NightColor.lerp(
                    NightColor.argb(Math.round(215f * cardAlpha), 240, 245, 255),
                    NightColor.multiplyAlpha(accent, cardAlpha),
                    enabled ? 0.85f : 0.0f
                );
                NightRender.drawIcon(graphics, card.icon(), cx + 11f, cy + 9.2f, 11.8f, iconTint);
            }
            SatoshiFont.draw(graphics, card.title(), cx + 27.5f, cy + 9.4f, 6.6f, TextGradient.pearl(cardAlpha, accent, enabled ? 0.34f : 0.16f, theme), SatoshiWeight.SEMIBOLD);

            if (card.isToggleable()) {
                float swX = cx + cardW - 34.0f;
                NightRender.drawSwitch(graphics, swX, cy + 9.2f, 22f, 12f, enabled ? 1f : 0f, hov ? 1f : 0f, cardAlpha, theme);
                if (card.isBindable() && config.keybinds() != null) {
                    renderKeybindPill(graphics, config, state, actions, card.id(), swX - 6f, cy + 9.5f, lx, ly, 1f, cardAlpha, true, interactive);
                }
            } else if (card.isBindable() && config.keybinds() != null) {
                renderKeybindPill(graphics, config, state, actions, card.id(), cx + cardW - 11f, cy + 9.5f, lx, ly, 1f, cardAlpha, true, interactive);
            }

            if (hitEntry.matchedControl() != null) {
                String matchTag = "Setting: " + hitEntry.matchedControl().label();
                SatoshiFont.draw(
                    graphics,
                    SatoshiFont.ellipsize(matchTag, cardW - 22f, 4.9f, SatoshiWeight.SEMIBOLD),
                    cx + 11f, cy + 26.5f, 4.9f,
                    TextGradient.accent(0.95f * cardAlpha, accent, theme), SatoshiWeight.SEMIBOLD
                );
                SatoshiFont.draw(
                    graphics,
                    SatoshiFont.ellipsize("Click to open in " + hitEntry.categoryTitle(), cardW - 22f, 4.4f, SatoshiWeight.MEDIUM),
                    cx + 11f, cy + 36.2f, 4.4f,
                    TextGradient.mist(0.74f * cardAlpha, theme), SatoshiWeight.MEDIUM
                );
            } else {
                List<String> sumLines = SatoshiFont.wrapLines(card.summary(), cardW - 22f, 4.7f, SatoshiWeight.MEDIUM);
                float lyText = cy + 27.0f;
                for (int i = 0, lim = Math.min(2, sumLines.size()); i < lim; i++) {
                    SatoshiFont.draw(graphics, sumLines.get(i), cx + 11f, lyText, 4.7f, TextGradient.mist(0.72f * cardAlpha, theme), SatoshiWeight.MEDIUM);
                    lyText += 6.9f;
                }
            }
        }

        state.searchScroller.drawScrollbar(graphics, startX + areaW + 3.8f, startY, bottomY, lx, ly, animDt, panelAlpha, interactive, theme);
    }

    private static float cascadeFactor(float progress, int slot) {
        float delayed = Math.clamp((progress - slot * 0.07f) / 0.60f, 0.0f, 1.0f);
        return NightRender.easeOutCubic(delayed);
    }
}
