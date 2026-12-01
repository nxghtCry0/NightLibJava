// src/main/java/dev/nightlib/screen/NightChrome.java
package dev.nightlib.screen;

import dev.nightlib.asset.LucideIcon;
import dev.nightlib.asset.NightIcon;
import dev.nightlib.model.NightCard;
import dev.nightlib.model.NightCatalog;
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
import dev.nightlib.theme.BorderStyle;
import dev.nightlib.theme.NightLayoutStyle;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

final class NightChrome {
    static final float CLIENT_SIDEBAR_W = 152.0f;

    private NightChrome() {
    }

    static float contentLeftX(NightTheme theme) {
        return theme.layoutStyle() == NightLayoutStyle.CLIENT ? (CLIENT_SIDEBAR_W + 14.0f) : 56.0f;
    }

    static float contentWidth(NightTheme theme, float panelW) {
        return theme.layoutStyle() == NightLayoutStyle.CLIENT ? (panelW - CLIENT_SIDEBAR_W - 28.0f) : (panelW - 72.0f);
    }

    static float cardsTopY(NightTheme theme, boolean pillBarVisible) {
        return (theme.layoutStyle() == NightLayoutStyle.CLIENT && pillBarVisible) ? 66.0f : 48.0f;
    }

    static void renderWindowSurface(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        float panelW,
        float panelH,
        float lx,
        float ly,
        float animDt,
        float panelAlpha
    ) {
        NightTheme theme = config.theme();
        boolean clientLayout = theme.layoutStyle() == NightLayoutStyle.CLIENT;
        float rScale = theme.cornerRadiusScale();
        float opScale = theme.glassOpacityScale();
        float outerR = (clientLayout ? 11.5f : 17.0f) * rScale;
        BorderStyle borderStyle = theme.borderStyle();
        int accent = theme.accentColor();

        NightRender.drawRoundedShadow(
            graphics, 0f, 2.5f, panelW, panelH, outerR, 16f,
            NightColor.argb(Math.round(132f * panelAlpha), 3, 4, 7)
        );

        int topAlpha = Math.clamp(Math.round(240f * opScale * panelAlpha), 0, 253);
        int botAlpha = Math.clamp(Math.round(248f * opScale * panelAlpha), 0, 254);
        int topSurface = theme.windowTopColor(topAlpha);
        int botSurface = theme.windowBottomColor(botAlpha);

        float rimMult = switch (borderStyle) {
            case CRISP -> 1.38f;
            case MINIMAL -> 0.50f;
            case GLOW -> 1.25f;
            default -> 0.95f;
        };
        int baseTopRim = NightColor.argb(Math.clamp(Math.round(64f * rimMult * panelAlpha), 0, 255), 225, 234, 252);
        int baseBotRim = NightColor.argb(Math.clamp(Math.round(22f * rimMult * panelAlpha), 0, 255), 195, 208, 235);

        int topRim = (borderStyle == BorderStyle.ACCENT || borderStyle == BorderStyle.GLOW)
            ? NightColor.lerp(baseTopRim, NightColor.multiplyAlpha(accent, 0.74f * panelAlpha), 0.48f)
            : baseTopRim;

        NightRender.drawRoundedGradient(graphics, 0f, 0f, panelW, panelH, outerR, topSurface, botSurface);

        if (clientLayout) {
            int sideTop = theme.sidebarTopColor(Math.clamp(Math.round(246f * opScale * panelAlpha), 0, 254));
            int sideBot = theme.sidebarBottomColor(Math.clamp(Math.round(252f * opScale * panelAlpha), 0, 255));
            NightRender.enableScissor(graphics, 0, 0, (int) CLIENT_SIDEBAR_W, (int) Math.ceil(panelH));
            NightRender.drawRoundedGradient(graphics, 0f, 0f, CLIENT_SIDEBAR_W + outerR + 6f, panelH, outerR, sideTop, sideBot);
            NightRender.disableScissor(graphics);

            NightRender.drawRoundedRect(
                graphics,
                CLIENT_SIDEBAR_W - 0.35f, 1.0f, 0.75f, panelH - 2.0f, 0.0f,
                NightColor.argb(Math.round(24f * panelAlpha), 220, 230, 248)
            );
            NightRender.drawRoundedRect(
                graphics,
                CLIENT_SIDEBAR_W, 39.6f, panelW - CLIENT_SIDEBAR_W - 1.0f, 0.75f, 0.0f,
                NightColor.argb(Math.round(18f * panelAlpha), 220, 230, 248)
            );
        }

        NightRender.drawRoundedBorder(graphics, 0f, 0f, panelW, panelH, outerR, 1.0f, topRim, baseBotRim);

        if (config.resizableWindow()) {
            NightHitRect grip = new NightHitRect(panelW - 14f, panelH - 14f, 14f, 14f);
            state.resizeGripRect = grip;
            boolean gHov = grip.contains(lx, ly) || state.resizingWindow;
            state.resizeGripHover = NightRender.approachExp(state.resizeGripHover, gHov ? 1.0f : 0.0f, 16.0f, animDt);
            int gripCol = NightColor.lerp(
                NightColor.argb(Math.round(48f * panelAlpha), 220, 230, 248),
                NightColor.multiplyAlpha(accent, 0.92f * panelAlpha),
                state.resizeGripHover
            );
            NightRender.drawLine(graphics, panelW - 10f, panelH - 4.5f, panelW - 4.5f, panelH - 10f, 1.3f, gripCol, gripCol, 0f);
            NightRender.drawLine(graphics, panelW - 7f, panelH - 4.5f, panelW - 4.5f, panelH - 7f, 1.3f, gripCol, gripCol, 0f);
        }
    }

    static void renderLeftRail(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        List<NightCategory> categories,
        int selectedCategoryIndex,
        float panelH,
        float lx,
        float ly,
        float animDt,
        float panelAlpha
    ) {
        NightTheme theme = config.theme();
        float rScale = theme.cornerRadiusScale();
        int accent = theme.accentColor();
        float railX = 9.0f;
        float railY = 9.0f;
        float railW = 36.0f;
        float railH = panelH - 18.0f;
        float railR = 12.0f * rScale;

        NightRender.drawThemedGlassCard(graphics, railX, railY, railW, railH, railR, 30f, 16f, 40f, 16f, panelAlpha, 0f, 0f, theme);

        float catTop = railY + 8.0f;
        float catBottom = railY + railH - 38.0f;
        float catViewH = Math.max(40.0f, catBottom - catTop);
        float totalCatH = categories.size() * 31.0f;
        state.railScroller.updateBounds(Math.max(0.0f, totalCatH - catViewH), catViewH, totalCatH);
        float scrollOff = state.railScroller.visualOffset();

        NightRender.enableScissor(graphics, (int) railX, (int) catTop, (int) (railX + railW), (int) catBottom);
        if (!categories.isEmpty()) {
            float targetIndicatorY = catTop + 15.0f + selectedCategoryIndex * 31.0f - scrollOff;
            state.railIndicatorY = state.railIndicatorY < 0.0f
                ? targetIndicatorY
                : NightRender.approachExp(state.railIndicatorY, targetIndicatorY, 18.0f, animDt);

            float pillR = Math.min(12.0f, 12.0f * rScale);
            NightRender.drawThemedGlassCard(
                graphics,
                railX + (railW - 24f) * 0.5f,
                state.railIndicatorY - 12f,
                24f, 24f, pillR,
                52f, 30f, 76f, 34f,
                panelAlpha, 0.58f, 0f, theme
            );

            for (int i = 0; i < categories.size(); i++) {
                NightCategory cat = categories.get(i);
                float cy = catTop + 15.0f + i * 31.0f - scrollOff;
                if (cy < catTop - 16f || cy > catBottom + 16f) continue;

                NightHitRect hit = new NightHitRect(railX + 4f, cy - 13f, railW - 8f, 26f);
                state.categoryHitboxes.add(new NightScreenState.IndexedRect(i, hit));

                boolean hovered = ly >= catTop && ly <= catBottom && hit.contains(lx, ly);
                boolean isSelected = i == selectedCategoryIndex && !state.dashboardOpen;
                cat.animHover = NightRender.approachExp(cat.animHover, hovered ? 1.0f : 0.0f, 16.0f, animDt);
                cat.animActive = NightRender.approachExp(cat.animActive, isSelected ? 1.0f : 0.0f, 16.0f, animDt);

                if (hovered && actions != null) {
                    actions.pushTooltip("", cat.title(), railX + railW + 2f, cy - 6f);
                }

                if (cat.animHover > 0.01f && !isSelected) {
                    NightRender.drawRoundedRect(
                        graphics,
                        railX + (railW - 22f) * 0.5f, cy - 11f, 22f, 22f, Math.min(11f, 11f * rScale),
                        NightColor.argb(Math.round(24f * cat.animHover * panelAlpha), 220, 230, 250)
                    );
                }

                float iconSize = (cat.icon().isItemIcon() ? 14.2f : 12.5f) + 0.8f * Math.max(cat.animHover, cat.animActive * 0.5f);
                int baseWhite = NightColor.argb(Math.round((172f + 83f * Math.max(cat.animActive, cat.animHover * 0.7f)) * panelAlpha), 240, 245, 255);
                int iconTint = cat.icon().isItemIcon()
                    ? NightColor.argb(Math.round(255f * panelAlpha), 255, 255, 255)
                    : NightColor.lerp(baseWhite, NightColor.multiplyAlpha(accent, panelAlpha), cat.animActive * 0.38f);
                NightRender.drawIcon(graphics, cat.icon(), railX + railW * 0.5f - iconSize * 0.5f, cy - iconSize * 0.5f, iconSize, iconTint);
            }
        }
        NightRender.disableScissor(graphics);

        float powerCy = railY + railH - 21.0f;
        NightHitRect pHit = new NightHitRect(railX + 4f, powerCy - 13f, railW - 8f, 26f);
        state.powerHitbox = pHit;
        boolean pHovered = pHit.contains(lx, ly);
        state.powerHover = NightRender.approachExp(state.powerHover, pHovered ? 1.0f : 0.0f, 16.0f, animDt);

        if (pHovered && actions != null) {
            actions.pushTooltip("", "Close menu", railX + railW + 2f, powerCy - 8f);
        }

        if (state.powerHover > 0.01f) {
            NightRender.drawRoundedRect(
                graphics,
                railX + (railW - 22f) * 0.5f, powerCy - 11f, 22f, 22f, Math.min(11f, 11f * rScale),
                NightColor.argb(Math.round(36f * state.powerHover * panelAlpha), 255, 110, 100)
            );
        }
        float pSize = 12.5f + 0.8f * state.powerHover;
        int pColor = NightColor.lerp(
            NightColor.argb(Math.round(190f * panelAlpha), 235, 240, 252),
            NightColor.argb(Math.round(255f * panelAlpha), 255, 145, 138),
            state.powerHover
        );
        NightRender.drawIcon(graphics, LucideIcon.POWER, railX + railW * 0.5f - pSize * 0.5f, powerCy - pSize * 0.5f, pSize, pColor);
    }

