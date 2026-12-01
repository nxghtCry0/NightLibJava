// src/main/java/dev/nightlib/screen/NightDashboardView.java
package dev.nightlib.screen;

import dev.nightlib.asset.LucideIcon;
import dev.nightlib.model.NightCard;
import dev.nightlib.model.NightCategory;
import dev.nightlib.model.NightDashboardProvider;
import dev.nightlib.model.NightHitRect;
import dev.nightlib.model.NightScreenActions;
import dev.nightlib.model.NightTab;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightLayoutStyle;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class NightDashboardView {
    private NightDashboardView() {
    }

    static void render(
        GuiGraphicsExtractor graphics,
        Minecraft minecraft,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        float panelW,
        float panelH,
        float lx,
        float ly,
        float animDt,
        float alpha,
        boolean interactive
    ) {
        NightDashboardProvider provider = config.dashboard();
        if (provider == null) {
            return;
        }
        NightDashboardProvider.Snapshot snapshot = provider.buildSnapshot(minecraft);
        if (snapshot == null) {
            return;
        }

        NightTheme theme = config.theme();
        boolean clientLayout = theme.layoutStyle() == NightLayoutStyle.CLIENT;
        float rScale = theme.cornerRadiusScale();
        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();
        float cardR = (clientLayout ? 9.5f : 12.5f) * rScale;
        float slideY = (1.0f - alpha) * 5.0f;

        float areaX = NightChrome.contentLeftX(theme);
        float areaW = NightChrome.contentWidth(theme, panelW);
        float topY = 46.0f;
        float bottomY = panelH - 10.0f;
        float viewportH = Math.max(60.0f, bottomY - topY);

        List<NightDashboardProvider.StatCard> stats = snapshot.stats() != null ? snapshot.stats() : List.of();
        int statCols = stats.isEmpty() ? 1 : (areaW >= 480.0f ? Math.min(4, stats.size()) : Math.min(2, stats.size()));
        int statRows = stats.isEmpty() ? 0 : (stats.size() + statCols - 1) / statCols;
        float statH = 66.0f;
        float gap = 8.0f;

        List<NightCard> quickCards = snapshot.showPinnedAndActive() ? collectPinnedAndActiveCards(config, 6) : List.of();
        List<NightDashboardProvider.ActivityItem> activity = snapshot.recentActivity() != null ? snapshot.recentActivity() : List.of();
        boolean hasMiddleSplit = snapshot.showPinnedAndActive() || !activity.isEmpty();
        float splitH = 122.0f;

        List<NightDashboardProvider.DashboardAction> buttons = snapshot.actions() != null ? snapshot.actions() : List.of();
        float actionH = 33.5f;

        float headerH = 56.0f;
        float totalContentH = headerH
            + (statRows > 0 ? (gap + statRows * statH + (statRows - 1) * gap) : 0.0f)
            + (hasMiddleSplit ? (gap + splitH) : 0.0f)
            + (!buttons.isEmpty() ? (gap + actionH) : 0.0f)
            + 4.0f;

        state.dashboardScroller.updateBounds(Math.max(0.0f, totalContentH - viewportH), viewportH, totalContentH);
        float scrollOff = state.dashboardScroller.visualOffset();
        float cursorY = topY - scrollOff + slideY;

        NightRender.enableScissor(graphics, (int) areaX - 2, (int) topY, (int) (areaX + areaW + 10f), (int) bottomY);

        // 1. Hero Player & World Banner
        NightRender.drawThemedGlassCard(graphics, areaX, cursorY, areaW, headerH, cardR, 40f, 23f, 64f, 26f, alpha, 0.38f, 0f, theme);

        float leftLeadX = areaX + 12.0f;
        if (!clientLayout) {
            float backW = 5.5f + 9.2f + 3.0f + SatoshiFont.width("Back", 5.3f, SatoshiWeight.SEMIBOLD) + 6.0f;
            NightHitRect backBtn = new NightHitRect(areaX + 9f, cursorY + (headerH - 19f) * 0.5f, backW, 19f);
            if (interactive) state.dashboardBackHitbox = backBtn;
            state.dashboardBackHover = NightRender.approachExp(state.dashboardBackHover, (interactive && backBtn.contains(lx, ly)) ? 1.0f : 0.0f, 18.0f, animDt);
            NightRender.drawThemedGlassCard(
                graphics, backBtn.x(), backBtn.y(), backBtn.w(), backBtn.h(), Math.min(9.5f, 9.5f * rScale),
                34f + 28f * state.dashboardBackHover, 20f + 16f * state.dashboardBackHover,
                56f + 34f * state.dashboardBackHover, 26f + 16f * state.dashboardBackHover,
                alpha, 0f, state.dashboardBackHover, theme
            );
            NightRender.drawIcon(graphics, LucideIcon.ARROW_LEFT, backBtn.x() + 5.5f, backBtn.y() + (backBtn.h() - 9.2f) * 0.5f, 9.2f, NightColor.argb(Math.round(235f * alpha), 255, 255, 255));
            SatoshiFont.draw(graphics, "Back", backBtn.x() + 17.7f, backBtn.y() + (backBtn.h() - 5.3f) * 0.5f, 5.3f, TextGradient.pearl(0.95f * alpha, accent, 0.22f, theme), SatoshiWeight.SEMIBOLD);
            leftLeadX = backBtn.x() + backBtn.w() + 10.0f;
        }

        float avR = 17.5f;
        float avCx = leftLeadX + avR;
        float avCy = cursorY + headerH * 0.5f;
        Identifier skin = provider.avatarSkin(minecraft);
        if (skin == null) skin = NightChrome.resolveDefaultPlayerSkin(minecraft);
        NightRender.drawRoundedShadow(graphics, avCx - avR, avCy - avR + 1f, avR * 2f, avR * 2f, avR, 5.0f, NightColor.argb(Math.round(90f * alpha), 0, 0, 0));
        NightRender.drawCircularPlayerAvatar(graphics, skin, avCx, avCy, avR, NightColor.argb(Math.round(255f * alpha), 255, 255, 255));
        NightRender.drawRoundedBorder(graphics, avCx - avR, avCy - avR, avR * 2f, avR * 2f, avR, 1.35f, NightColor.multiplyAlpha(accent, 0.92f * alpha), NightColor.multiplyAlpha(secondary, 0.80f * alpha));

        int statusDot = provider.hasActiveStatus() ? theme.successColor() : 0xFF8C94A0;
        NightRender.drawRoundedRect(graphics, avCx + avR - 5.4f, avCy + avR - 5.4f, 6.2f, 6.2f, 3.1f, NightColor.argb(Math.round(235f * alpha), 12, 14, 20));
        NightRender.drawRoundedRect(graphics, avCx + avR - 4.4f, avCy + avR - 4.4f, 4.2f, 4.2f, 2.1f, NightColor.multiplyAlpha(statusDot, alpha));

        float rightBoundX = areaX + areaW - 12.0f;
        NightDashboardProvider.LocationBadge loc = snapshot.location();
        if (loc != null) {
            float locFont = 5.3f;
            float subFont = 4.3f;
            float locMainW = SatoshiFont.width(loc.coordsLabel(), locFont, SatoshiWeight.SEMIBOLD) + 23.0f;
            float locSubW = SatoshiFont.width(loc.subDetail(), subFont, SatoshiWeight.MEDIUM) + 16.0f;
            float locBoxW = Math.clamp(Math.max(locMainW, locSubW), 130.0f, Math.min(226.0f, areaW * 0.44f));
            float locBoxH = 34.5f;
            float locBoxX = rightBoundX - locBoxW;
            float locBoxY = cursorY + (headerH - locBoxH) * 0.5f;

            NightHitRect locHit = new NightHitRect(locBoxX, locBoxY, locBoxW, locBoxH);
            boolean canCopy = loc.clipboardText() != null && !loc.clipboardText().isEmpty();
            if (interactive && canCopy) {
                state.dashboardCoordsHitbox = locHit;
                state.dashboardCoordsClipboard = loc.clipboardText();
            }
            boolean locHov = interactive && canCopy && locHit.contains(lx, ly);
            state.dashboardCoordsHover = NightRender.approachExp(state.dashboardCoordsHover, locHov ? 1.0f : 0.0f, 18.0f, animDt);
            if (locHov && actions != null) {
                actions.pushTooltip("Coordinates", "Click to copy " + loc.clipboardText() + " to your clipboard.", lx, ly);
            }

            float lr = Math.min(7.5f, 7.5f * rScale);
            int locBg = NightColor.lerp(
                NightColor.argb(Math.round(115f * alpha), 15, 18, 26),
                NightColor.multiplyAlpha(accent, 0.22f * alpha),
                state.dashboardCoordsHover
            );
            int locRim = NightColor.lerp(
                NightColor.argb(Math.round(38f * alpha), 220, 230, 248),
                NightColor.multiplyAlpha(accent, 0.85f * alpha),
                state.dashboardCoordsHover
            );
            NightRender.drawRoundedRect(graphics, locBoxX, locBoxY, locBoxW, locBoxH, lr, locBg);
            NightRender.drawRoundedBorder(graphics, locBoxX, locBoxY, locBoxW, locBoxH, lr, 0.85f, locRim);

            NightRender.drawIcon(graphics, LucideIcon.COMPASS, locBoxX + 8.0f, locBoxY + 8.4f, 9.2f, NightColor.multiplyAlpha(accent, alpha));
            SatoshiFont.draw(
                graphics,
                SatoshiFont.ellipsize(loc.coordsLabel(), locBoxW - 22f, locFont, SatoshiWeight.SEMIBOLD),
                locBoxX + 20.2f, locBoxY + 8.6f, locFont,
                TextGradient.pearl(alpha, accent, 0.25f, theme),
                SatoshiWeight.SEMIBOLD
            );
            SatoshiFont.draw(
                graphics,
                SatoshiFont.ellipsize(loc.subDetail(), locBoxW - 15f, subFont, SatoshiWeight.MEDIUM),
                locBoxX + 8.5f, locBoxY + 19.6f, subFont,
                state.dashboardCoordsHover > 0.35f ? TextGradient.accent(0.95f * alpha, accent, theme) : TextGradient.mist(0.80f * alpha, theme),
                SatoshiWeight.MEDIUM
            );
            rightBoundX = locBoxX - 10.0f;
        } else if (snapshot.badgeText() != null && !snapshot.badgeText().isEmpty()) {
            float pillFont = 5.0f;
            float pillW = SatoshiFont.width(snapshot.badgeText(), pillFont, SatoshiWeight.SEMIBOLD) + 14.0f;
            float pillH = 18.0f;
            float pillX = rightBoundX - pillW;
            float pillY = cursorY + (headerH - pillH) * 0.5f;
            NightRender.drawThemedGlassCard(graphics, pillX, pillY, pillW, pillH, pillH * 0.5f, 38f, 22f, 64f, 28f, alpha, 0.65f, 0f, theme);
            SatoshiFont.drawCentered(graphics, snapshot.badgeText(), pillX + pillW * 0.5f, pillY + (pillH - pillFont * 1.04f) * 0.5f, pillFont, TextGradient.accent(0.98f * alpha, accent, theme), SatoshiWeight.SEMIBOLD);
            rightBoundX = pillX - 10.0f;
        }

        float nameX = avCx + avR + 12.0f;
        float availLeftW = Math.max(60.0f, rightBoundX - nameX);
        float nameSz = 8.2f;
        float subSz = 4.85f;
        float nameGap = 3.4f;
        float nameBlockTop = cursorY + (headerH - (nameSz + nameGap + subSz * 1.04f)) * 0.5f;
        String drawnName = SatoshiFont.ellipsize(snapshot.title(), availLeftW * 0.65f, nameSz, SatoshiWeight.SEMIBOLD);
        SatoshiFont.draw(graphics, drawnName, nameX, nameBlockTop, nameSz, TextGradient.pearl(alpha, accent, 0.30f, theme), SatoshiWeight.SEMIBOLD);

        if (loc != null && snapshot.badgeText() != null && !snapshot.badgeText().isEmpty()) {
            float nameW = SatoshiFont.width(drawnName, nameSz, SatoshiWeight.SEMIBOLD);
            float badgeFont = 4.45f;
            float badgeW = SatoshiFont.width(snapshot.badgeText(), badgeFont, SatoshiWeight.SEMIBOLD) + 9.0f;
            float badgeX = nameX + nameW + 7.0f;
            if (badgeX + badgeW <= rightBoundX) {
                float badgeH = 12.5f;
                float badgeY = nameBlockTop + (nameSz - badgeH) * 0.5f + 0.4f;
                NightRender.drawRoundedRect(graphics, badgeX, badgeY, badgeW, badgeH, badgeH * 0.5f, NightColor.multiplyAlpha(accent, 0.22f * alpha));
                NightRender.drawRoundedBorder(graphics, badgeX, badgeY, badgeW, badgeH, badgeH * 0.5f, 0.75f, NightColor.multiplyAlpha(accent, 0.68f * alpha));
                SatoshiFont.drawCentered(graphics, snapshot.badgeText(), badgeX + badgeW * 0.5f, badgeY + (badgeH - badgeFont * 1.04f) * 0.5f, badgeFont, TextGradient.accent(0.96f * alpha, accent, theme), SatoshiWeight.SEMIBOLD);
            }
        }

        SatoshiFont.draw(
            graphics,
            SatoshiFont.ellipsize(snapshot.subtitle(), availLeftW, subSz, SatoshiWeight.MEDIUM),
            nameX, nameBlockTop + nameSz + nameGap, subSz,
            TextGradient.mist(0.86f * alpha, theme),
            SatoshiWeight.MEDIUM
        );

        cursorY += headerH;

        // 2. Session Milestone Stat Cards
        if (!stats.isEmpty()) {
            cursorY += gap;
            float statW = (areaW - gap * (statCols - 1)) / (float) statCols;
            float sRad = (clientLayout ? 8.5f : 11.5f) * rScale;

            for (int idx = 0; idx < stats.size(); idx++) {
                NightDashboardProvider.StatCard st = stats.get(idx);
                int col = idx % statCols;
                int rIdx = idx / statCols;
                float sx = areaX + col * (statW + gap);
                float sy = cursorY + rIdx * (statH + gap);
                float barFill = Math.clamp(st.progress(), 0.0f, 1.0f);

                NightRender.drawThemedGlassCard(graphics, sx, sy, statW, statH, sRad, 32f, 19f, 50f, 22f, alpha, barFill * 0.35f, 0f, theme);
                NightRender.drawIconBadge(graphics, st.icon(), sx + 9.5f, sy + 7.5f, 16.5f, 0.55f, alpha, theme);
                SatoshiFont.draw(
                    graphics,
                    SatoshiFont.ellipsize(st.label(), statW - 35f, 5.1f, SatoshiWeight.MEDIUM),
                    sx + 30.5f, sy + 11.2f, 5.1f,
                    TextGradient.silver(0.88f * alpha, theme),
                    SatoshiWeight.MEDIUM
                );
                SatoshiFont.draw(
                    graphics,
                    SatoshiFont.ellipsize(st.value(), statW - 20f, 7.8f, SatoshiWeight.SEMIBOLD),
                    sx + 10.0f, sy + 29.2f, 7.8f,
                    TextGradient.pearl(alpha, accent, 0.28f, theme),
                    SatoshiWeight.SEMIBOLD
                );
                SatoshiFont.draw(
                    graphics,
                    SatoshiFont.ellipsize(st.detail(), statW - 20f, 4.3f, SatoshiWeight.MEDIUM),
                    sx + 10.0f, sy + 45.2f, 4.3f,
                    TextGradient.mist(0.76f * alpha, theme),
                    SatoshiWeight.MEDIUM
                );

                float barX = sx + 10.0f;
                float barW = statW - 20.0f;
                float barY = sy + statH - 7.5f;
                NightRender.drawRoundedRect(graphics, barX, barY, barW, 2.8f, 1.4f, NightColor.argb(Math.round(32f * alpha), 215, 226, 248));
                if (barFill > 0.01f) {
                    int fillTint = NightColor.lerp(accent, secondary, barFill * 0.55f);
                    NightRender.drawRoundedRect(graphics, barX, barY, Math.max(3.0f, barW * barFill), 2.8f, 1.4f, NightColor.multiplyAlpha(fillTint, 0.92f * alpha));
                }
            }
            cursorY += statRows * statH + (statRows - 1) * gap;
        }

        // 3. Two-Column Split: Pinned & Active Mods (Left) + Recent Session Activity (Right)
        if (hasMiddleSplit) {
            cursorY += gap;
            float halfW = (areaW - gap) * 0.5f;
            float boxR = (clientLayout ? 8.5f : 11.5f) * rScale;

            // Left box: Pinned & Active
            float leftX = areaX;
            NightRender.drawThemedGlassCard(graphics, leftX, cursorY, halfW, splitH, boxR, 30f, 18f, 48f, 20f, alpha, 0.15f, 0f, theme);
            NightRender.drawIcon(graphics, LucideIcon.PIN_FILLED, leftX + 10.5f, cursorY + 9.5f, 9.0f, NightColor.multiplyAlpha(accent, alpha));
            SatoshiFont.draw(graphics, "Pinned & Active", leftX + 23.0f, cursorY + 9.5f, 5.5f, TextGradient.pearl(alpha, accent, 0.22f, theme), SatoshiWeight.SEMIBOLD);
            SatoshiFont.drawRight(graphics, "Click to toggle  •  Right click to edit", leftX + halfW - 10.5f, cursorY + 10.4f, 4.1f, TextGradient.mist(0.62f * alpha, theme), SatoshiWeight.MEDIUM);
            NightRender.drawRoundedRect(graphics, leftX + 10f, cursorY + 23.5f, halfW - 20f, 0.7f, 0.35f, NightColor.argb(Math.round(20f * alpha), 220, 230, 248));

            if (quickCards.isEmpty()) {
                SatoshiFont.drawCentered(
                    graphics,
                    "Pin your favourite cards or enable mods to access them here.",
                    leftX + halfW * 0.5f, cursorY + splitH * 0.5f + 4.0f, 4.7f,
                    TextGradient.mist(0.68f * alpha, theme),
                    SatoshiWeight.MEDIUM
                );
            } else {
                float chipGapX = 6.5f;
                float chipGapY = 6.0f;
                float chipStartX = leftX + 10.0f;
                float chipStartY = cursorY + 29.5f;
                float chipW = (halfW - 20.0f - chipGapX) * 0.5f;
                float chipH = 27.0f;
                float chipR = Math.min(6.5f, 6.5f * rScale);

                for (int i = 0; i < quickCards.size(); i++) {
                    NightCard card = quickCards.get(i);
                    int cCol = i % 2;
                    int cRow = i / 2;
                    float cx = chipStartX + cCol * (chipW + chipGapX);
                    float cy = chipStartY + cRow * (chipH + chipGapY);
                    NightHitRect cHit = new NightHitRect(cx, cy, chipW, chipH);
                    if (interactive) {
                        state.dashboardCardChipHitboxes.add(new NightScreenState.CardRect(card, cHit));
                        state.detailOpenHitboxes.add(new NightScreenState.IdRect(card.id(), cHit));
                    }
                    boolean cHov = interactive && cHit.contains(lx, ly);
                    card.updateHoverState(cHov, (lx - cx) / Math.max(1.0f, chipW), (ly - cy) / Math.max(1.0f, chipH), animDt);
                    boolean on = card.isToggleable() && card.isEnabled();
                    float chipPhase = state.elapsedSeconds * theme.animationSpeedScale() + card.hoverPhaseOffset();

                    int chipBg = on
                        ? NightColor.multiplyAlpha(accent, (0.20f + 0.06f * card.animHover) * alpha)
                        : NightColor.argb(Math.round((88f + 20f * card.animHover) * alpha), 18, 22, 31);
                    int chipRim = on
                        ? NightColor.multiplyAlpha(accent, 0.68f * alpha)
                        : NightColor.argb(Math.round(32f * alpha), 220, 230, 248);
                    NightRender.drawRoundedRect(graphics, cx, cy, chipW, chipH, chipR, chipBg);
                    if (card.animHover > 0.008f) {
                        NightRender.drawDynamicHoverFill(
                            graphics, cx, cy, chipW, chipH, chipR, chipR,
                            card.animFocusX, card.animFocusY, chipPhase,
                            card.animHover, 0.28f, alpha, theme
                        );
                    }
                    NightRender.drawDynamicHoverBorder(
                        graphics, cx, cy, chipW, chipH, chipR, 0.85f,
                        chipRim, chipRim,
                        card.animFocusX, card.animFocusY, chipPhase,
                        card.animHover, alpha, theme
                    );

                    float icSz = card.icon().isItemIcon() ? 12.5f : 10.0f;
                    int icCol = card.icon().isItemIcon()
                        ? NightColor.argb(Math.round(255f * alpha), 255, 255, 255)
                        : (on ? NightColor.multiplyAlpha(accent, alpha) : NightColor.argb(Math.round(205f * alpha), 230, 238, 252));
                    NightRender.drawIcon(graphics, card.icon(), cx + 7.0f, cy + (chipH - icSz) * 0.5f, icSz, icCol);

                    float statusReserved = card.isPinned() ? 18.0f : 12.0f;
                    SatoshiFont.draw(
                        graphics,
                        SatoshiFont.ellipsize(card.title(), chipW - 23.0f - statusReserved, 4.95f, SatoshiWeight.SEMIBOLD),
                        cx + 21.5f, cy + (chipH - 4.95f) * 0.5f, 4.95f,
                        on ? TextGradient.pearl(alpha, accent, 0.26f, theme) : TextGradient.silver(0.90f * alpha, theme),
                        SatoshiWeight.SEMIBOLD
                    );

                    if (card.isPinned()) {
                        int pinTint = NightColor.lerp(accent | 0xFF000000, 0xFFFFFFFF, 0.25f);
                        NightRender.drawIcon(graphics, LucideIcon.PIN_FILLED, cx + chipW - (card.isToggleable() ? 19.0f : 13.0f), cy + (chipH - 7.5f) * 0.5f, 7.5f, NightColor.multiplyAlpha(pinTint, 0.90f * alpha));
                    }
                    if (card.isToggleable()) {
                        int dotC = on ? accent : NightColor.argb(140, 130, 142, 165);
                        NightRender.drawCircleFilled(graphics, cx + chipW - 7.5f, cy + chipH * 0.5f, 2.5f, NightColor.multiplyAlpha(dotC, alpha));
                    }
                }
            }

            // Right box: Recent Activity
            float rightX = areaX + halfW + gap;
            NightRender.drawThemedGlassCard(graphics, rightX, cursorY, halfW, splitH, boxR, 30f, 18f, 48f, 20f, alpha, 0.12f, 0f, theme);
            NightRender.drawIcon(graphics, LucideIcon.CLOCK, rightX + 10.5f, cursorY + 9.5f, 9.0f, NightColor.multiplyAlpha(accent, alpha));
            SatoshiFont.draw(graphics, "Recent Activity", rightX + 23.0f, cursorY + 9.5f, 5.5f, TextGradient.pearl(alpha, accent, 0.22f, theme), SatoshiWeight.SEMIBOLD);
            SatoshiFont.drawRight(graphics, "Session log", rightX + halfW - 10.5f, cursorY + 10.4f, 4.1f, TextGradient.mist(0.62f * alpha, theme), SatoshiWeight.MEDIUM);
            NightRender.drawRoundedRect(graphics, rightX + 10f, cursorY + 23.5f, halfW - 20f, 0.7f, 0.35f, NightColor.argb(Math.round(20f * alpha), 220, 230, 248));

            if (activity.isEmpty()) {
                SatoshiFont.drawCentered(
                    graphics,
                    "Join a world, explore biomes, or adjust mods to see your timeline.",
                    rightX + halfW * 0.5f, cursorY + splitH * 0.5f + 4.0f, 4.65f,
                    TextGradient.mist(0.68f * alpha, theme),
                    SatoshiWeight.MEDIUM
                );
            } else {
                float rowY = cursorY + 29.0f;
                int maxItems = Math.min(4, activity.size());
                for (int i = 0; i < maxItems; i++) {
                    NightDashboardProvider.ActivityItem item = activity.get(i);
                    float timeW = SatoshiFont.width(item.timeAgo(), 4.15f, SatoshiWeight.MEDIUM);

                    NightRender.drawRoundedRect(graphics, rightX + 10.5f, rowY + 1.5f, 16.5f, 16.5f, 5.0f, NightColor.multiplyAlpha(accent, 0.16f * alpha));
                    float icSz = (item.icon() != null && item.icon().isItemIcon()) ? 11.0f : 8.8f;
                    if (item.icon() != null) {
                        int icCol = item.icon().isItemIcon()
                            ? NightColor.argb(Math.round(255f * alpha), 255, 255, 255)
                            : NightColor.multiplyAlpha(accent, 0.95f * alpha);
                        NightRender.drawIcon(graphics, item.icon(), rightX + 10.5f + (16.5f - icSz) * 0.5f, rowY + 1.5f + (16.5f - icSz) * 0.5f, icSz, icCol);
                    }

                    float txtX = rightX + 32.0f;
                    float maxTxtW = Math.max(40.0f, (rightX + halfW - 12.0f - timeW - 8.0f) - txtX);
                    SatoshiFont.draw(
                        graphics,
                        SatoshiFont.ellipsize(item.title(), maxTxtW, 4.9f, SatoshiWeight.SEMIBOLD),
                        txtX, rowY + 2.0f, 4.9f,
                        TextGradient.silver(0.95f * alpha, theme),
                        SatoshiWeight.SEMIBOLD
                    );
                    SatoshiFont.draw(
                        graphics,
                        SatoshiFont.ellipsize(item.detail(), halfW - 44.0f, 4.2f, SatoshiWeight.MEDIUM),
                        txtX, rowY + 11.2f, 4.2f,
                        TextGradient.mist(0.72f * alpha, theme),
                        SatoshiWeight.MEDIUM
                    );
                    SatoshiFont.drawRight(
                        graphics,
                        item.timeAgo(),
                        rightX + halfW - 10.5f, rowY + 2.6f, 4.15f,
                        TextGradient.mist(0.62f * alpha, theme),
                        SatoshiWeight.MEDIUM
                    );
                    rowY += 23.5f;
                }
            }

            cursorY += splitH;
        }

        // 4. Quick Actions Strip
        if (!buttons.isEmpty()) {
            cursorY += gap;
            float btnGap = 8.0f;
            float btnW = (areaW - btnGap * (buttons.size() - 1)) / (float) buttons.size();
            float br = Math.min(9.0f, 9.0f * rScale);

            for (int i = 0; i < buttons.size(); i++) {
                NightDashboardProvider.DashboardAction b = buttons.get(i);
                float bx = areaX + i * (btnW + btnGap);
                NightHitRect hit = new NightHitRect(bx, cursorY, btnW, actionH);
                if (interactive) state.dashboardActionHitboxes.add(new NightScreenState.DashboardActionRect(b, hit));
                boolean hov = interactive && hit.contains(lx, ly);
                float prevHv = state.dashboardBtnHovers.getOrDefault(i, 0.0f);
                float hv = NightRender.approachExp(prevHv, hov ? 1.0f : 0.0f, 18.0f, animDt);
                state.dashboardBtnHovers.put(i, hv);

                if (b.danger()) {
                    int dangerColor = theme.dangerColor();
                    int topCol = NightColor.lerp(NightColor.argb(Math.round(32f * alpha), 255, 110, 120), NightColor.multiplyAlpha(dangerColor, 0.40f * alpha), hv);
                    int botCol = NightColor.argb(Math.round((18f + 16f * hv) * alpha), 180, 50, 60);
                    int rimCol = NightColor.multiplyAlpha(dangerColor, (0.52f + 0.36f * hv) * alpha);
                    NightRender.drawGlassCard(graphics, bx, cursorY, btnW, actionH, br, topCol, botCol, rimCol, botCol);
                } else {
                    NightRender.drawThemedGlassCard(
                        graphics, bx, cursorY, btnW, actionH, br,
                        32f + 22f * hv, 18f + 14f * hv, 50f + 32f * hv, 22f + 14f * hv,
                        alpha, b.active() ? 0.85f : hv * 0.45f, hv, theme
                    );
                }

                int icTint = b.danger()
                    ? NightColor.argb(Math.round(240f * alpha), 255, 130, 138)
                    : (b.active() ? NightColor.multiplyAlpha(accent, alpha) : NightColor.argb(Math.round((200f + 50f * hv) * alpha), 240, 245, 255));
                NightRender.drawIcon(graphics, b.icon(), bx + 9.0f, cursorY + (actionH - 10.5f) * 0.5f, 10.5f, icTint);
                float actTitleSz = 5.2f;
                float actSubSz = 4.15f;
                float actGap = 2.5f;
                float actTopY = cursorY + (actionH - (actTitleSz + actGap + actSubSz * 1.04f)) * 0.5f;
                SatoshiFont.draw(
                    graphics,
                    SatoshiFont.ellipsize(b.title(), btnW - 27f, actTitleSz, SatoshiWeight.SEMIBOLD),
                    bx + 23.5f, actTopY, actTitleSz,
                    TextGradient.pearl(alpha, b.danger() ? theme.dangerColor() : accent, 0.26f, theme),
                    SatoshiWeight.SEMIBOLD
                );
                SatoshiFont.draw(
                    graphics,
                    SatoshiFont.ellipsize(b.subtitle(), btnW - 27f, actSubSz, SatoshiWeight.MEDIUM),
                    bx + 23.5f, actTopY + actTitleSz + actGap, actSubSz,
                    TextGradient.mist(0.76f * alpha, theme),
                    SatoshiWeight.MEDIUM
                );
            }
        }

        state.dashboardScroller.drawScrollbar(graphics, areaX + areaW + 3.8f, topY, bottomY, lx, ly, animDt, alpha, interactive, theme);
        NightRender.disableScissor(graphics);
    }

    private static List<NightCard> collectPinnedAndActiveCards(NightUiConfig config, int maxItems) {
        List<NightCard> out = new ArrayList<>(maxItems);
        Set<String> seen = new LinkedHashSet<>();

        for (NightCategory cat : config.catalog().visibleCategories()) {
            for (NightTab tab : cat.visibleTabs()) {
                for (NightCard card : tab.visibleCards()) {
                    if (card.isPinned() && seen.add(card.id())) {
                        out.add(card);
                        if (out.size() >= maxItems) return out;
                    }
                }
            }
        }

        for (NightCategory cat : config.catalog().visibleCategories()) {
            if ("settings".equals(cat.id()) || "nightlib_settings".equals(cat.id())) continue;
            for (NightTab tab : cat.visibleTabs()) {
                for (NightCard card : tab.visibleCards()) {
                    if (card.isToggleable() && card.isEnabled() && seen.add(card.id())) {
                        out.add(card);
                        if (out.size() >= maxItems) return out;
                    }
                }
            }
        }

        return out;
    }
}