    static void renderClientSidebar(
        GuiGraphicsExtractor graphics,
        Minecraft minecraft,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        List<NightCategory> categories,
        int selectedCategoryIndex,
        float panelH,
        float lx,
        float ly,
        float animDt,
        float panelAlpha
    ) {
        NightTheme theme = config.theme();
        float rScale = theme.cornerRadiusScale();
        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();

        String brand = SatoshiFont.ellipsize(config.sidebarBrandTitle(), CLIENT_SIDEBAR_W - 22f, 8.0f, SatoshiWeight.SEMIBOLD);
        SatoshiFont.drawCentered(
            graphics, brand,
            CLIENT_SIDEBAR_W * 0.5f, 14.5f, 8.0f,
            TextGradient.accent(0.98f * panelAlpha, accent, theme),
            SatoshiWeight.SEMIBOLD
        );

        boolean hasHud = config.hudManager() != null && !config.hudManager().isEmpty();
        float rowX = 9.0f;
        float rowW = CLIENT_SIDEBAR_W - 18.0f;
        float itemR = Math.min(5.6f, 5.6f * rScale);

        if (hasHud) {
            float hudY = 40.5f;
            float hudH = 21.5f;
            NightHitRect hHit = new NightHitRect(rowX, hudY, rowW, hudH);
            state.hudEditorHitbox = hHit;
            boolean hudHov = hHit.contains(lx, ly);
            state.hudEditorHover = NightRender.approachExp(state.hudEditorHover, hudHov ? 1.0f : 0.0f, 16.0f, animDt);

            if (hudHov && actions != null) {
                actions.pushTooltip("Edit HUD", "Move, resize, and adjust opacity of on-screen widgets.", CLIENT_SIDEBAR_W + 4f, hudY);
            }

            if (state.hudEditorHover > 0.01f) {
                NightRender.drawRoundedRect(
                    graphics, rowX, hudY, rowW, hudH, itemR,
                    NightColor.argb(Math.round(24f * state.hudEditorHover * panelAlpha), 220, 230, 250)
                );
            }
            int glyphCol = NightColor.lerp(
                NightColor.argb(Math.round(175f * panelAlpha), 225, 233, 248),
                NightColor.multiplyAlpha(accent, panelAlpha),
                state.hudEditorHover
            );
            drawHudLayoutGlyph(graphics, rowX + 8.0f, hudY + (hudH - 9.4f) * 0.5f, 9.4f, glyphCol);
            SatoshiFont.draw(
                graphics, "Edit HUD",
                rowX + 22.5f, hudY + (hudH - 5.5f) * 0.5f, 5.5f,
                state.hudEditorHover > 0.3f
                    ? TextGradient.pearl(panelAlpha, accent, 0.25f, theme)
                    : TextGradient.mist(0.84f * panelAlpha, theme),
                SatoshiWeight.MEDIUM
            );
        }

        float footerTop = panelH - 41.0f;
        float catTop = hasHud ? 68.0f : 43.0f;
        float catBottom = footerTop - 4.0f;
        float catViewH = Math.max(40.0f, catBottom - catTop);

        int catCount = categories.size();
        float[] rowOffsets = new float[catCount];
        float[] groupOffsets = new float[catCount];
        String[] groupTitles = new String[catCount];
        float cursorY = 0.0f;
        String prevGroup = "";

        for (int i = 0; i < catCount; i++) {
            NightCategory cat = categories.get(i);
            String grp = cat.group().trim();
            if (!grp.isEmpty() && !grp.equalsIgnoreCase(prevGroup)) {
                if (cursorY > 0.5f) {
                    cursorY += 6.5f;
                }
                groupTitles[i] = grp.toUpperCase(Locale.ROOT);
                groupOffsets[i] = cursorY;
                cursorY += 13.0f;
                prevGroup = grp;
            } else if (grp.isEmpty() && !prevGroup.isEmpty()) {
                cursorY += 5.0f;
                prevGroup = "";
            }
            rowOffsets[i] = cursorY;
            cursorY += 24.5f;
        }

        float totalCatH = Math.max(0.0f, cursorY - 2.0f);
        state.railScroller.updateBounds(Math.max(0.0f, totalCatH - catViewH), catViewH, totalCatH);
        float scrollOff = state.railScroller.visualOffset();

        NightRender.enableScissor(graphics, 0, (int) catTop, (int) CLIENT_SIDEBAR_W, (int) catBottom);
        if (catCount > 0) {
            int safeSel = Math.clamp(selectedCategoryIndex, 0, catCount - 1);
            float targetY = catTop + rowOffsets[safeSel] - scrollOff;
            state.railIndicatorY = state.railIndicatorY < 0.0f
                ? targetY
                : NightRender.approachExp(state.railIndicatorY, targetY, 18.0f, animDt);

            boolean searchActive = !state.searchQuery.isBlank() || config.navigationMemory().searchFilter() != NightCatalog.SearchFilter.ALL;
            if (!state.dashboardOpen && !searchActive) {
                int pillLeft = NightColor.multiplyAlpha(accent, 0.96f * panelAlpha);
                int pillRight = NightColor.multiplyAlpha(NightColor.lerp(accent, secondary, 0.22f), 0.94f * panelAlpha);
                NightRender.drawRoundedShadow(
                    graphics, rowX, state.railIndicatorY + 0.8f, rowW, 22.0f, itemR, 4.5f,
                    NightColor.multiplyAlpha(accent, 0.24f * panelAlpha)
                );
                NightRender.drawRoundedHorizontalGradient(
                    graphics, rowX, state.railIndicatorY, rowW, 22.0f, itemR, pillLeft, pillRight
                );
            }

            for (int i = 0; i < catCount; i++) {
                if (groupTitles[i] != null) {
                    float gy = catTop + groupOffsets[i] - scrollOff;
                    if (gy >= catTop - 10f && gy <= catBottom + 4f) {
                        SatoshiFont.draw(
                            graphics,
                            SatoshiFont.ellipsize(groupTitles[i], rowW - 10f, 4.15f, SatoshiWeight.SEMIBOLD),
                            rowX + 6.0f, gy + 2.0f, 4.15f,
                            TextGradient.mist(0.46f * panelAlpha, theme),
                            SatoshiWeight.SEMIBOLD
                        );
                    }
                }

                NightCategory cat = categories.get(i);
                float ry = catTop + rowOffsets[i] - scrollOff;
                float rh = 22.0f;
                if (ry + rh < catTop - 8f || ry > catBottom + 8f) continue;

                NightHitRect hit = new NightHitRect(rowX, ry, rowW, rh);
                state.categoryHitboxes.add(new NightScreenState.IndexedRect(i, hit));

                boolean hovered = ly >= catTop && ly <= catBottom && hit.contains(lx, ly);
                boolean isSelected = i == safeSel && !state.dashboardOpen && !searchActive;
                cat.animHover = NightRender.approachExp(cat.animHover, hovered ? 1.0f : 0.0f, 16.0f, animDt);
                cat.animActive = NightRender.approachExp(cat.animActive, isSelected ? 1.0f : 0.0f, 16.0f, animDt);

                if (cat.animHover > 0.01f && !isSelected) {
                    NightRender.drawRoundedRect(
                        graphics, rowX, ry, rowW, rh, itemR,
                        NightColor.argb(Math.round(22f * cat.animHover * panelAlpha), 220, 230, 250)
                    );
                }

                float icSz = cat.icon().isItemIcon() ? 12.6f : 10.2f;
                int icCol = cat.icon().isItemIcon()
                    ? NightColor.argb(Math.round(255f * panelAlpha), 255, 255, 255)
                    : NightColor.lerp(
                        NightColor.argb(Math.round((168f + 62f * cat.animHover) * panelAlpha), 225, 233, 248),
                        NightColor.argb(Math.round(255f * panelAlpha), 255, 255, 255),
                        cat.animActive
                    );
                NightRender.drawIcon(graphics, cat.icon(), rowX + 8.0f, ry + (rh - icSz) * 0.5f, icSz, icCol);

                SatoshiWeight weight = cat.animActive > 0.5f ? SatoshiWeight.SEMIBOLD : SatoshiWeight.MEDIUM;
                TextGradient labelGrad = cat.animActive > 0.5f
                    ? TextGradient.solid(NightColor.argb(Math.round(255f * panelAlpha), 255, 255, 255))
                    : TextGradient.lerp(
                        TextGradient.mist(0.80f * panelAlpha, theme),
                        TextGradient.silver(0.96f * panelAlpha, theme),
                        cat.animHover
                    );
                SatoshiFont.draw(
                    graphics,
                    SatoshiFont.ellipsize(cat.title(), rowW - 30f, 5.55f, weight),
                    rowX + 22.5f, ry + (rh - 5.55f) * 0.5f, 5.55f,
                    labelGrad, weight
                );
            }
        }
        NightRender.disableScissor(graphics);

        NightRender.drawRoundedRect(
            graphics,
            0.0f, footerTop, CLIENT_SIDEBAR_W, 0.75f, 0.0f,
            NightColor.argb(Math.round(18f * panelAlpha), 220, 230, 248)
        );

        NightDashboardProvider dashboard = config.dashboard();
        NightHitRect footHit = new NightHitRect(6.0f, footerTop + 3.0f, CLIENT_SIDEBAR_W - 12.0f, 35.0f);
        boolean footHov = dashboard != null && footHit.contains(lx, ly);
        if (dashboard != null) {
            state.avatarHitbox = footHit;
            state.avatarHover = NightRender.approachExp(state.avatarHover, footHov ? 1.0f : 0.0f, 16.0f, animDt);
            if (footHov && actions != null) {
                actions.pushTooltip("Overview", "View your coordinates, session progress, and active mods.", CLIENT_SIDEBAR_W + 4f, footerTop + 6f);
            }
            float activeOpen = state.dashboardProgress;
            if (activeOpen > 0.01f || state.avatarHover > 0.01f) {
                int hoverBg = NightColor.argb(Math.round(22f * state.avatarHover * panelAlpha), 220, 230, 250);
                int openBg = NightColor.multiplyAlpha(accent, 0.20f * panelAlpha);
                NightRender.drawRoundedRect(
                    graphics, footHit.x(), footHit.y(), footHit.w(), footHit.h(), itemR,
                    NightColor.lerp(hoverBg, openBg, activeOpen)
                );
                if (activeOpen > 0.02f) {
                    NightRender.drawRoundedBorder(
                        graphics, footHit.x(), footHit.y(), footHit.w(), footHit.h(), itemR, 0.85f,
                        NightColor.multiplyAlpha(accent, 0.65f * activeOpen * panelAlpha)
                    );
                }
            }
        }

        Identifier skinTex = dashboard != null ? dashboard.avatarSkin(minecraft) : null;
        if (skinTex == null) {
            skinTex = resolveDefaultPlayerSkin(minecraft);
        }
        float avCx = 20.5f;
        float avCy = footerTop + 20.5f;
        float avR = 8.8f;
        NightRender.drawCircularPlayerAvatar(graphics, skinTex, avCx, avCy, avR, NightColor.argb(Math.round(255f * panelAlpha), 255, 255, 255));
        NightRender.drawRoundedBorder(
            graphics, avCx - avR, avCy - avR, avR * 2f, avR * 2f, avR, 1.0f,
            NightColor.lerp(
                NightColor.argb(Math.round(80f * panelAlpha), 230, 238, 252),
                NightColor.multiplyAlpha(accent, panelAlpha),
                state.dashboardProgress
            )
        );

        int dotCol = (dashboard == null || dashboard.hasActiveStatus()) ? theme.successColor() : 0xFF8C94A0;
        float dotX = avCx + avR - 3.1f;
        float dotY = avCy + avR - 3.1f;
        NightRender.drawRoundedRect(graphics, dotX - 0.7f, dotY - 0.7f, 4.4f, 4.4f, 2.2f, NightColor.argb(Math.round(235f * panelAlpha), 10, 12, 18));
        NightRender.drawRoundedRect(graphics, dotX, dotY, 3.0f, 3.0f, 1.5f, NightColor.multiplyAlpha(dotCol, panelAlpha));

        String userName = minecraft.getUser() != null ? minecraft.getUser().getName() : "Player";
        String footerSub = minecraft.player != null
            ? ("XYZ " + minecraft.player.getBlockX() + ", " + minecraft.player.getBlockY() + ", " + minecraft.player.getBlockZ())
            : config.sidebarSubtitle();
        float maxNameW = dashboard != null ? 84.0f : 102.0f;
        SatoshiFont.draw(
            graphics,
            SatoshiFont.ellipsize(userName, maxNameW, 5.3f, SatoshiWeight.SEMIBOLD),
            34.5f, footerTop + 14.3f, 5.3f,
            TextGradient.silver(0.95f * panelAlpha, theme),
            SatoshiWeight.SEMIBOLD
        );
        SatoshiFont.draw(
            graphics,
            SatoshiFont.ellipsize(footerSub, maxNameW, 4.15f, SatoshiWeight.MEDIUM),
            34.5f, footerTop + 21.9f, 4.15f,
            TextGradient.mist((minecraft.player != null ? 0.68f : 0.54f) * panelAlpha, theme),
            SatoshiWeight.MEDIUM
        );

        if (dashboard != null) {
            int iconCol = NightColor.lerp(
                NightColor.argb(Math.round(150f * panelAlpha), 220, 230, 248),
                NightColor.multiplyAlpha(accent, panelAlpha),
                Math.max(state.avatarHover, state.dashboardProgress)
            );
            NightRender.drawIcon(graphics, LucideIcon.COMPASS, CLIENT_SIDEBAR_W - 22.0f, footerTop + 15.8f, 9.5f, iconCol);
        }
    }

    static void renderClientHeader(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        NightCategory activeCategory,
        List<NightTab> tabs,
        int activeClientPill,
        float panelW,
        float lx,
        float ly,
        float animDt,
        float panelAlpha
    ) {
        NightTheme theme = config.theme();
        float rScale = theme.cornerRadiusScale();
        int accent = theme.accentColor();

        boolean canBack = state.canGoBack();
        boolean canFwd = state.canGoForward();
        NightHitRect backRect = new NightHitRect(CLIENT_SIDEBAR_W + 10.0f, 11.0f, 18.0f, 18.0f);
        NightHitRect fwdRect = new NightHitRect(CLIENT_SIDEBAR_W + 30.0f, 11.0f, 18.0f, 18.0f);
        state.navBackHitbox = backRect;
        state.navForwardHitbox = fwdRect;

        boolean bHov = canBack && backRect.contains(lx, ly);
        boolean fHov = canFwd && fwdRect.contains(lx, ly);
        state.navBackHover = NightRender.approachExp(state.navBackHover, bHov ? 1.0f : 0.0f, 16.0f, animDt);
        state.navForwardHover = NightRender.approachExp(state.navForwardHover, fHov ? 1.0f : 0.0f, 16.0f, animDt);

        if (state.navBackHover > 0.01f) {
            NightRender.drawRoundedRect(graphics, backRect.x(), backRect.y(), backRect.w(), backRect.h(), 4.5f, NightColor.argb(Math.round(24f * state.navBackHover * panelAlpha), 220, 230, 250));
        }
        if (state.navForwardHover > 0.01f) {
            NightRender.drawRoundedRect(graphics, fwdRect.x(), fwdRect.y(), fwdRect.w(), fwdRect.h(), 4.5f, NightColor.argb(Math.round(24f * state.navForwardHover * panelAlpha), 220, 230, 250));
        }

        int backCol = canBack
            ? NightColor.argb(Math.round((168f + 82f * state.navBackHover) * panelAlpha), 235, 242, 255)
            : NightColor.argb(Math.round(58f * panelAlpha), 195, 205, 224);
        int fwdCol = canFwd
            ? NightColor.argb(Math.round((168f + 82f * state.navForwardHover) * panelAlpha), 235, 242, 255)
            : NightColor.argb(Math.round(58f * panelAlpha), 195, 205, 224);

        NightRender.drawIcon(graphics, LucideIcon.ARROW_LEFT, backRect.x() + 4.25f, backRect.y() + 4.25f, 9.5f, backCol);
        NightRender.drawTexturedQuad(
            graphics, LucideIcon.ARROW_LEFT.texture(),
            fwdRect.x() + 4.25f, fwdRect.y() + 4.25f, 9.5f, 9.5f,
            1.0f, 0.0f, 0.0f, 1.0f, fwdCol
        );

        boolean searchActive = !state.searchQuery.isBlank() || config.navigationMemory().searchFilter() != NightCatalog.SearchFilter.ALL;
        String headerTitle;
        if (state.dashboardOpen) {
            headerTitle = "Overview";
        } else if (state.openDetailCardId != null) {
            NightCard openCard = config.catalog().findCard(state.openDetailCardId);
            headerTitle = openCard != null ? openCard.title() : (activeCategory != null ? activeCategory.title() : config.title().getString());
        } else if (searchActive) {
            headerTitle = "Search";
        } else if (activeCategory != null) {
            headerTitle = activeCategory.title();
        } else {
            headerTitle = config.title().getString();
        }

        float rightCursorX = panelW - 12.0f;

        NightHitRect closeHit = new NightHitRect(rightCursorX - 18.0f, 11.0f, 18.0f, 18.0f);
        state.powerHitbox = closeHit;
        boolean cHov = closeHit.contains(lx, ly);
        state.powerHover = NightRender.approachExp(state.powerHover, cHov ? 1.0f : 0.0f, 16.0f, animDt);
        if (cHov && actions != null) {
            actions.pushTooltip("", "Close menu", lx, ly);
        }
        if (state.powerHover > 0.01f) {
            NightRender.drawRoundedRect(
                graphics, closeHit.x(), closeHit.y(), closeHit.w(), closeHit.h(), 4.5f,
                NightColor.argb(Math.round(34f * state.powerHover * panelAlpha), 255, 110, 100)
            );
        }
        int closeCol = NightColor.lerp(
            NightColor.argb(Math.round(170f * panelAlpha), 225, 233, 248),
            NightColor.argb(Math.round(255f * panelAlpha), 255, 145, 138),
            state.powerHover
        );
        NightRender.drawIcon(graphics, LucideIcon.X_CLOSE, closeHit.x() + 4.25f, closeHit.y() + 4.25f, 9.5f, closeCol);
        rightCursorX = closeHit.x() - 7.0f;

        if (config.showSaveButton() && config.onSave() != null) {
            float saveSize = 19.0f;
            float saveX = rightCursorX - saveSize;
            float saveY = 10.5f;
            NightHitRect svHit = new NightHitRect(saveX, saveY, saveSize, saveSize);
            state.saveHitbox = svHit;
            boolean svHov = svHit.contains(lx, ly);
            state.saveHover = NightRender.approachExp(state.saveHover, svHov ? 1.0f : 0.0f, 16.0f, animDt);
            if (svHov && actions != null) {
                actions.pushTooltip("Save", "Save current settings to disk.", lx, ly);
            }
            float saveR = Math.min(5.5f, 5.5f * rScale);
            float confirmBlend = Math.clamp(state.saveConfirmTimer / 1.2f, 0.0f, 1.0f);
            int saveBg = NightColor.lerp(
                NightColor.argb(Math.round((95f + 35f * state.saveHover) * panelAlpha), 18, 22, 31),
                NightColor.multiplyAlpha(accent, 0.34f * panelAlpha),
                confirmBlend
            );
            int saveRim = NightColor.lerp(
                NightColor.argb(Math.round((36f + 34f * state.saveHover) * panelAlpha), 220, 230, 248),
                NightColor.multiplyAlpha(accent, 0.82f * panelAlpha),
                confirmBlend
            );
            NightRender.drawRoundedRect(graphics, saveX, saveY, saveSize, saveSize, saveR, saveBg);
            NightRender.drawRoundedBorder(graphics, saveX, saveY, saveSize, saveSize, saveR, 0.85f, saveRim);
            LucideIcon saveIcon = state.saveConfirmTimer > 0.15f ? LucideIcon.CHECK : LucideIcon.SAVE;
            int saveIconTint = state.saveConfirmTimer > 0.15f
                ? NightColor.multiplyAlpha(accent, panelAlpha)
                : NightColor.argb(Math.round((178f + 65f * state.saveHover) * panelAlpha), 235, 242, 255);
            NightRender.drawIcon(graphics, saveIcon, saveX + 4.5f, saveY + 4.5f, 10.0f, saveIconTint);
            rightCursorX = saveX - 6.0f;
        }

        if (config.searchEnabled()) {
            float searchW = 148.0f;
            float searchH = 19.5f;
            float searchX = rightCursorX - searchW;
            float searchY = 10.25f;

            NightHitRect sHit = new NightHitRect(searchX, searchY, searchW, searchH);
            state.searchHitbox = sHit;
            state.searchHover = NightRender.approachExp(state.searchHover, sHit.contains(lx, ly) ? 1.0f : 0.0f, 16.0f, animDt);
            state.searchFocusAnim = NightRender.approachExp(state.searchFocusAnim, state.searchFocused ? 1.0f : 0.0f, 16.0f, animDt);

            float searchR = Math.min(5.5f, 5.5f * rScale);
            int searchFill = NightColor.lerp(
                NightColor.argb(Math.round(135f * panelAlpha), 18, 22, 31),
                NightColor.argb(Math.round(175f * panelAlpha), 13, 16, 24),
                Math.max(state.searchFocusAnim, state.searchHover * 0.5f)
            );
            int searchBorder = NightColor.lerp(
                NightColor.argb(Math.round(36f * panelAlpha), 220, 230, 248),
                NightColor.multiplyAlpha(accent, (0.86f + 0.14f * state.searchKeyPulse) * panelAlpha),
                state.searchFocusAnim
            );
            NightRender.drawRoundedRect(graphics, searchX, searchY, searchW, searchH, searchR, searchFill);
            NightRender.drawRoundedBorder(graphics, searchX, searchY, searchW, searchH, searchR, 0.85f, searchBorder);

            int searchIconCol = NightColor.lerp(
                NightColor.argb(Math.round(145f * panelAlpha), 215, 225, 244),
                NightColor.multiplyAlpha(accent, panelAlpha),
                Math.max(state.searchFocusAnim * 0.85f, state.searchKeyPulse)
            );
            NightRender.drawIcon(graphics, LucideIcon.SEARCH, searchX + 6.5f, searchY + 5.0f, 9.5f, searchIconCol);

            float textX = searchX + 19.5f;
            float searchFont = 5.5f;
            float searchTextY = searchY + (searchH - searchFont) * 0.5f;
            float rightPad = !state.searchQuery.isEmpty() ? 19.0f : 8.0f;

            if (state.searchQuery.isEmpty() && !state.searchFocused) {
                state.searchCaretX = -1.0f;
                String placeholder = config.searchPrompts().isEmpty() ? "Search..." : config.searchPrompts().get(0);
                SatoshiFont.draw(
                    graphics,
                    SatoshiFont.ellipsize(placeholder, searchW - 26f, searchFont, SatoshiWeight.MEDIUM),
                    textX, searchTextY, searchFont,
                    TextGradient.mist(0.52f * panelAlpha, theme),
                    SatoshiWeight.MEDIUM
                );
            } else {
                String visible = SatoshiFont.trimTailToWidth(state.searchQuery, searchW - 20f - rightPad, searchFont, SatoshiWeight.MEDIUM);
                SatoshiFont.draw(graphics, visible, textX, searchTextY, searchFont, TextGradient.silver(0.98f * panelAlpha, theme), SatoshiWeight.MEDIUM);
                if (state.searchFocused) {
                    float pulse = (float) Math.sin(state.elapsedSeconds * 6.2f) * 0.5f + 0.5f;
                    float targetCx = textX + SatoshiFont.width(visible, searchFont, SatoshiWeight.MEDIUM) + 1.2f;
                    state.searchCaretX = state.searchCaretX < 0f
                        ? targetCx
                        : NightRender.approachExp(state.searchCaretX, targetCx, 28f, animDt);
                    float caretH = 8.2f + state.searchKeyPulse * 1.1f;
                    float caretY = searchY + (searchH - caretH) * 0.5f;
                    float caretAlpha = (0.45f + 0.45f * Math.max(pulse, state.searchKeyPulse)) * panelAlpha;
                    NightRender.drawRoundedRect(graphics, state.searchCaretX, caretY, 1.15f, caretH, 0.55f, NightColor.multiplyAlpha(accent, caretAlpha));
                }
            }

            if (!state.searchQuery.isEmpty()) {
                float cx = searchX + searchW - 13.5f;
                float cy = searchY + 5.25f;
                NightHitRect cHit = new NightHitRect(cx - 3f, searchY + 2f, 15f, 15.5f);
                state.searchClearHitbox = cHit;
                state.searchClearHover = NightRender.approachExp(state.searchClearHover, cHit.contains(lx, ly) ? 1.0f : 0.0f, 16.0f, animDt);
                NightRender.drawIcon(graphics, LucideIcon.X_CLOSE, cx, cy, 8.8f, NightColor.argb(Math.round((155f + 95f * state.searchClearHover) * panelAlpha), 255, 255, 255));
            } else {
                state.searchClearHitbox = NightHitRect.EMPTY;
            }
            rightCursorX = searchX - 6.0f;

            NightCatalog.SearchFilter filter = config.navigationMemory().searchFilter();
            if (state.searchFocused || !state.searchQuery.isEmpty() || filter != NightCatalog.SearchFilter.ALL) {
                String fLbl = filter.label();
                float fW = Math.max(21.0f, SatoshiFont.width(fLbl, 4.8f, SatoshiWeight.SEMIBOLD) + 10.0f);
                float fH = 19.5f;
                float fX = rightCursorX - fW;
                float fY = 10.25f;
                NightHitRect fHit = new NightHitRect(fX, fY, fW, fH);
                state.filterHitbox = fHit;
                boolean fltHov = fHit.contains(lx, ly);
                state.filterHover = NightRender.approachExp(state.filterHover, fltHov ? 1.0f : 0.0f, 16.0f, animDt);
                boolean nonDefault = filter != NightCatalog.SearchFilter.ALL;
                float fr = Math.min(5.5f, 5.5f * rScale);
                NightRender.drawRoundedRect(
                    graphics, fX, fY, fW, fH, fr,
                    nonDefault ? NightColor.multiplyAlpha(accent, 0.26f * panelAlpha) : NightColor.argb(Math.round((115f + 30f * state.filterHover) * panelAlpha), 18, 22, 31)
                );
                NightRender.drawRoundedBorder(
                    graphics, fX, fY, fW, fH, fr, 0.85f,
                    nonDefault ? NightColor.multiplyAlpha(accent, 0.82f * panelAlpha) : NightColor.argb(Math.round(36f * panelAlpha), 220, 230, 248)
                );
                SatoshiFont.drawCentered(
                    graphics, fLbl, fX + fW * 0.5f, fY + (fH - 4.8f) * 0.5f, 4.8f,
                    nonDefault ? TextGradient.accent(0.98f * panelAlpha, accent, theme) : TextGradient.mist(0.88f * panelAlpha, theme),
                    SatoshiWeight.SEMIBOLD
                );
                rightCursorX = fX - 8.0f;
            }
        }

        float titleX = CLIENT_SIDEBAR_W + 54.0f;
        float maxTitleW = Math.max(48.0f, rightCursorX - titleX - 10.0f);
        float titleEndX;
        if (!state.dashboardOpen && state.openDetailCardId != null && activeCategory != null) {
            String catName = activeCategory.title();
            float catW = SatoshiFont.width(catName, 7.6f, SatoshiWeight.MEDIUM);
            NightHitRect crumbHit = new NightHitRect(titleX - 3.0f, 10.5f, catW + 6.0f, 19.0f);
            state.headerBreadcrumbHitbox = crumbHit;
            boolean crumbHov = crumbHit.contains(lx, ly);
            state.headerBreadcrumbHover = NightRender.approachExp(state.headerBreadcrumbHover, crumbHov ? 1.0f : 0.0f, 18.0f, animDt);
            if (state.headerBreadcrumbHover > 0.01f) {
                NightRender.drawRoundedRect(
                    graphics, crumbHit.x(), crumbHit.y(), crumbHit.w(), crumbHit.h(), 4.5f,
                    NightColor.argb(Math.round(22f * state.headerBreadcrumbHover * panelAlpha), 220, 230, 250)
                );
            }
            SatoshiFont.draw(
                graphics, catName,
                titleX, 14.9f, 7.6f,
                TextGradient.lerp(
                    TextGradient.mist(0.72f * panelAlpha, theme),
                    TextGradient.silver(0.98f * panelAlpha, theme),
                    state.headerBreadcrumbHover
                ),
                SatoshiWeight.MEDIUM
            );
            float slashX = titleX + catW + 6.5f;
            SatoshiFont.draw(
                graphics, "/",
                slashX, 15.0f, 7.2f,
                TextGradient.mist(0.42f * panelAlpha, theme),
                SatoshiWeight.MEDIUM
            );
            float cardTitleX = slashX + SatoshiFont.width("/", 7.2f, SatoshiWeight.MEDIUM) + 6.5f;
            String drawnCardTitle = SatoshiFont.ellipsize(headerTitle, Math.max(36.0f, rightCursorX - cardTitleX - 10.0f), 8.2f, SatoshiWeight.SEMIBOLD);
            SatoshiFont.draw(
                graphics, drawnCardTitle,
                cardTitleX, 14.5f, 8.2f,
                TextGradient.pearl(panelAlpha, accent, 0.14f, theme),
                SatoshiWeight.SEMIBOLD
            );
            titleEndX = cardTitleX + SatoshiFont.width(drawnCardTitle, 8.2f, SatoshiWeight.SEMIBOLD);
        } else {
            state.headerBreadcrumbHover = NightRender.approachExp(state.headerBreadcrumbHover, 0.0f, 18.0f, animDt);
            String drawnTitle = SatoshiFont.ellipsize(headerTitle, maxTitleW, 8.2f, SatoshiWeight.SEMIBOLD);
            SatoshiFont.draw(
                graphics, drawnTitle,
                titleX, 14.5f, 8.2f,
                TextGradient.pearl(panelAlpha, accent, 0.14f, theme),
                SatoshiWeight.SEMIBOLD
            );
            titleEndX = titleX + SatoshiFont.width(drawnTitle, 8.2f, SatoshiWeight.SEMIBOLD);
        }

        if (config.draggableWindow()) {
            float dragStart = titleEndX + 8.0f;
            if (rightCursorX > dragStart + 10.0f) {
                state.headerDragRect = new NightHitRect(dragStart, 2.0f, rightCursorX - dragStart, 36.0f);
            } else {
                state.headerDragRect = new NightHitRect(CLIENT_SIDEBAR_W + 52.0f, 0.0f, panelW - CLIENT_SIDEBAR_W - 84.0f, 10.0f);
            }
        }

        if (!searchActive && state.openDetailCardId == null && !state.dashboardOpen && activeCategory != null) {
            renderClientFilterPillBar(
                graphics, state, theme, activeCategory, tabs, activeClientPill,
                panelW, lx, ly, animDt, panelAlpha
            );
        }
    }

    private record ClientPillSpec(
        int code,
        String label,
        NightIcon icon,
        boolean active,
        float relX,
        float w,
        float groupW,
        float icSz,
        float textW
    ) {}

    private static void renderClientFilterPillBar(
        GuiGraphicsExtractor graphics,
        NightScreenState state,
        NightTheme theme,
        NightCategory activeCategory,
        List<NightTab> tabs,
        int activeClientPill,
        float panelW,
        float lx,
        float ly,
        float animDt,
        float panelAlpha
    ) {
        float baseLeftX = contentLeftX(theme);
        float pillY = 45.2f;
        float pillH = 15.5f;
        float pillGap = 4.5f;
        float pillClipRight = panelW - 12.0f;
        float fontSize = 4.95f;
        float iconGap = 3.0f;
        float r = Math.min(4.8f, 4.8f * theme.cornerRadiusScale());
        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();

        int cap = 2 + (tabs.size() > 1 ? tabs.size() : 0);
        List<ClientPillSpec> specs = new ArrayList<>(cap);
        float relCursor = 0.0f;

        relCursor = appendClientPillSpec(
            specs, NightNavigationMemory.CLIENT_PILL_ALL, "All", null,
            activeClientPill == NightNavigationMemory.CLIENT_PILL_ALL,
            relCursor, pillGap, fontSize, iconGap
        );
        boolean pinnedActive = activeClientPill == NightNavigationMemory.CLIENT_PILL_PINNED;
        relCursor = appendClientPillSpec(
            specs, NightNavigationMemory.CLIENT_PILL_PINNED, "Pinned",
            pinnedActive ? LucideIcon.PIN_FILLED : LucideIcon.PIN,
            pinnedActive,
            relCursor, pillGap, fontSize, iconGap
        );
        if (tabs.size() > 1) {
            for (int i = 0; i < tabs.size(); i++) {
                NightTab tab = tabs.get(i);
                relCursor = appendClientPillSpec(
                    specs, i, tab.title(), tab.icon(),
                    activeClientPill == i,
                    relCursor, pillGap, fontSize, iconGap
                );
            }
        }

        float targetRelX = 0.0f;
        float targetW = specs.isEmpty() ? 20.0f : specs.get(0).w();
        for (ClientPillSpec sp : specs) {
            if (sp.active()) {
                targetRelX = sp.relX();
                targetW = sp.w();
                break;
            }
        }

        String catKey = activeCategory.id();
        if (!catKey.equals(state.clientPillIndicatorCatId) || state.clientPillIndicatorX < 0.0f || state.clientPillIndicatorW <= 0.0f) {
            state.clientPillIndicatorCatId = catKey;
            state.clientPillIndicatorX = targetRelX;
            state.clientPillIndicatorW = targetW;
        } else {
            state.clientPillIndicatorX = NightRender.approachExp(state.clientPillIndicatorX, targetRelX, 19.0f, animDt);
            state.clientPillIndicatorW = NightRender.approachExp(state.clientPillIndicatorW, targetW, 19.0f, animDt);
        }
        state.clientPillPressAnim = NightRender.approachExp(state.clientPillPressAnim, 0.0f, 14.0f, animDt);

        float deltaX = targetRelX - state.clientPillIndicatorX;
        float travel = Math.abs(deltaX);
        float stretch = Math.min(4.0f, travel * 0.22f);
        float pressPadX = state.clientPillPressAnim * 0.7f;
        float squishY = Math.min(0.65f, travel * 0.02f + state.clientPillPressAnim * 0.45f);
        float indX = baseLeftX + state.clientPillIndicatorX - (deltaX < 0f ? stretch : 0f) - pressPadX;
        float indW = state.clientPillIndicatorW + stretch + pressPadX * 2.0f;
        float indY = pillY + squishY * 0.5f;
        float indH = pillH - squishY;

        NightRender.enableScissor(graphics, (int) CLIENT_SIDEBAR_W + 6, 41, (int) pillClipRight, 64);

        for (ClientPillSpec sp : specs) {
            float px = baseLeftX + sp.relX();
            if (px >= pillClipRight - 4.0f) {
                continue;
            }
            NightHitRect hit = new NightHitRect(px, pillY, sp.w(), pillH);
            state.clientPillHitboxes.add(new NightScreenState.IndexedRect(sp.code(), hit));
            boolean hovered = lx < pillClipRight && hit.contains(lx, ly);

            float overlapStart = Math.max(px, indX);
            float overlapEnd = Math.min(px + sp.w(), indX + indW);
            float cover = Math.clamp((overlapEnd - overlapStart) / Math.max(1.0f, sp.w()), 0.0f, 1.0f);
            float bgVis = 1.0f - cover * 0.85f;
            if (bgVis > 0.03f) {
                int bg = NightColor.argb(Math.round((125f + 42f * (hovered ? 1f : 0f)) * bgVis * panelAlpha), 22, 26, 36);
                int rim = NightColor.argb(Math.round((34f + 34f * (hovered ? 1f : 0f)) * bgVis * panelAlpha), 220, 230, 248);
                NightRender.drawRoundedRect(graphics, px, pillY, sp.w(), pillH, r, bg);
                NightRender.drawRoundedBorder(graphics, px, pillY, sp.w(), pillH, r, 0.8f, rim);
            }
        }

        if (!specs.isEmpty() && indX < pillClipRight) {
            int pillLeft = NightColor.multiplyAlpha(accent, 0.96f * panelAlpha);
            int pillRight = NightColor.multiplyAlpha(NightColor.lerp(accent, secondary, 0.22f), 0.94f * panelAlpha);
            NightRender.drawRoundedShadow(
                graphics, indX, indY + 0.6f, indW, indH, r, 3.8f,
                NightColor.multiplyAlpha(accent, (0.22f + 0.10f * state.clientPillPressAnim) * panelAlpha)
            );
            NightRender.drawRoundedHorizontalGradient(graphics, indX, indY, indW, indH, r, pillLeft, pillRight);
        }

        for (ClientPillSpec sp : specs) {
            float px = baseLeftX + sp.relX();
            if (px >= pillClipRight - 4.0f) {
                continue;
            }
            NightHitRect hit = new NightHitRect(px, pillY, sp.w(), pillH);
            boolean hovered = lx < pillClipRight && hit.contains(lx, ly);

            float overlapStart = Math.max(px, indX);
            float overlapEnd = Math.min(px + sp.w(), indX + indW);
            float cover = Math.clamp((overlapEnd - overlapStart) / Math.max(1.0f, sp.w()), 0.0f, 1.0f);

            float startX = px + (sp.w() - sp.groupW()) * 0.5f;
            if (sp.icon() != null) {
                int icCol = sp.icon().isItemIcon()
                    ? NightColor.argb(Math.round(255f * panelAlpha), 255, 255, 255)
                    : NightColor.lerp(
                        NightColor.argb(Math.round((175f + 55f * (hovered ? 1f : 0f)) * panelAlpha), 225, 233, 248),
                        NightColor.argb(Math.round(255f * panelAlpha), 255, 255, 255),
                        cover
                    );
                NightRender.drawIcon(graphics, sp.icon(), startX, pillY + (pillH - sp.icSz()) * 0.5f, sp.icSz(), icCol);
                startX += sp.icSz() + iconGap;
            }

            SatoshiWeight weight = cover > 0.5f ? SatoshiWeight.SEMIBOLD : SatoshiWeight.MEDIUM;
            float actualTextW = SatoshiFont.width(sp.label(), fontSize, weight);
            float textDrawX = startX + (sp.textW() - actualTextW) * 0.5f;
            TextGradient baseGrad = hovered
                ? TextGradient.silver(0.96f * panelAlpha, theme)
                : TextGradient.mist(0.84f * panelAlpha, theme);
            TextGradient textGrad = TextGradient.lerp(
                baseGrad,
                TextGradient.solid(NightColor.argb(Math.round(255f * panelAlpha), 255, 255, 255)),
                cover
            );
            SatoshiFont.draw(
                graphics, sp.label(),
                textDrawX, pillY + (pillH - fontSize * 1.04f) * 0.5f, fontSize,
                textGrad, weight
            );
        }

        NightRender.disableScissor(graphics);
    }

    private static float appendClientPillSpec(
        List<ClientPillSpec> out,
        int code,
        String label,
        NightIcon icon,
        boolean active,
        float relX,
        float pillGap,
        float fontSize,
        float iconGap
    ) {
        float textW = SatoshiFont.width(label, fontSize, SatoshiWeight.SEMIBOLD);
        float icSz = icon != null ? (icon.isItemIcon() ? 8.6f : 7.6f) : 0.0f;
        float groupW = (icon != null ? (icSz + iconGap) : 0.0f) + textW;
        float w = icon != null
            ? (groupW + 10.0f)
            : Math.max(18.5f, groupW + 10.6f);
        out.add(new ClientPillSpec(code, label, icon, active, relX, w, groupW, icSz, textW));
        return relX + w + pillGap;
    }

    static void renderHeader(
        GuiGraphicsExtractor graphics,
        Minecraft minecraft,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        List<NightTab> tabs,
        int selectedTabIndex,
        float panelW,
        float lx,
        float ly,
        float animDt,
        float panelAlpha
    ) {
        NightTheme theme = config.theme();
        float rScale = theme.cornerRadiusScale();
        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();

        float rightCursorX = panelW - 14.0f;

        NightDashboardProvider dashboard = config.dashboard();
        if (dashboard != null) {
            float avatarCx = rightCursorX - 12.0f;
            float avatarCy = 24.0f;
            float avatarR = 10.5f;
            NightHitRect avHit = new NightHitRect(avatarCx - 13f, avatarCy - 13f, 26f, 26f);
            state.avatarHitbox = avHit;
            boolean avHovered = avHit.contains(lx, ly);
            state.avatarHover = NightRender.approachExp(state.avatarHover, (avHovered || state.dashboardOpen) ? 1.0f : 0.0f, 16.0f, animDt);

            if (avHovered && actions != null) {
                actions.pushTooltip("Overview", "View your coordinates, session progress, and active mods.", lx, ly);
            }

            Identifier skinTex = dashboard.avatarSkin(minecraft);
            if (skinTex == null) {
                skinTex = resolveDefaultPlayerSkin(minecraft);
            }
            float drawR = avatarR + 0.8f * state.avatarHover;
            NightRender.drawRoundedShadow(graphics, avatarCx - drawR, avatarCy - drawR + 1f, drawR * 2f, drawR * 2f, drawR, 4.5f, NightColor.argb(Math.round(88f * panelAlpha), 0, 0, 0));
            NightRender.drawCircularPlayerAvatar(graphics, skinTex, avatarCx, avatarCy, drawR, NightColor.argb(Math.round(255f * panelAlpha), 255, 255, 255));

            int ringColor = NightColor.lerp(
                NightColor.argb(Math.round(90f * panelAlpha), 230, 238, 252),
                NightColor.multiplyAlpha(accent, panelAlpha),
                Math.max(state.avatarHover * 0.85f, state.dashboardProgress)
            );
            NightRender.drawRoundedBorder(graphics, avatarCx - drawR, avatarCy - drawR, drawR * 2f, drawR * 2f, drawR, 1.25f, ringColor);

            int dotColor = dashboard.hasActiveStatus() ? accent : 0xFF8C94A0;
            float dotX = avatarCx + drawR - 3.6f;
            float dotY = avatarCy + drawR - 3.6f;
            NightRender.drawRoundedRect(graphics, dotX - 0.8f, dotY - 0.8f, 5.2f, 5.2f, 2.6f, NightColor.argb(Math.round(230f * panelAlpha), 14, 16, 22));
            NightRender.drawRoundedRect(graphics, dotX, dotY, 3.6f, 3.6f, 1.8f, NightColor.multiplyAlpha(dotColor, panelAlpha));

            rightCursorX = avatarCx - 17.0f;
        }

        if (config.hudManager() != null && !config.hudManager().isEmpty()) {
            String hudLabel = "HUD";
            float hudFont = 4.9f;
            float hudTextW = SatoshiFont.width(hudLabel, hudFont, SatoshiWeight.SEMIBOLD);
            float hudGroupW = 9.0f + 3.0f + hudTextW;
            float btnW = hudGroupW + 10.5f;
            float btnH = 20.0f;
            float bx = rightCursorX - btnW;
            float by = 14.0f;
            NightHitRect hHit = new NightHitRect(bx, by, btnW, btnH);
            state.hudEditorHitbox = hHit;
            boolean hudHov = hHit.contains(lx, ly);
            state.hudEditorHover = NightRender.approachExp(state.hudEditorHover, hudHov ? 1.0f : 0.0f, 16.0f, animDt);

            if (hudHov && actions != null) {
                actions.pushTooltip("Edit HUD", "Move, resize, and adjust opacity of on-screen widgets.", lx, ly);
            }

            float br = Math.min(8f, 8f * rScale);
            int hudBg = NightColor.lerp(
                NightColor.argb(Math.round(108f * panelAlpha), 14, 17, 24),
                NightColor.multiplyAlpha(accent, 0.24f * panelAlpha),
                state.hudEditorHover * 0.7f
            );
            int hudRim = NightColor.lerp(
                NightColor.argb(Math.round(42f * panelAlpha), 220, 230, 248),
                NightColor.multiplyAlpha(accent, 0.78f * panelAlpha),
                state.hudEditorHover
            );
            NightRender.drawRoundedRect(graphics, bx, by, btnW, btnH, br, hudBg);
            NightRender.drawRoundedBorder(graphics, bx, by, btnW, btnH, br, 0.9f, hudRim);

            int glyphCol = NightColor.lerp(
                NightColor.argb(Math.round(205f * panelAlpha), 235, 242, 255),
                NightColor.multiplyAlpha(accent, panelAlpha),
                state.hudEditorHover
            );
            float hudStartX = bx + (btnW - hudGroupW) * 0.5f;
            drawHudLayoutGlyph(graphics, hudStartX, by + (btnH - 9.0f) * 0.5f, 9.0f, glyphCol);
            SatoshiFont.draw(
                graphics, hudLabel,
                hudStartX + 12.0f, by + (btnH - hudFont * 1.04f) * 0.5f, hudFont,
                state.hudEditorHover > 0.35f
                    ? TextGradient.pearl(panelAlpha, accent, 0.32f, theme)
                    : TextGradient.silver(0.92f * panelAlpha, theme),
                SatoshiWeight.SEMIBOLD
            );
            rightCursorX = bx - 6.0f;
        }

        if (config.showSaveButton() && config.onSave() != null) {
            float saveSize = 20.0f;
            float saveX = rightCursorX - saveSize;
            float saveY = 14.0f;
            NightHitRect svHit = new NightHitRect(saveX, saveY, saveSize, saveSize);
            state.saveHitbox = svHit;
            boolean svHov = svHit.contains(lx, ly);
            state.saveHover = NightRender.approachExp(state.saveHover, svHov ? 1.0f : 0.0f, 16.0f, animDt);

            if (svHov && actions != null) {
                actions.pushTooltip("Save", "Save current settings to disk.", lx, ly);
            }

            float saveR = Math.min(7.5f, 7.5f * rScale);
            float confirmBlend = Math.clamp(state.saveConfirmTimer / 1.2f, 0.0f, 1.0f);
            int saveBg = NightColor.lerp(
                NightColor.argb(Math.round((108f + 32f * state.saveHover) * panelAlpha), 14, 17, 24),
                NightColor.multiplyAlpha(accent, 0.35f * panelAlpha),
                confirmBlend
            );
            int saveRim = NightColor.lerp(
                NightColor.argb(Math.round((42f + 38f * state.saveHover) * panelAlpha), 220, 230, 248),
                NightColor.multiplyAlpha(accent, 0.82f * panelAlpha),
                confirmBlend
            );
            NightRender.drawRoundedRect(graphics, saveX, saveY, saveSize, saveSize, saveR, saveBg);
            NightRender.drawRoundedBorder(graphics, saveX, saveY, saveSize, saveSize, saveR, 0.9f, saveRim);
            LucideIcon saveIcon = state.saveConfirmTimer > 0.15f ? LucideIcon.CHECK : LucideIcon.SAVE;
            int saveIconTint = state.saveConfirmTimer > 0.15f
                ? NightColor.multiplyAlpha(accent, panelAlpha)
                : NightColor.argb(Math.round((190f + 60f * state.saveHover) * panelAlpha), 235, 242, 255);
            NightRender.drawIcon(graphics, saveIcon, saveX + 4.75f, saveY + 4.75f, 10.5f, saveIconTint);
            rightCursorX = saveX - 6.0f;
        }

        if (config.searchEnabled()) {
            NightCatalog.SearchFilter filter = config.navigationMemory().searchFilter();
            String fLbl = filter.label();
            float fW = Math.max(21.0f, SatoshiFont.width(fLbl, 4.9f, SatoshiWeight.SEMIBOLD) + 10.0f);
            float fH = 20.0f;
            float fX = rightCursorX - fW;
            float fY = 14.0f;
            NightHitRect fHit = new NightHitRect(fX, fY, fW, fH);
            state.filterHitbox = fHit;
            boolean fHov = fHit.contains(lx, ly);
            state.filterHover = NightRender.approachExp(state.filterHover, fHov ? 1.0f : 0.0f, 16.0f, animDt);
            if (fHov && actions != null) {
                actions.pushTooltip("Filter", "Cycle between All, Enabled, Pinned, and Bound cards.", lx, ly);
            }

            boolean nonDefaultFilter = filter != NightCatalog.SearchFilter.ALL;
            float fr = Math.min(8f, 8f * rScale);
            int fBg = nonDefaultFilter
                ? NightColor.multiplyAlpha(accent, 0.26f * panelAlpha)
                : NightColor.argb(Math.round((108f + 26f * state.filterHover) * panelAlpha), 14, 17, 24);
            int fRim = nonDefaultFilter
                ? NightColor.multiplyAlpha(accent, 0.80f * panelAlpha)
                : NightColor.argb(Math.round((40f + 30f * state.filterHover) * panelAlpha), 220, 230, 248);
            NightRender.drawRoundedRect(graphics, fX, fY, fW, fH, fr, fBg);
            NightRender.drawRoundedBorder(graphics, fX, fY, fW, fH, fr, 0.85f, fRim);
            SatoshiFont.drawCentered(
                graphics, fLbl, fX + fW * 0.5f, fY + (fH - 4.9f) * 0.5f, 4.9f,
                nonDefaultFilter ? TextGradient.accent(0.98f * panelAlpha, accent, theme) : TextGradient.mist(0.88f * panelAlpha, theme),
                SatoshiWeight.SEMIBOLD
            );
            rightCursorX = fX - 6.0f;

            float searchW = 132.0f;
            float searchX = rightCursorX - searchW;
            float searchY = 14.0f;
            float searchH = 20.0f;

            NightHitRect sHit = new NightHitRect(searchX, searchY, searchW, searchH);
            state.searchHitbox = sHit;
            state.searchHover = NightRender.approachExp(state.searchHover, sHit.contains(lx, ly) ? 1.0f : 0.0f, 16.0f, animDt);
            state.searchFocusAnim = NightRender.approachExp(state.searchFocusAnim, state.searchFocused ? 1.0f : 0.0f, 16.0f, animDt);

            float searchRadius = Math.min(10f, 10f * rScale);
            int searchFill = NightColor.lerp(
                NightColor.argb(Math.round(112f * panelAlpha), 13, 16, 23),
                NightColor.argb(Math.round(156f * panelAlpha), 9, 11, 16),
                Math.max(state.searchFocusAnim, state.searchHover * 0.5f)
            );
            int searchBorder = NightColor.lerp(
                NightColor.argb(Math.round(40f * panelAlpha), 220, 230, 248),
                NightColor.multiplyAlpha(accent, (0.86f + 0.14f * state.searchKeyPulse) * panelAlpha),
                state.searchFocusAnim
            );
            NightRender.drawRoundedRect(graphics, searchX, searchY, searchW, searchH, searchRadius, searchFill);
            NightRender.drawRoundedBorder(graphics, searchX, searchY, searchW, searchH, searchRadius, 0.9f, searchBorder);

            int searchIconColor = NightColor.lerp(
                NightColor.argb(Math.round(150f * panelAlpha), 220, 230, 248),
                NightColor.multiplyAlpha(accent, panelAlpha),
                Math.max(state.searchFocusAnim * 0.85f, state.searchKeyPulse)
            );
            NightRender.drawIcon(graphics, LucideIcon.SEARCH, searchX + 7f, searchY + 5f, 10f, searchIconColor);

            float textX = searchX + 20.5f;
            float searchFontSize = 5.8f;
            float searchTextY = searchY + (searchH - searchFontSize) * 0.5f;
            float rightPad = !state.searchQuery.isEmpty() ? 20.0f : 8.0f;

            if (state.searchQuery.isEmpty() && !state.searchFocused) {
                state.searchCaretX = -1.0f;
                String placeholder = config.searchPrompts().isEmpty() ? "Search..." : config.searchPrompts().get(0);
                SatoshiFont.draw(
                    graphics,
                    SatoshiFont.ellipsize(placeholder, searchW - 28f, searchFontSize, SatoshiWeight.MEDIUM),
                    textX,
                    searchTextY,
                    searchFontSize,
                    TextGradient.mist(0.56f * panelAlpha, theme),
                    SatoshiWeight.MEDIUM
                );
            } else {
                String visible = SatoshiFont.trimTailToWidth(state.searchQuery, searchW - 21f - rightPad, searchFontSize, SatoshiWeight.MEDIUM);
                SatoshiFont.draw(graphics, visible, textX, searchTextY, searchFontSize, TextGradient.accent(0.98f * panelAlpha, accent, theme), SatoshiWeight.MEDIUM);
                if (state.searchFocused) {
                    float pulse = (float) Math.sin(state.elapsedSeconds * 6.2f) * 0.5f + 0.5f;
                    float targetCx = textX + SatoshiFont.width(visible, searchFontSize, SatoshiWeight.MEDIUM) + 1.3f;
                    state.searchCaretX = state.searchCaretX < 0f
                        ? targetCx
                        : NightRender.approachExp(state.searchCaretX, targetCx, 28f, animDt);
                    float caretH = 8.4f + state.searchKeyPulse * 1.2f;
                    float caretY = searchY + (searchH - caretH) * 0.5f;
                    float caretAlpha = (0.45f + 0.45f * Math.max(pulse, state.searchKeyPulse)) * panelAlpha;
                    NightRender.drawRoundedRect(graphics, state.searchCaretX, caretY, 1.2f, caretH, 0.6f, NightColor.multiplyAlpha(accent, caretAlpha));
                }
            }

            if (!state.searchQuery.isEmpty()) {
                float cx = searchX + searchW - 14.0f;
                float cy = searchY + 5.5f;
                NightHitRect cHit = new NightHitRect(cx - 3f, searchY + 2f, 15f, 16f);
                state.searchClearHitbox = cHit;
                state.searchClearHover = NightRender.approachExp(state.searchClearHover, cHit.contains(lx, ly) ? 1.0f : 0.0f, 16.0f, animDt);
                NightRender.drawIcon(graphics, LucideIcon.X_CLOSE, cx, cy, 9f, NightColor.argb(Math.round((155f + 95f * state.searchClearHover) * panelAlpha), 255, 255, 255));
            } else {
                state.searchClearHitbox = NightHitRect.EMPTY;
            }
            rightCursorX = searchX - 10.0f;
        }

        float tabClipRight = Math.max(80.0f, rightCursorX);
        float tabCursorX = 60.0f;
        float tabY = 20.5f;
        float tabFontSize = 7.3f;
        float targetUnderX = tabCursorX;
        float targetUnderW = 30.0f;

        boolean searchActive = !state.searchQuery.isBlank() || config.navigationMemory().searchFilter() != NightCatalog.SearchFilter.ALL;
        NightRender.enableScissor(graphics, 54, 8, (int) tabClipRight, 40);
        for (int i = 0; i < tabs.size(); i++) {
            NightTab tab = tabs.get(i);
            SatoshiWeight weight = tab.animActive > 0.5f ? SatoshiWeight.SEMIBOLD : SatoshiWeight.MEDIUM;
            float textW = SatoshiFont.width(tab.title(), tabFontSize, weight);
            NightHitRect hit = new NightHitRect(tabCursorX - 4f, tabY - 5f, textW + 8f, 18f);
            if (tabCursorX < tabClipRight) {
                state.subtabHitboxes.add(new NightScreenState.IndexedRect(i, hit));
            }

            boolean hovered = lx < tabClipRight && hit.contains(lx, ly);
            boolean active = i == selectedTabIndex && !searchActive && state.openDetailCardId == null && !state.dashboardOpen;
            tab.animHover = NightRender.approachExp(tab.animHover, hovered ? 1.0f : 0.0f, 16.0f, animDt);
            tab.animActive = NightRender.approachExp(tab.animActive, active ? 1.0f : 0.0f, 16.0f, animDt);

            if (i == selectedTabIndex) {
                targetUnderX = tabCursorX;
                targetUnderW = textW;
            }

            float blend = Math.max(tab.animActive, tab.animHover * 0.65f);
            TextGradient grad = TextGradient.lerp(
                TextGradient.mist(0.60f * panelAlpha, theme),
                TextGradient.pearl(panelAlpha, accent, 0.34f, theme),
                blend
            );
            SatoshiFont.draw(graphics, tab.title(), tabCursorX, tabY, tabFontSize, grad, weight);
            tabCursorX += textW + 17.0f;
        }

        state.subtabUnderlineX = state.subtabUnderlineX < 0f
            ? targetUnderX
            : NightRender.approachExp(state.subtabUnderlineX, targetUnderX, 18f, animDt);
        state.subtabUnderlineW = NightRender.approachExp(state.subtabUnderlineW, targetUnderW, 18f, animDt);

        if (!tabs.isEmpty() && !searchActive && state.openDetailCardId == null && !state.dashboardOpen) {
            NightRender.drawRoundedHorizontalGradient(
                graphics,
                state.subtabUnderlineX,
                tabY + tabFontSize + 3.2f,
                state.subtabUnderlineW,
                1.7f,
                0.85f,
                NightColor.multiplyAlpha(accent, 0.94f * panelAlpha),
                NightColor.multiplyAlpha(secondary, 0.84f * panelAlpha)
            );
        }
        NightRender.disableScissor(graphics);

        if (config.draggableWindow()) {
            float dragStart = Math.min(tabCursorX + 4.0f, tabClipRight);
            if (tabClipRight > dragStart + 8.0f) {
                state.headerDragRect = new NightHitRect(dragStart, 4.0f, tabClipRight - dragStart, 36.0f);
            } else {
                state.headerDragRect = new NightHitRect(52.0f, 0.0f, panelW - 60.0f, 12.0f);
            }
        }
    }

    private static void drawHudLayoutGlyph(GuiGraphicsExtractor graphics, float x, float y, float size, int color) {
        int soft = NightColor.multiplyAlpha(color, 0.42f);
        NightRender.drawRoundedBorder(graphics, x, y, size, size, 2.2f, 0.85f, color);
        NightRender.drawRoundedRect(graphics, x + 1.5f, y + 1.5f, size * 0.42f, 2.0f, 0.8f, color);
        NightRender.drawRoundedRect(graphics, x + size - 3.3f, y + 1.5f, 1.8f, size * 0.44f, 0.8f, soft);
        NightRender.drawRoundedRect(graphics, x + 1.5f, y + size - 3.2f, size * 0.52f, 1.7f, 0.8f, soft);
    }

    static void renderRipples(GuiGraphicsExtractor graphics, NightScreenState state, float dt, float panelAlpha) {
        Iterator<NightScreenState.Ripple> iter = state.ripples.iterator();
        while (iter.hasNext()) {
            NightScreenState.Ripple r = iter.next();
            r.progress += dt * 3.4f;
            if (r.progress >= 1.0f) {
                iter.remove();
                continue;
            }
            float eased = NightRender.easeOutCubic(r.progress);
            float rad = 4.0f + (r.maxRadius - 4.0f) * eased;
            float fade = (1.0f - eased) * panelAlpha;
            NightRender.drawRoundedBorder(graphics, r.x - rad, r.y - rad, rad * 2f, rad * 2f, rad, 1.1f, NightColor.multiplyAlpha(r.color, 0.55f * fade));
        }
    }

    static void renderTooltip(GuiGraphicsExtractor graphics, NightUiConfig config, NightScreenState state, float panelW, float panelH, float panelAlpha) {
        if (!config.theme().tooltipsEnabled() || state.tooltipAnim <= 0.02f || state.tooltipBody.isEmpty()) {
            return;
        }
        NightTheme theme = config.theme();
        float a = state.tooltipAnim * panelAlpha;
        float padX = 6.5f;
        float padY = 5.0f;
        float maxW = 190.0f;
        List<String> lines = SatoshiFont.wrapLines(state.tooltipBody, maxW - padX * 2.0f, 4.6f, SatoshiWeight.MEDIUM);
        if (lines.isEmpty()) return;

        float contentW = 20.0f;
        boolean hasTitle = !state.tooltipTitle.isEmpty();
        if (hasTitle) {
            contentW = Math.max(contentW, SatoshiFont.width(state.tooltipTitle, 5.2f, SatoshiWeight.SEMIBOLD));
        }
        for (String line : lines) {
            contentW = Math.max(contentW, SatoshiFont.width(line, 4.6f, SatoshiWeight.MEDIUM));
        }
        float lineStep = 6.0f;
        float boxW = contentW + padX * 2.0f;
        float boxH = padY * 2.0f + (hasTitle ? 8.2f : 0.0f) + (lines.size() - 1) * lineStep + 4.8f;
        float bx = Math.clamp(state.tooltipAnchorX + 8.0f, 8.0f, panelW - boxW - 8.0f);
        float by = Math.clamp(state.tooltipAnchorY + 10.0f, 8.0f, panelH - boxH - 8.0f);
        float r = Math.min(7.0f, 7.0f * theme.cornerRadiusScale());

        NightRender.drawRoundedShadow(graphics, bx, by + 1f, boxW, boxH, r, 6f, NightColor.argb(Math.round(115f * a), 0, 0, 0));
        NightRender.drawGlassCard(
            graphics, bx, by, boxW, boxH, r,
            theme.windowTopColor(Math.clamp(Math.round(254f * a), 0, 255)),
            theme.windowBottomColor(Math.clamp(Math.round(255f * a), 0, 255)),
            NightColor.multiplyAlpha(theme.accentColor(), 0.72f * a),
            NightColor.argb(Math.round(30f * a), 220, 230, 248)
        );
        float ty = by + padY;
        if (hasTitle) {
            SatoshiFont.draw(graphics, state.tooltipTitle, bx + padX, ty, 5.2f, TextGradient.pearl(a, theme.accentColor(), 0.28f, theme), SatoshiWeight.SEMIBOLD);
            ty += 8.2f;
        }
        for (String line : lines) {
            SatoshiFont.draw(graphics, line, bx + padX, ty, 4.6f, TextGradient.mist(0.92f * a, theme), SatoshiWeight.MEDIUM);
            ty += lineStep;
        }
    }

    static void renderToast(GuiGraphicsExtractor graphics, NightUiConfig config, NightScreenState state, float panelW, float panelH, float panelAlpha) {
        if (state.toastAnim <= 0.01f || state.toastText.isEmpty()) {
            return;
        }
        NightTheme theme = config.theme();
        float a = state.toastAnim * panelAlpha;
        int accent = theme.accentColor();
        float toastFontSize = 5.5f;
        float fullW = SatoshiFont.width(state.toastText, toastFontSize, SatoshiWeight.MEDIUM);
        float boxW = fullW + 24.0f;
        float boxH = 18.5f;
        float leftLead = theme.layoutStyle() == NightLayoutStyle.CLIENT ? CLIENT_SIDEBAR_W : 45.0f;
        float bx = (panelW + leftLead - boxW) * 0.5f;
        float by = panelH - 27.0f + (1.0f - NightRender.easeOutCubic(state.toastAnim)) * 7.0f;
        float r = Math.min(9.25f, 9.25f * theme.cornerRadiusScale());

        NightRender.drawRoundedShadow(graphics, bx, by + 1f, boxW, boxH, r, 6f, NightColor.argb(Math.round(105f * a), 0, 0, 0));
        NightRender.drawGlassCard(
            graphics, bx, by, boxW, boxH, r,
            theme.windowTopColor(Math.clamp(Math.round(240f * a), 0, 252)),
            theme.windowBottomColor(Math.clamp(Math.round(248f * a), 0, 254)),
            NightColor.argb(Math.round(76f * a), 225, 234, 252),
            NightColor.argb(Math.round(30f * a), 200, 212, 236)
        );
        NightRender.drawIcon(graphics, LucideIcon.CHECK, bx + 6.5f, by + (boxH - 9.2f) * 0.5f, 9.2f, NightColor.multiplyAlpha(accent, a));
        SatoshiFont.draw(
            graphics, state.toastText,
            bx + 18.2f, by + (boxH - toastFontSize) * 0.5f,
            toastFontSize,
            TextGradient.pearl(0.98f * a, accent, 0.25f, theme),
            SatoshiWeight.MEDIUM
        );
    }

    static Identifier resolveDefaultPlayerSkin(Minecraft minecraft) {
        if (minecraft.player != null) {
            return minecraft.player.getSkin().body().texturePath();
        }
        return DefaultPlayerSkin.get(minecraft.getUser().getProfileId()).body().texturePath();
    }
}
