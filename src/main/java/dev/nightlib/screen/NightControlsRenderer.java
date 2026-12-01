// src/main/java/dev/nightlib/screen/NightControlsRenderer.java
package dev.nightlib.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.bind.BindMode;
import dev.nightlib.bind.NightInputBind;
import dev.nightlib.bind.NightKeybindProvider;
import dev.nightlib.model.NightControl;
import dev.nightlib.model.NightHitRect;
import dev.nightlib.model.NightScreenActions;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

final class NightControlsRenderer {
    private NightControlsRenderer() {
    }

    static float measureCellHeight(NightControl control) {
        boolean hasDesc = !control.description().isEmpty();
        return switch (control) {
            case NightControl.Separator ignored -> 20.0f;
            case NightControl.Custom c -> c.preferredHeight();
            case NightControl.Text ignored -> 38.0f;
            case NightControl.RangeSlider ignored -> hasDesc ? 36.0f : 31.0f;
            case NightControl.Slider ignored -> hasDesc ? 35.0f : 30.0f;
            default -> hasDesc ? 32.0f : 26.5f;
        };
    }

    static void renderControlCell(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        NightControl control,
        float x, float y, float w, float h, float radius,
        float lx, float ly, float animDt, float dt, float alpha,
        boolean interactive
    ) {
        if (control instanceof NightControl.Separator sep) {
            renderSeparator(graphics, config.theme(), sep, x, y, w, h, alpha);
            return;
        }

        NightHitRect hit = new NightHitRect(x, y, w, h);
        boolean hov = interactive && hit.contains(lx, ly);
        control.animHover = NightRender.approachExp(control.animHover, hov ? 1.0f : 0.0f, 16.0f, animDt);
        control.animHighlight = NightRender.approachExp(control.animHighlight, 0.0f, 3.2f, dt);

        if (hov && !control.tooltip().isEmpty()) {
            actions.pushTooltip(control.label(), control.tooltip(), lx, ly);
        }

        float activeAmt = switch (control) {
            case NightControl.Toggle t -> t.animToggle * 0.65f;
            case NightControl.Slider s -> s.animFocus * 0.45f;
            case NightControl.RangeSlider r -> r.animFocus * 0.45f;
            case NightControl.Text tx -> tx.animFocus * 0.65f;
            case NightControl.Action ac -> ac.animBtnHover * 0.45f;
            default -> control.animHover * 0.35f;
        };
        activeAmt = Math.max(activeAmt, control.animHighlight * 0.95f);

        NightRender.drawThemedGlassCard(
            graphics, x, y, w, h, radius,
            31f + 11f * control.animHover + 18f * control.animHighlight,
            18f + 7f * control.animHover,
            46f + 22f * control.animHover + 32f * control.animHighlight,
            20f + 10f * control.animHover,
            alpha, activeAmt, Math.max(control.animHover, control.animHighlight), config.theme()
        );

        renderInlineControlRow(graphics, config, state, actions, control, x, y, w, h, lx, ly, animDt, dt, alpha, interactive, false);
    }

    static void renderInlineControlRow(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        NightControl row,
        float x, float y, float w, float h,
        float lx, float ly, float animDt, float dt, float alpha,
        boolean interactive, boolean compact
    ) {
        NightTheme theme = config.theme();
        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();
        float rScale = theme.cornerRadiusScale();
        NightHitRect hit = new NightHitRect(x, y, w, h);
        boolean hov = interactive && hit.contains(lx, ly);

        switch (row) {
            case NightControl.Toggle t -> {
                t.animToggle = NightRender.approachExp(t.animToggle, t.get() ? 1.0f : 0.0f, 16.0f, animDt);
                t.animHover = NightRender.approachExp(t.animHover, hov ? 1.0f : 0.0f, 16.0f, animDt);
                if (interactive) state.toggleHits.add(new NightScreenState.ToggleHit(t, hit));

                if (compact) {
                    float iconSz = 10.0f;
                    int iconTint = NightColor.lerp(
                        NightColor.argb(Math.round(195f * alpha), 255, 255, 255),
                        NightColor.multiplyAlpha(accent, alpha),
                        Math.max(t.animToggle, t.animHover * 0.5f)
                    );
                    NightRender.drawIcon(graphics, t.icon(), x + 12f, y + (h - iconSz) * 0.5f, iconSz, iconTint);
                    SatoshiFont.draw(
                        graphics, t.label(), x + 26f, y + (h - 5.8f) * 0.5f, 5.8f,
                        TextGradient.lerp(TextGradient.silver(0.92f * alpha, theme), TextGradient.pearl(alpha, accent, 0.30f, theme), Math.max(t.animToggle, t.animHover)),
                        SatoshiWeight.MEDIUM
                    );
                    NightRender.drawSwitch(graphics, x + w - 35f, y + (h - 12.5f) * 0.5f, 23f, 12.5f, t.animToggle, t.animHover, alpha, theme);
                } else {
                    NightRender.drawIconBadge(graphics, t.icon(), x + 8.5f, y + (h - 17.5f) * 0.5f, 17.5f, Math.max(t.animToggle, t.animHover * 0.55f), alpha, theme);
                    float textLeft = x + 31.0f;
                    float maxDescW = Math.max(85f, w - 70f);
                    drawLabelAndDescCentered(
                        graphics, t.label(), t.description(),
                        textLeft, y, h, maxDescW, 5.55f, 4.25f, 5.4f,
                        TextGradient.lerp(TextGradient.silver(0.95f * alpha, theme), TextGradient.pearl(alpha, accent, 0.32f, theme), Math.max(t.animToggle, t.animHover)),
                        alpha, theme
                    );
                    NightRender.drawSwitch(graphics, x + w - 31.5f, y + (h - 12f) * 0.5f, 22f, 12f, t.animToggle, t.animHover, alpha, theme);
                }
            }

            case NightControl.Slider s -> {
                float trackX = x + (compact ? 12.0f : 10.0f);
                float trackW = w - (compact ? 24.0f : 20.0f);
                float trackY = y + h - (compact ? 10.5f : 8.8f);
                float trackH = compact ? 5.2f : 4.8f;

                boolean dragging = state.activeDraggingSlider == s;
                boolean editing = state.editingSlider == s;
                s.animFocus = NightRender.approachExp(s.animFocus, (dragging || editing || hov) ? 1.0f : 0.0f, 18.0f, animDt);
                s.animNorm = NightRender.approachExp(s.animNorm, s.normalized(), dragging ? 28.0f : 18.0f, animDt);

                float usableSliderX = trackX + trackH * 0.5f;
                float usableSliderW = Math.max(1.0f, trackW - trackH);
                String valStr = editing ? (state.editingSliderBuffer + "|") : s.formattedValue();
                float valW = SatoshiFont.width(valStr, 5.55f, SatoshiWeight.SEMIBOLD);
                float valX = x + w - (compact ? 12.0f : 10.0f) - valW;
                float valY = compact ? y + 6.0f : y + 5.2f;
                NightHitRect valRect = new NightHitRect(valX - 4f, valY - 2f, valW + 8f, 10f);
                if (interactive) {
                    state.sliderHits.add(new NightScreenState.SliderHit(s, hit, valRect, usableSliderX, usableSliderW));
                }

                if (editing) {
                    NightRender.drawRoundedRect(graphics, valRect.x(), valRect.y(), valRect.w(), valRect.h(), 4f, NightColor.argb(Math.round(145f * alpha), 14, 16, 20));
                    NightRender.drawRoundedBorder(graphics, valRect.x(), valRect.y(), valRect.w(), valRect.h(), 4f, 0.8f, NightColor.multiplyAlpha(accent, alpha));
                }

                if (compact) {
                    NightRender.drawIcon(
                        graphics, s.icon(), x + 12f, y + 5.2f, 9.5f,
                        NightColor.lerp(NightColor.argb(Math.round(195f * alpha), 255, 255, 255), NightColor.multiplyAlpha(accent, alpha), s.animFocus)
                    );
                    SatoshiFont.draw(graphics, s.label(), x + 25f, y + 6.0f, 5.7f, TextGradient.silver(0.94f * alpha, theme), SatoshiWeight.MEDIUM);
                    SatoshiFont.draw(graphics, valStr, valX, valY, 5.7f, TextGradient.accent(0.98f * alpha, accent, theme), SatoshiWeight.SEMIBOLD);
                } else {
                    NightRender.drawIconBadge(graphics, s.icon(), x + 8.5f, y + 5.0f, 17.5f, Math.max(s.animFocus, 0.28f), alpha, theme);
                    float textLeft = x + 31.0f;
                    SatoshiFont.draw(graphics, s.label(), textLeft, y + 5.2f, 5.55f, TextGradient.pearl(0.96f * alpha, accent, 0.22f, theme), SatoshiWeight.SEMIBOLD);
                    SatoshiFont.draw(graphics, valStr, valX, valY, 5.55f, TextGradient.accent(0.98f * alpha, accent, theme), SatoshiWeight.SEMIBOLD);
                    drawWrappedDesc(graphics, s.description(), textLeft, y + 14.0f, Math.max(90f, w - 41f), 4.25f, 5.5f, alpha, theme);
                }

                NightRender.drawRoundedRect(graphics, trackX, trackY, trackW, trackH, trackH * 0.5f, NightColor.argb(Math.round(46f * alpha), 255, 255, 255));
                float fillW = Math.max(trackH, trackW * s.animNorm);
                int fillTint = NightColor.lerp(accent, secondary, s.animNorm * 0.45f);
                NightRender.drawRoundedRect(graphics, trackX, trackY, fillW, trackH, trackH * 0.5f, NightColor.multiplyAlpha(fillTint, alpha));
                float thumbCx = (trackX + trackH * 0.5f) + (trackW - trackH) * s.animNorm;
                float thumbCy = trackY + trackH * 0.5f;
                float thumbR = (compact ? 4.0f : 3.6f) + 0.75f * s.animFocus;
                NightRender.drawRoundedRect(graphics, thumbCx - thumbR, thumbCy - thumbR, thumbR * 2f, thumbR * 2f, thumbR, NightColor.argb(Math.round(255f * alpha), 255, 255, 255));
            }

            case NightControl.RangeSlider r -> {
                float trackX = x + (compact ? 12.0f : 10.0f);
                float trackW = w - (compact ? 24.0f : 20.0f);
                float trackY = y + h - (compact ? 10.5f : 8.8f);
                float trackH = compact ? 5.2f : 4.8f;
                float usableX = trackX + trackH * 0.5f;
                float usableW = Math.max(1.0f, trackW - trackH);

                boolean dragging = state.activeDraggingRange == r;
                boolean editingThis = state.editingRangeSlider == r;
                boolean editingLow = editingThis && !state.editingRangeHigh;
                boolean editingHigh = editingThis && state.editingRangeHigh;

                r.animFocus = NightRender.approachExp(r.animFocus, (dragging || editingThis || hov) ? 1.0f : 0.0f, 18.0f, animDt);
                r.animLowNorm = NightRender.approachExp(r.animLowNorm, r.lowNormalized(), dragging ? 28.0f : 18.0f, animDt);
                r.animHighNorm = NightRender.approachExp(r.animHighNorm, r.highNormalized(), dragging ? 28.0f : 18.0f, animDt);

                float valFont = compact ? 5.5f : 5.45f;
                float valY = compact ? y + 6.0f : y + 5.2f;
                float rightPad = compact ? 12.0f : 10.0f;

                String lowStr = editingLow ? (state.editingRangeBuffer + "|") : r.formattedLow();
                String sepStr = " - ";
                String highStr = editingHigh ? (state.editingRangeBuffer + "|") : r.formattedHigh();

                float lowW = SatoshiFont.width(lowStr, valFont, SatoshiWeight.SEMIBOLD);
                float sepW = SatoshiFont.width(sepStr, valFont, SatoshiWeight.MEDIUM);
                float highW = SatoshiFont.width(highStr, valFont, SatoshiWeight.SEMIBOLD);

                float highXText = x + w - rightPad - highW;
                float sepXText = highXText - sepW;
                float lowXText = sepXText - lowW;

                NightHitRect lowValRect = new NightHitRect(lowXText - 3.5f, valY - 2f, lowW + 7f, 10f);
                NightHitRect highValRect = new NightHitRect(highXText - 3.5f, valY - 2f, highW + 7f, 10f);

                if (editingLow) {
                    NightRender.drawRoundedRect(graphics, lowValRect.x(), lowValRect.y(), lowValRect.w(), lowValRect.h(), 4f, NightColor.argb(Math.round(145f * alpha), 14, 16, 20));
                    NightRender.drawRoundedBorder(graphics, lowValRect.x(), lowValRect.y(), lowValRect.w(), lowValRect.h(), 4f, 0.8f, NightColor.multiplyAlpha(accent, alpha));
                } else if (editingHigh) {
                    NightRender.drawRoundedRect(graphics, highValRect.x(), highValRect.y(), highValRect.w(), highValRect.h(), 4f, NightColor.argb(Math.round(145f * alpha), 14, 16, 20));
                    NightRender.drawRoundedBorder(graphics, highValRect.x(), highValRect.y(), highValRect.w(), highValRect.h(), 4f, 0.8f, NightColor.multiplyAlpha(accent, alpha));
                }

                if (compact) {
                    SatoshiFont.draw(graphics, r.label(), x + 12f, y + 6.0f, 5.7f, TextGradient.silver(0.94f * alpha, theme), SatoshiWeight.MEDIUM);
                } else {
                    NightRender.drawIconBadge(graphics, r.icon(), x + 8.5f, y + 5.0f, 17.5f, Math.max(r.animFocus, 0.28f), alpha, theme);
                    SatoshiFont.draw(graphics, r.label(), x + 31f, y + 5.2f, 5.55f, TextGradient.pearl(0.96f * alpha, accent, 0.22f, theme), SatoshiWeight.SEMIBOLD);
                    drawWrappedDesc(graphics, r.description(), x + 31f, y + 14.0f, Math.max(90f, w - 41f), 4.25f, 5.5f, alpha, theme);
                }

                SatoshiFont.draw(graphics, lowStr, lowXText, valY, valFont, TextGradient.accent(0.98f * alpha, accent, theme), SatoshiWeight.SEMIBOLD);
                SatoshiFont.draw(graphics, sepStr, sepXText, valY, valFont, TextGradient.mist(0.75f * alpha, theme), SatoshiWeight.MEDIUM);
                SatoshiFont.draw(graphics, highStr, highXText, valY, valFont, TextGradient.accent(0.98f * alpha, accent, theme), SatoshiWeight.SEMIBOLD);

                NightRender.drawRoundedRect(graphics, trackX, trackY, trackW, trackH, trackH * 0.5f, NightColor.argb(Math.round(46f * alpha), 255, 255, 255));
                float rawLowX = usableX + usableW * r.animLowNorm;
                float rawHighX = usableX + usableW * r.animHighNorm;

                float minGap = 6.8f;
                float lowDrawX = rawLowX;
                float highDrawX = rawHighX;
                if (highDrawX - lowDrawX < minGap && trackW > minGap * 2.0f) {
                    float mid = (lowDrawX + highDrawX) * 0.5f;
                    lowDrawX = mid - minGap * 0.5f;
                    highDrawX = mid + minGap * 0.5f;
                    float minCenter = trackX + 3.2f;
                    float maxCenter = trackX + trackW - 3.2f;
                    if (lowDrawX < minCenter) {
                        lowDrawX = minCenter;
                        highDrawX = minCenter + minGap;
                    } else if (highDrawX > maxCenter) {
                        highDrawX = maxCenter;
                        lowDrawX = maxCenter - minGap;
                    }
                }

                if (interactive) {
                    state.rangeHits.add(new NightScreenState.RangeSliderHit(
                        r, hit, lowValRect, highValRect, usableX, usableW, lowDrawX, highDrawX
                    ));
                }

                float spanX = Math.min(rawLowX, rawHighX);
                float spanW = Math.max(trackH, Math.abs(rawHighX - rawLowX));
                NightRender.drawRoundedHorizontalGradient(
                    graphics, spanX - trackH * 0.3f, trackY, spanW + trackH * 0.6f, trackH, trackH * 0.5f,
                    NightColor.multiplyAlpha(accent, alpha), NightColor.multiplyAlpha(secondary, alpha)
                );

                float thumbCy = trackY + trackH * 0.5f;
                boolean hoverNearHigh = hov && Math.abs(lx - highDrawX) < Math.abs(lx - lowDrawX);
                boolean hoverNearLow = hov && !hoverNearHigh;
                float lowR = 3.55f + 0.55f * r.animFocus + (hoverNearLow ? 0.45f : 0.0f);
                float highR = 3.55f + 0.55f * r.animFocus + (hoverNearHigh ? 0.45f : 0.0f);

                int shadowCol = NightColor.argb(Math.round(95f * alpha), 0, 0, 0);
                int whiteFill = NightColor.argb(Math.round(255f * alpha), 255, 255, 255);
                int lowRing = NightColor.multiplyAlpha(accent | 0xFF000000, 0.90f * alpha);
                int highRing = NightColor.multiplyAlpha(NightColor.lerp(accent | 0xFF000000, secondary | 0xFF000000, 0.55f), 0.90f * alpha);

                NightRender.drawRoundedShadow(graphics, lowDrawX - lowR, thumbCy - lowR + 0.5f, lowR * 2f, lowR * 2f, lowR, 2.2f, shadowCol);
                NightRender.drawCircleFilled(graphics, lowDrawX, thumbCy, lowR, whiteFill);
                NightRender.drawCircleOutline(graphics, lowDrawX, thumbCy, lowR, 1.05f, lowRing);

                NightRender.drawRoundedShadow(graphics, highDrawX - highR, thumbCy - highR + 0.5f, highR * 2f, highR * 2f, highR, 2.2f, shadowCol);
                NightRender.drawCircleFilled(graphics, highDrawX, thumbCy, highR, whiteFill);
                NightRender.drawCircleOutline(graphics, highDrawX, thumbCy, highR, 1.05f, highRing);
            }

            case NightControl.Select sel -> {
                sel.animPress = NightRender.approachExp(sel.animPress, 0.0f, 18.0f, animDt);
                String activeText = sel.selectedOption();
                float pillFont = 5.05f;
                float pillW = Math.max(25.0f, SatoshiFont.width(activeText, pillFont, SatoshiWeight.SEMIBOLD) + 12.5f);
                float pillH = 15.5f;
                float pillX = x + w - pillW - 9.5f;
                float pillY = y + (h - pillH) * 0.5f;
                NightHitRect pillHit = new NightHitRect(pillX, pillY, pillW, pillH);
                boolean pillHov = interactive && pillHit.contains(lx, ly);

                if (interactive) {
                    state.selectHits.add(new NightScreenState.SelectHit(sel, pillHit, List.of()));
                }

                if (!compact) {
                    NightRender.drawIconBadge(graphics, sel.icon(), x + 8.5f, y + (h - 17.5f) * 0.5f, 17.5f, pillHov ? 0.85f : 0.35f, alpha, theme);
                    float textLeft = x + 31.0f;
                    drawLabelAndDescCentered(
                        graphics, sel.label(), sel.description(),
                        textLeft, y, h, Math.max(64f, pillX - textLeft - 6f), 5.55f, 4.25f, 5.4f,
                        TextGradient.pearl(0.96f * alpha, accent, 0.24f, theme),
                        alpha, theme
                    );
                } else {
                    SatoshiFont.draw(graphics, sel.label(), x + 12f, y + (h - 5.8f) * 0.5f, 5.8f, TextGradient.silver(0.92f * alpha, theme), SatoshiWeight.MEDIUM);
                }

                float pr = Math.min(pillH * 0.5f, 8.25f * rScale);
                NightRender.drawThemedGlassCard(
                    graphics, pillX, pillY, pillW, pillH, pr,
                    38f + 24f * (pillHov ? 1f : 0f), 22f, 60f, 28f, alpha,
                    pillHov ? 0.55f : 0.2f, pillHov ? 1f : 0f, theme
                );
                SatoshiFont.drawCentered(
                    graphics, activeText, pillX + pillW * 0.5f, pillY + (pillH - pillFont) * 0.5f, pillFont,
                    TextGradient.accent(0.98f * alpha, accent, theme), SatoshiWeight.SEMIBOLD
                );
            }

            case NightControl.Text txt -> {
                boolean focused = state.focusedTextControl == txt;
                txt.animFocus = NightRender.approachExp(txt.animFocus, focused ? 1.0f : 0.0f, 18.0f, animDt);
                txt.keyPulse = NightRender.approachExp(txt.keyPulse, 0.0f, 12.0f, dt);

                float boxX = x + (compact ? 10.0f : 31.0f);
                float boxW = (x + w - 9.0f) - boxX;
                float boxH = 15.5f;
                float boxY = compact ? y + (h - boxH) * 0.5f : y + h - boxH - 5.0f;
                NightHitRect boxHit = new NightHitRect(boxX, boxY, boxW, boxH);
                NightHitRect clrHit = NightHitRect.EMPTY;

                if (!compact) {
                    NightRender.drawIconBadge(graphics, txt.icon(), x + 8.5f, y + 5.5f, 17.5f, Math.max(txt.animFocus, 0.3f), alpha, theme);
                    SatoshiFont.draw(graphics, txt.label(), x + 31f, y + 5.5f, 5.55f, TextGradient.pearl(0.96f * alpha, accent, 0.22f, theme), SatoshiWeight.SEMIBOLD);
                    if (!txt.description().isEmpty()) {
                        float lw = SatoshiFont.width(txt.label(), 5.55f, SatoshiWeight.SEMIBOLD);
                        SatoshiFont.draw(
                            graphics,
                            SatoshiFont.ellipsize("• " + txt.description(), w - 46f - lw, 4.3f, SatoshiWeight.MEDIUM),
                            x + 35f + lw, y + 6.4f, 4.3f, TextGradient.mist(0.72f * alpha, theme), SatoshiWeight.MEDIUM
                        );
                    }
                }

                float br = Math.min(7.5f, 7.5f * rScale);
                int fill = NightColor.lerp(NightColor.argb(Math.round(98f * alpha), 16, 17, 20), NightColor.argb(Math.round(148f * alpha), 11, 12, 15), txt.animFocus);
                int border = NightColor.lerp(NightColor.argb(Math.round(42f * alpha), 255, 255, 255), NightColor.multiplyAlpha(accent, alpha), txt.animFocus);
                NightRender.drawRoundedRect(graphics, boxX, boxY, boxW, boxH, br, fill);
                NightRender.drawRoundedBorder(graphics, boxX, boxY, boxW, boxH, br, 0.85f, border);

                String raw = txt.get();
                String shown = txt.displayValue();
                float fontSz = 5.1f;
                float tx = boxX + 7.0f;
                float ty = boxY + (boxH - fontSz) * 0.5f;
                float rightPad = raw.isEmpty() ? 7.0f : 18.0f;

                if (raw.isEmpty() && !focused) {
                    txt.animCaretX = -1.0f;
                    SatoshiFont.draw(graphics, SatoshiFont.ellipsize(txt.placeholder(), boxW - 14f, fontSz, SatoshiWeight.MEDIUM), tx, ty, fontSz, TextGradient.mist(0.56f * alpha, theme), SatoshiWeight.MEDIUM);
                } else {
                    String vis = SatoshiFont.trimTailToWidth(shown, boxW - 7f - rightPad, fontSz, SatoshiWeight.MEDIUM);
                    SatoshiFont.draw(graphics, vis, tx, ty, fontSz, TextGradient.accent(0.98f * alpha, accent, theme), SatoshiWeight.MEDIUM);
                    if (focused) {
                        float pulse = (float) Math.sin(state.elapsedSeconds * 6.2f) * 0.5f + 0.5f;
                        float targetCx = tx + SatoshiFont.width(vis, fontSz, SatoshiWeight.MEDIUM) + 1.1f;
                        txt.animCaretX = txt.animCaretX < 0f ? targetCx : NightRender.approachExp(txt.animCaretX, targetCx, 28f, animDt);
                        float ch = 7.8f + txt.keyPulse * 1.2f;
                        NightRender.drawRoundedRect(graphics, txt.animCaretX, boxY + (boxH - ch) * 0.5f, 1.1f, ch, 0.55f, NightColor.multiplyAlpha(accent, (0.45f + 0.45f * Math.max(pulse, txt.keyPulse)) * alpha));
                    }
                }

                if (!raw.isEmpty()) {
                    float cx = boxX + boxW - 12.0f;
                    float cy = boxY + 4.0f;
                    clrHit = new NightHitRect(cx - 2f, boxY + 1f, 13f, 13.5f);
                    boolean cHov = interactive && clrHit.contains(lx, ly);
                    NightRender.drawIcon(graphics, LucideIcon.X_CLOSE, cx, cy, 7.8f, NightColor.argb(Math.round((cHov ? 250f : 155f) * alpha), 255, 255, 255));
                }

                if (interactive) {
                    state.textHits.add(new NightScreenState.TextHit(txt, boxHit, clrHit));
                }
            }

            case NightControl.ColorPicker col -> {
                String hex = col.hexLabel();
                float hexFont = 4.85f;
                float hexW = SatoshiFont.width(hex, hexFont, SatoshiWeight.SEMIBOLD) + 23.0f;
                float pillH = 15.5f;
                float pillX = x + w - hexW - 9.5f;
                float pillY = y + (h - pillH) * 0.5f;
                NightHitRect swHit = new NightHitRect(pillX, pillY, hexW, pillH);
                boolean swHov = interactive && swHit.contains(lx, ly);
                if (interactive) {
                    state.colorHits.add(new NightScreenState.ColorHit(col, swHit));
                }

                if (!compact) {
                    NightRender.drawIconBadge(graphics, col.icon(), x + 8.5f, y + (h - 17.5f) * 0.5f, 17.5f, swHov ? 0.85f : 0.35f, alpha, theme);
                    float textLeft = x + 31.0f;
                    drawLabelAndDescCentered(
                        graphics, col.label(), col.description(),
                        textLeft, y, h, Math.max(60f, pillX - textLeft - 6f), 5.55f, 4.25f, 5.4f,
                        TextGradient.pearl(0.96f * alpha, col.get(), 0.28f, theme),
                        alpha, theme
                    );
                } else {
                    SatoshiFont.draw(graphics, col.label(), x + 12f, y + (h - 5.8f) * 0.5f, 5.8f, TextGradient.silver(0.92f * alpha, theme), SatoshiWeight.MEDIUM);
                }

                float pr = Math.min(pillH * 0.5f, 7.75f * rScale);
                NightRender.drawThemedGlassCard(graphics, pillX, pillY, hexW, pillH, pr, 36f + (swHov ? 20f : 0f), 20f, 56f, 24f, alpha, 0.25f, swHov ? 1f : 0f, theme);
                float dotX = pillX + 4.0f;
                float dotY = pillY + 2.75f;
                NightRender.drawCheckerboard(graphics, dotX, dotY, 10.0f, 10.0f, 3.0f, alpha);
                NightRender.drawRoundedRect(graphics, dotX, dotY, 10.0f, 10.0f, 3.8f, NightColor.multiplyAlpha(col.get(), alpha));
                NightRender.drawRoundedBorder(graphics, dotX, dotY, 10.0f, 10.0f, 3.8f, 0.75f, NightColor.argb(Math.round(180f * alpha), 255, 255, 255));
                SatoshiFont.draw(graphics, hex, dotX + 13.0f, pillY + (pillH - hexFont) * 0.5f, hexFont, TextGradient.silver(0.96f * alpha, theme), SatoshiWeight.SEMIBOLD);
            }

            case NightControl.Keybind kb -> {
                NightKeybindProvider provider = config.keybinds();
                NightInputBind currentBind = provider != null ? provider.getBind(kb.bindTargetId()) : kb.standaloneBind();
                BindMode currentMode = provider != null ? provider.getBindMode(kb.bindTargetId()) : kb.standaloneMode();
                boolean listening = (provider != null && kb.bindTargetId().equals(state.listeningBindId))
                    || state.listeningStandaloneControl == kb;

                String bindTxt = listening ? "Press..." : currentBind.formatLabel();
                float font = 4.8f;
                float bindW = Math.max(20.0f, SatoshiFont.width(bindTxt, font, SatoshiWeight.SEMIBOLD) + 9.5f);
                float pillH = 14.0f;
                float bindX = x + w - bindW - 9.5f;
                float pillY = y + (h - pillH) * 0.5f;
                NightHitRect bindRect = new NightHitRect(bindX, pillY, bindW, pillH);

                NightHitRect modeRect = NightHitRect.EMPTY;
                if (kb.allowModeSwitch()) {
                    String modeTxt = currentMode.label();
                    float mw = SatoshiFont.width(modeTxt, 4.55f, SatoshiWeight.SEMIBOLD) + 9.0f;
                    float mx = bindX - mw - 4.5f;
                    modeRect = new NightHitRect(mx, pillY, mw, pillH);
                    boolean mHov = interactive && modeRect.contains(lx, ly);
                    NightRender.drawRoundedRect(graphics, mx, pillY, mw, pillH, pillH * 0.5f, NightColor.argb(Math.round((mHov ? 64f : 32f) * alpha), 255, 255, 255));
                    NightRender.drawRoundedBorder(graphics, mx, pillY, mw, pillH, pillH * 0.5f, 0.75f, NightColor.argb(Math.round(58f * alpha), 255, 255, 255));
                    SatoshiFont.drawCentered(graphics, modeTxt, mx + mw * 0.5f, pillY + (pillH - 4.55f) * 0.5f, 4.55f, TextGradient.mist(0.92f * alpha, theme), SatoshiWeight.SEMIBOLD);
                    if (mHov && actions != null) {
                        actions.pushTooltip("Mode: " + currentMode.label(), currentMode.description(), lx, ly);
                    }
                }

                boolean bHov = interactive && bindRect.contains(lx, ly);
                if (bHov && actions != null) {
                    actions.pushTooltip(
                        kb.label(),
                        kb.allowModeSwitch()
                            ? "Left click to bind. Right click to choose Toggle, Hold, or Auto."
                            : "Left click to bind. Right click for keybind options.",
                        lx, ly
                    );
                }
                int bg = listening
                    ? NightColor.multiplyAlpha(accent, 0.42f * alpha)
                    : NightColor.argb(Math.round((bHov ? 70f : (currentBind.isBound() ? 46f : 28f)) * alpha), 255, 255, 255);
                int rim = (listening || currentBind.isBound())
                    ? NightColor.multiplyAlpha(accent, (listening ? 0.96f : 0.65f) * alpha)
                    : NightColor.argb(Math.round(52f * alpha), 255, 255, 255);
                NightRender.drawRoundedRect(graphics, bindX, pillY, bindW, pillH, pillH * 0.5f, bg);
                NightRender.drawRoundedBorder(graphics, bindX, pillY, bindW, pillH, pillH * 0.5f, 0.85f, rim);
                SatoshiFont.drawCentered(graphics, bindTxt, bindX + bindW * 0.5f, pillY + (pillH - font) * 0.5f, font, TextGradient.accent(0.98f * alpha, accent, theme), SatoshiWeight.SEMIBOLD);

                if (interactive) {
                    state.keybindCtrlHits.add(new NightScreenState.KeybindCtrlHit(kb, bindRect, modeRect));
                }

                float rightLimit = kb.allowModeSwitch() ? modeRect.x() : bindX;
                if (!compact) {
                    NightRender.drawIconBadge(graphics, kb.icon(), x + 8.5f, y + (h - 17.5f) * 0.5f, 17.5f, currentBind.isBound() ? 0.7f : 0.25f, alpha, theme);
                    drawLabelAndDescCentered(
                        graphics, kb.label(), kb.description(),
                        x + 31.0f, y, h, Math.max(56f, rightLimit - (x + 36.5f)), 5.55f, 4.25f, 5.4f,
                        TextGradient.pearl(0.96f * alpha, accent, 0.22f, theme),
                        alpha, theme
                    );
                } else {
                    SatoshiFont.draw(graphics, kb.label(), x + 12f, y + (h - 5.8f) * 0.5f, 5.8f, TextGradient.silver(0.92f * alpha, theme), SatoshiWeight.MEDIUM);
                }
            }

            case NightControl.Action ac -> {
                if (ac.confirmTimer > 0.0f) {
                    ac.confirmTimer = Math.max(0.0f, ac.confirmTimer - dt);
                }
                boolean awaitingConfirm = ac.isConfirmRequired() && ac.confirmTimer > 0.0f;
                String lbl = awaitingConfirm ? "Confirm?" : ac.buttonLabel();
                float btnFontSize = 5.2f;
                float btnW = Math.max(26f, SatoshiFont.width(lbl, btnFontSize, SatoshiWeight.SEMIBOLD) + 12.5f);
                float btnH = 15.5f;
                float btnX = x + w - btnW - 9.5f;
                float btnY = y + (h - btnH) * 0.5f;
                NightHitRect bHit = new NightHitRect(btnX, btnY, btnW, btnH);
                if (interactive) state.actionHits.add(new NightScreenState.ActionHit(ac, bHit));

                ac.animBtnHover = NightRender.approachExp(ac.animBtnHover, (interactive && bHit.contains(lx, ly)) ? 1.0f : 0.0f, 18.0f, animDt);
                ac.animPress = NightRender.approachExp(ac.animPress, 0.0f, 18.0f, animDt);

                if (!compact) {
                    NightRender.drawIconBadge(graphics, ac.icon(), x + 8.5f, y + (h - 17.5f) * 0.5f, 17.5f, ac.animBtnHover, alpha, theme);
                    drawLabelAndDescCentered(
                        graphics, ac.label(), ac.description(),
                        x + 31.0f, y, h, Math.max(70f, btnX - (x + 38.5f)), 5.55f, 4.25f, 5.4f,
                        TextGradient.pearl(0.96f * alpha, accent, 0.24f, theme),
                        alpha, theme
                    );
                } else {
                    SatoshiFont.draw(graphics, ac.label(), x + 12f, y + (h - 5.8f) * 0.5f, 5.8f, TextGradient.silver(0.92f * alpha, theme), SatoshiWeight.MEDIUM);
                }

                float br = Math.min(btnH * 0.5f, 8.25f * rScale);
                if (awaitingConfirm) {
                    int danger = theme.dangerColor();
                    NightRender.drawGlassCard(
                        graphics, btnX, btnY, btnW, btnH, br,
                        NightColor.multiplyAlpha(danger, 0.45f * alpha),
                        NightColor.multiplyAlpha(danger, 0.28f * alpha),
                        NightColor.multiplyAlpha(danger, 0.92f * alpha),
                        NightColor.multiplyAlpha(danger, 0.55f * alpha)
                    );
                    SatoshiFont.drawCentered(graphics, lbl, btnX + btnW * 0.5f, btnY + (btnH - btnFontSize) * 0.5f, btnFontSize, TextGradient.pearl(alpha, danger, 0.35f, theme), SatoshiWeight.SEMIBOLD);
                } else {
                    NightRender.drawThemedGlassCard(
                        graphics, btnX, btnY, btnW, btnH, br,
                        42f + 28f * ac.animBtnHover, 24f + 18f * ac.animBtnHover,
                        66f + 36f * ac.animBtnHover, 30f + 18f * ac.animBtnHover,
                        alpha, ac.animBtnHover * 0.65f, ac.animBtnHover, theme
                    );
                    SatoshiFont.drawCentered(
                        graphics, lbl, btnX + btnW * 0.5f, btnY + (btnH - btnFontSize) * 0.5f, btnFontSize,
                        TextGradient.lerp(TextGradient.pearl(0.95f * alpha, accent, 0.22f, theme), TextGradient.accent(alpha, accent, theme), ac.animBtnHover),
                        SatoshiWeight.SEMIBOLD
                    );
                }
            }

            case NightControl.Custom custom -> {
                if (interactive) {
                    state.customCtrlHits.add(new NightScreenState.CustomCtrlHit(custom, hit));
                }
                custom.renderer().render(graphics, actions, x, y, w, h, lx, ly, animDt, alpha, interactive);
            }

            case NightControl.Separator sep -> renderSeparator(graphics, theme, sep, x, y, w, h, alpha);

            default -> {}
        }
    }

    static float measureClientRowHeight(NightControl control) {
        boolean hasDesc = !control.description().isEmpty();
        return switch (control) {
            case NightControl.Separator ignored -> 16.0f;
            case NightControl.Custom c -> c.preferredHeight();
            case NightControl.Text ignored -> hasDesc ? 31.0f : 26.5f;
            case NightControl.Slider ignored -> hasDesc ? 30.5f : 26.0f;
            case NightControl.RangeSlider ignored -> hasDesc ? 30.5f : 26.0f;
            default -> hasDesc ? 30.0f : 25.5f;
        };
    }

    static void renderClientControlRow(
        GuiGraphicsExtractor graphics,
        NightUiConfig config,
        NightScreenState state,
        NightScreenActions actions,
        NightControl control,
        float x, float y, float w, float h,
        boolean roundTop, boolean roundBot, float groupRadius,
        float lx, float ly, float animDt, float dt, float alpha,
        boolean interactive
    ) {
        NightTheme theme = config.theme();
        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();
        float rScale = theme.cornerRadiusScale();
        NightHitRect hit = new NightHitRect(x, y, w, h);
        boolean hov = interactive && hit.contains(lx, ly);

        control.animHover = NightRender.approachExp(control.animHover, hov ? 1.0f : 0.0f, 18.0f, animDt);
        control.animHighlight = NightRender.approachExp(control.animHighlight, 0.0f, 3.2f, dt);

        if (hov && !control.tooltip().isEmpty() && actions != null) {
            actions.pushTooltip(control.label(), control.tooltip(), lx, ly);
        }

        if (control.animHover > 0.01f || control.animHighlight > 0.01f) {
            int hovCol = NightColor.lerp(
                NightColor.argb(Math.round(14f * control.animHover * alpha), 220, 230, 250),
                NightColor.multiplyAlpha(accent, 0.18f * alpha),
                control.animHighlight
            );
            NightRender.drawTopBottomRoundedGradient(
                graphics, x + 0.6f, y + 0.4f, w - 1.2f, h - 0.8f,
                roundTop ? Math.max(0f, groupRadius - 0.6f) : 0f,
                roundBot ? Math.max(0f, groupRadius - 0.6f) : 0f,
                hovCol, hovCol, hovCol, hovCol
            );
        }

        float leftX = x + 12.0f;
        float rightEdge = x + w - 11.5f;
        float ctrlR = Math.min(4.6f, 4.6f * rScale);

        switch (control) {
            case NightControl.Toggle t -> {
                t.animToggle = NightRender.approachExp(t.animToggle, t.get() ? 1.0f : 0.0f, 16.0f, animDt);
                if (interactive) state.toggleHits.add(new NightScreenState.ToggleHit(t, hit));

                float swW = 22.0f;
                float swH = 12.0f;
                float swX = rightEdge - swW;
                NightRender.drawSwitch(graphics, swX, y + (h - swH) * 0.5f, swW, swH, t.animToggle, control.animHover, alpha, theme);

                drawLabelAndDescCentered(
                    graphics, t.label(), t.description(),
                    leftX, y, h, Math.max(80f, swX - leftX - 10f), 5.4f, 4.25f, 5.3f,
                    TextGradient.silver((0.94f + 0.06f * Math.max(t.animToggle, control.animHover)) * alpha, theme),
                    alpha, theme
                );
            }

            case NightControl.Slider s -> {
                boolean dragging = state.activeDraggingSlider == s;
                boolean editing = state.editingSlider == s;
                s.animFocus = NightRender.approachExp(s.animFocus, (dragging || editing || hov) ? 1.0f : 0.0f, 18.0f, animDt);
                s.animNorm = NightRender.approachExp(s.animNorm, s.normalized(), dragging ? 28.0f : 18.0f, animDt);

                String valStr = editing ? (state.editingSliderBuffer + "|") : s.formattedValue();
                float valFont = 4.9f;
                float valW = SatoshiFont.width(valStr, valFont, SatoshiWeight.SEMIBOLD);
                float boxW = Math.max(25.0f, valW + 8.5f);
                float boxH = 16.0f;
                float boxX = rightEdge - boxW;
                float boxY = y + (h - boxH) * 0.5f;
                NightHitRect valRect = new NightHitRect(boxX, boxY, boxW, boxH);
                boolean valHov = interactive && valRect.contains(lx, ly);

                int boxBg = NightColor.argb(Math.round((editing ? 235f : 195f) * alpha), 12, 15, 22);
                int boxRim = editing
                    ? NightColor.multiplyAlpha(accent, alpha)
                    : NightColor.argb(Math.round((valHov ? 76f : 42f) * alpha), 220, 230, 248);
                NightRender.drawRoundedRect(graphics, boxX, boxY, boxW, boxH, ctrlR, boxBg);
                NightRender.drawRoundedBorder(graphics, boxX, boxY, boxW, boxH, ctrlR, 0.8f, boxRim);
                SatoshiFont.drawCentered(
                    graphics, valStr,
                    boxX + boxW * 0.5f, boxY + (boxH - valFont * 1.04f) * 0.5f, valFont,
                    editing ? TextGradient.accent(alpha, accent, theme) : TextGradient.silver(0.96f * alpha, theme),
                    SatoshiWeight.SEMIBOLD
                );

                float trackW = Math.clamp(w * 0.27f, 102.0f, 154.0f);
                float trackH = 4.0f;
                float trackX = boxX - 8.0f - trackW;
                float trackY = y + (h - trackH) * 0.5f;
                float usableX = trackX + trackH * 0.5f;
                float usableW = Math.max(1.0f, trackW - trackH);

                NightHitRect sliderAreaHit = new NightHitRect(trackX - 6.0f, y, (rightEdge - trackX) + 6.0f, h);
                if (interactive) {
                    state.sliderHits.add(new NightScreenState.SliderHit(s, sliderAreaHit, valRect, usableX, usableW));
                }

                NightRender.drawRoundedRect(graphics, trackX, trackY, trackW, trackH, trackH * 0.5f, NightColor.argb(Math.round(205f * alpha), 11, 14, 21));
                NightRender.drawRoundedBorder(graphics, trackX, trackY, trackW, trackH, trackH * 0.5f, 0.65f, NightColor.argb(Math.round(30f * alpha), 220, 230, 248));
                float fillW = Math.max(trackH, trackW * s.animNorm);
                NightRender.drawRoundedRect(graphics, trackX, trackY, fillW, trackH, trackH * 0.5f, NightColor.multiplyAlpha(accent, alpha));

                float thumbCx = usableX + usableW * s.animNorm;
                float thumbCy = trackY + trackH * 0.5f;
                float thumbR = 3.3f + 0.55f * s.animFocus;
                NightRender.drawRoundedShadow(graphics, thumbCx - thumbR, thumbCy - thumbR + 0.5f, thumbR * 2f, thumbR * 2f, thumbR, 2.0f, NightColor.argb(Math.round(90f * alpha), 0, 0, 0));
                NightRender.drawCircleFilled(graphics, thumbCx, thumbCy, thumbR, NightColor.argb(Math.round(255f * alpha), 255, 255, 255));
                NightRender.drawCircleOutline(graphics, thumbCx, thumbCy, thumbR, 0.9f, NightColor.multiplyAlpha(accent | 0xFF000000, 0.85f * alpha));

                drawLabelAndDescCentered(
                    graphics, s.label(), s.description(),
                    leftX, y, h, Math.max(80f, trackX - leftX - 10f), 5.4f, 4.25f, 5.3f,
                    TextGradient.silver(0.96f * alpha, theme),
                    alpha, theme
                );
            }

            case NightControl.RangeSlider r -> {
                boolean dragging = state.activeDraggingRange == r;
                boolean editingThis = state.editingRangeSlider == r;
                boolean editingLow = editingThis && !state.editingRangeHigh;
                boolean editingHigh = editingThis && state.editingRangeHigh;

                r.animFocus = NightRender.approachExp(r.animFocus, (dragging || editingThis || hov) ? 1.0f : 0.0f, 18.0f, animDt);
                r.animLowNorm = NightRender.approachExp(r.animLowNorm, r.lowNormalized(), dragging ? 28.0f : 18.0f, animDt);
                r.animHighNorm = NightRender.approachExp(r.animHighNorm, r.highNormalized(), dragging ? 28.0f : 18.0f, animDt);

                float valFont = 4.85f;
                float boxH = 16.0f;
                float boxY = y + (h - boxH) * 0.5f;

                String lowStr = editingLow ? (state.editingRangeBuffer + "|") : r.formattedLow();
                String highStr = editingHigh ? (state.editingRangeBuffer + "|") : r.formattedHigh();
                float lowBoxW = Math.max(23.0f, SatoshiFont.width(lowStr, valFont, SatoshiWeight.SEMIBOLD) + 8.0f);
                float highBoxW = Math.max(23.0f, SatoshiFont.width(highStr, valFont, SatoshiWeight.SEMIBOLD) + 8.0f);

                float highBoxX = rightEdge - highBoxW;
                float dashW = 7.0f;
                float lowBoxX = highBoxX - dashW - lowBoxW;

                NightHitRect lowValRect = new NightHitRect(lowBoxX, boxY, lowBoxW, boxH);
                NightHitRect highValRect = new NightHitRect(highBoxX, boxY, highBoxW, boxH);
                boolean lowHov = interactive && lowValRect.contains(lx, ly);
                boolean highHov = interactive && highValRect.contains(lx, ly);

                NightRender.drawRoundedRect(graphics, lowBoxX, boxY, lowBoxW, boxH, ctrlR, NightColor.argb(Math.round((editingLow ? 235f : 195f) * alpha), 12, 15, 22));
                NightRender.drawRoundedBorder(graphics, lowBoxX, boxY, lowBoxW, boxH, ctrlR, 0.8f, editingLow ? NightColor.multiplyAlpha(accent, alpha) : NightColor.argb(Math.round((lowHov ? 76f : 42f) * alpha), 220, 230, 248));
                SatoshiFont.drawCentered(graphics, lowStr, lowBoxX + lowBoxW * 0.5f, boxY + (boxH - valFont * 1.04f) * 0.5f, valFont, editingLow ? TextGradient.accent(alpha, accent, theme) : TextGradient.silver(0.96f * alpha, theme), SatoshiWeight.SEMIBOLD);

                SatoshiFont.drawCentered(graphics, "-", lowBoxX + lowBoxW + dashW * 0.5f, boxY + (boxH - valFont * 1.04f) * 0.5f, valFont, TextGradient.mist(0.65f * alpha, theme), SatoshiWeight.MEDIUM);

                NightRender.drawRoundedRect(graphics, highBoxX, boxY, highBoxW, boxH, ctrlR, NightColor.argb(Math.round((editingHigh ? 235f : 195f) * alpha), 12, 15, 22));
                NightRender.drawRoundedBorder(graphics, highBoxX, boxY, highBoxW, boxH, ctrlR, 0.8f, editingHigh ? NightColor.multiplyAlpha(accent, alpha) : NightColor.argb(Math.round((highHov ? 76f : 42f) * alpha), 220, 230, 248));
                SatoshiFont.drawCentered(graphics, highStr, highBoxX + highBoxW * 0.5f, boxY + (boxH - valFont * 1.04f) * 0.5f, valFont, editingHigh ? TextGradient.accent(alpha, accent, theme) : TextGradient.silver(0.96f * alpha, theme), SatoshiWeight.SEMIBOLD);

                float trackW = Math.clamp(w * 0.24f, 92.0f, 138.0f);
                float trackH = 4.0f;
                float trackX = lowBoxX - 8.0f - trackW;
                float trackY = y + (h - trackH) * 0.5f;
                float usableX = trackX + trackH * 0.5f;
                float usableW = Math.max(1.0f, trackW - trackH);

                NightRender.drawRoundedRect(graphics, trackX, trackY, trackW, trackH, trackH * 0.5f, NightColor.argb(Math.round(205f * alpha), 11, 14, 21));
                NightRender.drawRoundedBorder(graphics, trackX, trackY, trackW, trackH, trackH * 0.5f, 0.65f, NightColor.argb(Math.round(30f * alpha), 220, 230, 248));

                float rawLowX = usableX + usableW * r.animLowNorm;
                float rawHighX = usableX + usableW * r.animHighNorm;
                float minGap = 6.8f;
                float lowDrawX = rawLowX;
                float highDrawX = rawHighX;
                if (highDrawX - lowDrawX < minGap && trackW > minGap * 2.0f) {
                    float mid = (lowDrawX + highDrawX) * 0.5f;
                    lowDrawX = mid - minGap * 0.5f;
                    highDrawX = mid + minGap * 0.5f;
                    float minCenter = trackX + 3.2f;
                    float maxCenter = trackX + trackW - 3.2f;
                    if (lowDrawX < minCenter) {
                        lowDrawX = minCenter;
                        highDrawX = minCenter + minGap;
                    } else if (highDrawX > maxCenter) {
                        highDrawX = maxCenter;
                        lowDrawX = maxCenter - minGap;
                    }
                }

                NightHitRect rangeAreaHit = new NightHitRect(trackX - 6.0f, y, (rightEdge - trackX) + 6.0f, h);
                if (interactive) {
                    state.rangeHits.add(new NightScreenState.RangeSliderHit(
                        r, rangeAreaHit, lowValRect, highValRect, usableX, usableW, lowDrawX, highDrawX
                    ));
                }

                float spanX = Math.min(rawLowX, rawHighX);
                float spanW = Math.max(trackH, Math.abs(rawHighX - rawLowX));
                NightRender.drawRoundedRect(graphics, spanX - trackH * 0.3f, trackY, spanW + trackH * 0.6f, trackH, trackH * 0.5f, NightColor.multiplyAlpha(accent, alpha));

                float thumbCy = trackY + trackH * 0.5f;
                boolean hoverNearHigh = hov && Math.abs(lx - highDrawX) < Math.abs(lx - lowDrawX);
                boolean hoverNearLow = hov && !hoverNearHigh;
                float lowR = 3.3f + 0.5f * r.animFocus + (hoverNearLow ? 0.4f : 0.0f);
                float highR = 3.3f + 0.5f * r.animFocus + (hoverNearHigh ? 0.4f : 0.0f);

                int shadowCol = NightColor.argb(Math.round(95f * alpha), 0, 0, 0);
                int whiteFill = NightColor.argb(Math.round(255f * alpha), 255, 255, 255);
                int lowRing = NightColor.multiplyAlpha(accent | 0xFF000000, 0.90f * alpha);
                int highRing = NightColor.multiplyAlpha(NightColor.lerp(accent | 0xFF000000, secondary | 0xFF000000, 0.5f), 0.90f * alpha);

                NightRender.drawRoundedShadow(graphics, lowDrawX - lowR, thumbCy - lowR + 0.5f, lowR * 2f, lowR * 2f, lowR, 2.0f, shadowCol);
                NightRender.drawCircleFilled(graphics, lowDrawX, thumbCy, lowR, whiteFill);
                NightRender.drawCircleOutline(graphics, lowDrawX, thumbCy, lowR, 0.95f, lowRing);

                NightRender.drawRoundedShadow(graphics, highDrawX - highR, thumbCy - highR + 0.5f, highR * 2f, highR * 2f, highR, 2.0f, shadowCol);
                NightRender.drawCircleFilled(graphics, highDrawX, thumbCy, highR, whiteFill);
                NightRender.drawCircleOutline(graphics, highDrawX, thumbCy, highR, 0.95f, highRing);

                drawLabelAndDescCentered(
                    graphics, r.label(), r.description(),
                    leftX, y, h, Math.max(80f, trackX - leftX - 10f), 5.4f, 4.25f, 5.3f,
                    TextGradient.silver(0.96f * alpha, theme),
                    alpha, theme
                );
            }

            case NightControl.Select sel -> {
                sel.animPress = NightRender.approachExp(sel.animPress, 0.0f, 18.0f, animDt);
                String activeText = sel.selectedOption();
                float optFont = 4.9f;
                float boxW = Math.max(58.0f, SatoshiFont.width(activeText, optFont, SatoshiWeight.SEMIBOLD) + 25.0f);
                float boxH = 16.5f;
                float boxX = rightEdge - boxW;
                float boxY = y + (h - boxH) * 0.5f;
                NightHitRect boxHit = new NightHitRect(boxX, boxY, boxW, boxH);
                NightHitRect prevZone = new NightHitRect(boxX, boxY, 14.0f, boxH);
                NightHitRect nextZone = new NightHitRect(boxX + boxW - 14.0f, boxY, 14.0f, boxH);
                boolean boxHov = interactive && boxHit.contains(lx, ly);
                boolean prevHov = boxHov && prevZone.contains(lx, ly);
                boolean nextHov = boxHov && nextZone.contains(lx, ly);

                if (interactive) {
                    state.selectHits.add(new NightScreenState.SelectHit(
                        sel, boxHit,
                        List.of(
                            new NightScreenState.IndexedRect(-1, prevZone),
                            new NightScreenState.IndexedRect(1, nextZone)
                        )
                    ));
                }

                NightRender.drawRoundedRect(graphics, boxX, boxY, boxW, boxH, ctrlR, NightColor.argb(Math.round((boxHov ? 215f : 195f) * alpha), 12, 15, 22));
                NightRender.drawRoundedBorder(graphics, boxX, boxY, boxW, boxH, ctrlR, 0.8f, NightColor.argb(Math.round((boxHov ? 76f : 42f) * alpha), 220, 230, 248));

                drawHorizontalChevron(graphics, boxX + 7.2f, boxY + boxH * 0.5f, true, NightColor.argb(Math.round((prevHov ? 250f : 155f) * alpha), 230, 238, 252));
                drawHorizontalChevron(graphics, boxX + boxW - 7.2f, boxY + boxH * 0.5f, false, NightColor.argb(Math.round((nextHov ? 250f : 155f) * alpha), 230, 238, 252));

                SatoshiFont.drawCentered(
                    graphics, activeText,
                    boxX + boxW * 0.5f, boxY + (boxH - optFont * 1.04f) * 0.5f, optFont,
                    TextGradient.silver(0.96f * alpha, theme),
                    SatoshiWeight.SEMIBOLD
                );

                drawLabelAndDescCentered(
                    graphics, sel.label(), sel.description(),
                    leftX, y, h, Math.max(70f, boxX - leftX - 10f), 5.4f, 4.25f, 5.3f,
                    TextGradient.silver(0.96f * alpha, theme),
                    alpha, theme
                );
            }

            case NightControl.ColorPicker col -> {
                String hex = col.hexLabel();
                float hexFont = 4.85f;
                float swSz = 10.5f;
                float hexW = SatoshiFont.width(hex, hexFont, SatoshiWeight.SEMIBOLD);
                float groupW = swSz + 4.5f + hexW;
                float boxW = groupW + 8.5f;
                float boxH = 16.5f;
                float boxX = rightEdge - boxW;
                float boxY = y + (h - boxH) * 0.5f;
                NightHitRect swHit = new NightHitRect(boxX, boxY, boxW, boxH);
                boolean swHov = interactive && swHit.contains(lx, ly);
                if (interactive) {
                    state.colorHits.add(new NightScreenState.ColorHit(col, swHit));
                }

                NightRender.drawRoundedRect(graphics, boxX, boxY, boxW, boxH, ctrlR, NightColor.argb(Math.round((swHov ? 218f : 195f) * alpha), 12, 15, 22));
                NightRender.drawRoundedBorder(graphics, boxX, boxY, boxW, boxH, ctrlR, 0.8f, swHov ? NightColor.multiplyAlpha(accent, 0.82f * alpha) : NightColor.argb(Math.round(44f * alpha), 220, 230, 248));

                float dotX = boxX + (boxW - groupW) * 0.5f;
                float dotY = boxY + (boxH - swSz) * 0.5f;
                NightRender.drawCheckerboard(graphics, dotX, dotY, swSz, swSz, 2.8f, alpha);
                NightRender.drawRoundedRect(graphics, dotX, dotY, swSz, swSz, 2.8f, NightColor.multiplyAlpha(col.get(), alpha));
                NightRender.drawRoundedBorder(graphics, dotX, dotY, swSz, swSz, 2.8f, 0.7f, NightColor.argb(Math.round(160f * alpha), 255, 255, 255));
                SatoshiFont.draw(graphics, hex, dotX + swSz + 4.5f, boxY + (boxH - hexFont * 1.04f) * 0.5f, hexFont, TextGradient.silver(0.96f * alpha, theme), SatoshiWeight.SEMIBOLD);

                drawLabelAndDescCentered(
                    graphics, col.label(), col.description(),
                    leftX, y, h, Math.max(70f, boxX - leftX - 10f), 5.4f, 4.25f, 5.3f,
                    TextGradient.silver(0.96f * alpha, theme),
                    alpha, theme
                );
            }

            case NightControl.Text txt -> {
                boolean focused = state.focusedTextControl == txt;
                txt.animFocus = NightRender.approachExp(txt.animFocus, focused ? 1.0f : 0.0f, 18.0f, animDt);
                txt.keyPulse = NightRender.approachExp(txt.keyPulse, 0.0f, 12.0f, dt);

                float boxW = Math.clamp(w * 0.39f, 118.0f, 196.0f);
                float boxH = 17.0f;
                float boxX = rightEdge - boxW;
                float boxY = y + (h - boxH) * 0.5f;
                NightHitRect boxHit = new NightHitRect(boxX, boxY, boxW, boxH);
                NightHitRect clrHit = NightHitRect.EMPTY;

                int fill = NightColor.lerp(NightColor.argb(Math.round(205f * alpha), 11, 14, 21), NightColor.argb(Math.round(238f * alpha), 9, 11, 17), txt.animFocus);
                int border = NightColor.lerp(NightColor.argb(Math.round(44f * alpha), 220, 230, 248), NightColor.multiplyAlpha(accent, alpha), txt.animFocus);
                NightRender.drawRoundedRect(graphics, boxX, boxY, boxW, boxH, ctrlR, fill);
                NightRender.drawRoundedBorder(graphics, boxX, boxY, boxW, boxH, ctrlR, 0.85f, border);

                String raw = txt.get();
                String shown = txt.displayValue();
                float fontSz = 4.95f;
                float tx = boxX + 6.0f;
                float ty = boxY + (boxH - fontSz * 1.04f) * 0.5f;
                float rightPad = raw.isEmpty() ? 6.0f : 16.5f;

                if (raw.isEmpty() && !focused) {
                    txt.animCaretX = -1.0f;
                    SatoshiFont.draw(graphics, SatoshiFont.ellipsize(txt.placeholder(), boxW - 12f, fontSz, SatoshiWeight.MEDIUM), tx, ty, fontSz, TextGradient.mist(0.54f * alpha, theme), SatoshiWeight.MEDIUM);
                } else {
                    String vis = SatoshiFont.trimTailToWidth(shown, boxW - 6.0f - rightPad, fontSz, SatoshiWeight.MEDIUM);
                    SatoshiFont.draw(graphics, vis, tx, ty, fontSz, TextGradient.silver(0.98f * alpha, theme), SatoshiWeight.MEDIUM);
                    if (focused) {
                        float pulse = (float) Math.sin(state.elapsedSeconds * 6.2f) * 0.5f + 0.5f;
                        float targetCx = tx + SatoshiFont.width(vis, fontSz, SatoshiWeight.MEDIUM) + 1.1f;
                        txt.animCaretX = txt.animCaretX < 0f ? targetCx : NightRender.approachExp(txt.animCaretX, targetCx, 28f, animDt);
                        float ch = 7.4f + txt.keyPulse * 1.0f;
                        NightRender.drawRoundedRect(graphics, txt.animCaretX, boxY + (boxH - ch) * 0.5f, 1.1f, ch, 0.55f, NightColor.multiplyAlpha(accent, (0.45f + 0.45f * Math.max(pulse, txt.keyPulse)) * alpha));
                    }
                }

                if (!raw.isEmpty()) {
                    float cx = boxX + boxW - 11.2f;
                    float cy = boxY + (boxH - 7.4f) * 0.5f;
                    clrHit = new NightHitRect(cx - 2.5f, boxY + 1.5f, 12.5f, boxH - 3f);
                    boolean cHov = interactive && clrHit.contains(lx, ly);
                    NightRender.drawIcon(graphics, LucideIcon.X_CLOSE, cx, cy, 7.4f, NightColor.argb(Math.round((cHov ? 250f : 150f) * alpha), 235, 242, 255));
                }

                if (interactive) {
                    state.textHits.add(new NightScreenState.TextHit(txt, boxHit, clrHit));
                }

                drawLabelAndDescCentered(
                    graphics, txt.label(), txt.description(),
                    leftX, y, h, Math.max(70f, boxX - leftX - 10f), 5.4f, 4.25f, 5.3f,
                    TextGradient.silver(0.96f * alpha, theme),
                    alpha, theme
                );
            }

            case NightControl.Keybind kb -> {
                NightKeybindProvider provider = config.keybinds();
                NightInputBind currentBind = provider != null ? provider.getBind(kb.bindTargetId()) : kb.standaloneBind();
                BindMode currentMode = provider != null ? provider.getBindMode(kb.bindTargetId()) : kb.standaloneMode();
                boolean listening = (provider != null && kb.bindTargetId().equals(state.listeningBindId))
                    || state.listeningStandaloneControl == kb;

                String bindTxt = listening ? "Press key..." : (currentBind.isBound() ? currentBind.formatLabel() : "None");
                float font = 4.85f;
                float boxH = 16.5f;
                float boxY = y + (h - boxH) * 0.5f;
                float bindW = Math.max(25.0f, SatoshiFont.width(bindTxt, font, SatoshiWeight.SEMIBOLD) + 9.5f);
                float bindX = rightEdge - bindW;
                NightHitRect bindRect = new NightHitRect(bindX, boxY, bindW, boxH);
                boolean bHov = interactive && bindRect.contains(lx, ly);

                if (bHov && actions != null) {
                    actions.pushTooltip(
                        kb.label(),
                        kb.allowModeSwitch()
                            ? "Left click to bind. Right click to choose Toggle, Hold, or Auto."
                            : "Left click to bind. Right click for keybind options.",
                        lx, ly
                    );
                }

                float pulse = listening ? ((float) Math.sin(state.elapsedSeconds * 7.5f) * 0.5f + 0.5f) : 0.0f;
                int keyBg = listening
                    ? NightColor.multiplyAlpha(accent, (0.34f + 0.16f * pulse) * alpha)
                    : NightColor.argb(Math.round((bHov ? 222f : 198f) * alpha), 12, 15, 22);
                int keyRim = (listening || currentBind.isBound())
                    ? NightColor.multiplyAlpha(accent, (listening ? 0.95f : 0.65f) * alpha)
                    : NightColor.argb(Math.round((bHov ? 76f : 44f) * alpha), 220, 230, 248);
                NightRender.drawRoundedRect(graphics, bindX, boxY, bindW, boxH, ctrlR, keyBg);
                NightRender.drawRoundedBorder(graphics, bindX, boxY, bindW, boxH, ctrlR, 0.8f, keyRim);
                SatoshiFont.drawCentered(
                    graphics, bindTxt,
                    bindX + bindW * 0.5f, boxY + (boxH - font * 1.04f) * 0.5f, font,
                    (listening || currentBind.isBound()) ? TextGradient.accent(0.98f * alpha, accent, theme) : TextGradient.mist(0.84f * alpha, theme),
                    SatoshiWeight.SEMIBOLD
                );

                NightHitRect modeRect = NightHitRect.EMPTY;
                if (kb.allowModeSwitch()) {
                    String modeTxt = currentMode.label();
                    float mw = Math.max(28.0f, SatoshiFont.width(modeTxt, 4.75f, SatoshiWeight.SEMIBOLD) + 9.5f);
                    float mx = bindX - mw - 4.5f;
                    modeRect = new NightHitRect(mx, boxY, mw, boxH);
                    boolean mHov = interactive && modeRect.contains(lx, ly);
                    NightRender.drawRoundedRect(graphics, mx, boxY, mw, boxH, ctrlR, NightColor.argb(Math.round((mHov ? 220f : 195f) * alpha), 12, 15, 22));
                    NightRender.drawRoundedBorder(graphics, mx, boxY, mw, boxH, ctrlR, 0.8f, NightColor.argb(Math.round((mHov ? 74f : 40f) * alpha), 220, 230, 248));
                    SatoshiFont.drawCentered(graphics, modeTxt, mx + mw * 0.5f, boxY + (boxH - 4.75f * 1.04f) * 0.5f, 4.75f, TextGradient.silver(0.92f * alpha, theme), SatoshiWeight.SEMIBOLD);
                    if (mHov && actions != null) {
                        actions.pushTooltip("Mode: " + currentMode.label(), currentMode.description(), lx, ly);
                    }
                }

                if (interactive) {
                    state.keybindCtrlHits.add(new NightScreenState.KeybindCtrlHit(kb, bindRect, modeRect));
                }

                float rightLimit = kb.allowModeSwitch() ? modeRect.x() : bindX;
                drawLabelAndDescCentered(
                    graphics, kb.label(), kb.description(),
                    leftX, y, h, Math.max(60f, rightLimit - leftX - 10f), 5.4f, 4.25f, 5.3f,
                    TextGradient.silver(0.96f * alpha, theme),
                    alpha, theme
                );
            }

            case NightControl.Action ac -> {
                if (ac.confirmTimer > 0.0f) {
                    ac.confirmTimer = Math.max(0.0f, ac.confirmTimer - dt);
                }
                boolean awaitingConfirm = ac.isConfirmRequired() && ac.confirmTimer > 0.0f;
                String lbl = awaitingConfirm ? "Confirm?" : ac.buttonLabel();
                float btnFont = 4.9f;
                float btnW = Math.max(32.0f, SatoshiFont.width(lbl, btnFont, SatoshiWeight.SEMIBOLD) + 11.5f);
                float btnH = 16.5f;
                float btnX = rightEdge - btnW;
                float btnY = y + (h - btnH) * 0.5f;
                NightHitRect bHit = new NightHitRect(btnX, btnY, btnW, btnH);
                if (interactive) state.actionHits.add(new NightScreenState.ActionHit(ac, bHit));

                ac.animBtnHover = NightRender.approachExp(ac.animBtnHover, (interactive && bHit.contains(lx, ly)) ? 1.0f : 0.0f, 18.0f, animDt);
                ac.animPress = NightRender.approachExp(ac.animPress, 0.0f, 18.0f, animDt);

                if (awaitingConfirm) {
                    int danger = theme.dangerColor();
                    NightRender.drawRoundedRect(graphics, btnX, btnY, btnW, btnH, ctrlR, NightColor.multiplyAlpha(danger, 0.34f * alpha));
                    NightRender.drawRoundedBorder(graphics, btnX, btnY, btnW, btnH, ctrlR, 0.85f, NightColor.multiplyAlpha(danger, 0.88f * alpha));
                    SatoshiFont.drawCentered(graphics, lbl, btnX + btnW * 0.5f, btnY + (btnH - btnFont * 1.04f) * 0.5f, btnFont, TextGradient.pearl(alpha, danger, 0.35f, theme), SatoshiWeight.SEMIBOLD);
                } else {
                    int btnBg = NightColor.lerp(
                        NightColor.argb(Math.round(205f * alpha), 28, 34, 48),
                        NightColor.multiplyAlpha(accent, 0.28f * alpha),
                        ac.animBtnHover
                    );
                    int btnRim = NightColor.lerp(
                        NightColor.argb(Math.round(52f * alpha), 220, 230, 248),
                        NightColor.multiplyAlpha(accent, 0.82f * alpha),
                        ac.animBtnHover
                    );
                    NightRender.drawRoundedRect(graphics, btnX, btnY, btnW, btnH, ctrlR, btnBg);
                    NightRender.drawRoundedBorder(graphics, btnX, btnY, btnW, btnH, ctrlR, 0.8f, btnRim);
                    SatoshiFont.drawCentered(
                        graphics, lbl, btnX + btnW * 0.5f, btnY + (btnH - btnFont * 1.04f) * 0.5f, btnFont,
                        TextGradient.silver((0.94f + 0.06f * ac.animBtnHover) * alpha, theme),
                        SatoshiWeight.SEMIBOLD
                    );
                }

                drawLabelAndDescCentered(
                    graphics, ac.label(), ac.description(),
                    leftX, y, h, Math.max(70f, btnX - leftX - 10f), 5.4f, 4.25f, 5.3f,
                    TextGradient.silver(0.96f * alpha, theme),
                    alpha, theme
                );
            }

            case NightControl.Custom custom -> {
                NightHitRect customRect = new NightHitRect(x + 10.0f, y, w - 20.0f, h);
                if (interactive) {
                    state.customCtrlHits.add(new NightScreenState.CustomCtrlHit(custom, customRect));
                }
                custom.renderer().render(graphics, actions, customRect.x(), customRect.y(), customRect.w(), customRect.h(), lx, ly, animDt, alpha, interactive);
            }

            default -> {}
        }
    }

    private static void drawHorizontalChevron(GuiGraphicsExtractor graphics, float cx, float cy, boolean left, int color) {
        float dx = left ? -1.4f : 1.4f;
        float halfH = 2.4f;
        NightRender.drawLine(graphics, cx - dx, cy - halfH, cx + dx, cy, 1.3f, color, color, 0.0f);
        NightRender.drawLine(graphics, cx + dx, cy, cx - dx, cy + halfH, 1.3f, color, color, 0.0f);
    }

    private static void renderSeparator(
        GuiGraphicsExtractor graphics,
        NightTheme theme,
        NightControl.Separator sep,
        float x, float y, float w, float h, float alpha
    ) {
        int accent = theme.accentColor();
        NightRender.drawIcon(graphics, sep.icon(), x + 3.0f, y + 5.5f, 9.5f, NightColor.multiplyAlpha(accent, 0.9f * alpha));
        SatoshiFont.draw(graphics, sep.label(), x + 16.5f, y + 6.0f, 5.8f, TextGradient.pearl(alpha, accent, 0.30f, theme), SatoshiWeight.SEMIBOLD);
        float titleEnd = x + 16.5f + SatoshiFont.width(sep.label(), 5.8f, SatoshiWeight.SEMIBOLD) + 8.0f;
        if (!sep.description().isEmpty()) {
            SatoshiFont.draw(graphics, sep.description(), titleEnd, y + 6.9f, 4.5f, TextGradient.mist(0.74f * alpha, theme), SatoshiWeight.MEDIUM);
            titleEnd += SatoshiFont.width(sep.description(), 4.5f, SatoshiWeight.MEDIUM) + 8.0f;
        }
        if (titleEnd < x + w - 8.0f) {
            NightRender.drawRoundedHorizontalGradient(
                graphics, titleEnd, y + 10.2f, (x + w) - titleEnd, 0.9f, 0.45f,
                NightColor.multiplyAlpha(accent, 0.38f * alpha),
                NightColor.argb(Math.round(14f * alpha), 255, 255, 255)
            );
        }
    }

    private static void drawLabelAndDescCentered(
        GuiGraphicsExtractor graphics,
        String label,
        String desc,
        float x,
        float cellY,
        float cellH,
        float maxDescW,
        float labelSize,
        float descSize,
        float descLineStep,
        TextGradient labelGrad,
        float alpha,
        NightTheme theme
    ) {
        if (desc == null || desc.isBlank()) {
            SatoshiFont.draw(graphics, label, x, cellY + (cellH - labelSize * 1.04f) * 0.5f, labelSize, labelGrad, SatoshiWeight.SEMIBOLD);
            return;
        }
        List<String> lines = SatoshiFont.wrapLines(desc, maxDescW, descSize, SatoshiWeight.MEDIUM);
        int count = Math.min(2, lines.size());
        if (count <= 0) {
            SatoshiFont.draw(graphics, label, x, cellY + (cellH - labelSize * 1.04f) * 0.5f, labelSize, labelGrad, SatoshiWeight.SEMIBOLD);
            return;
        }
        float gap = 2.5f;
        float descBlockH = (count - 1) * descLineStep + descSize * 1.04f;
        float totalH = labelSize + gap + descBlockH;
        float startY = cellY + (cellH - totalH) * 0.5f;
        SatoshiFont.draw(graphics, label, x, startY, labelSize, labelGrad, SatoshiWeight.SEMIBOLD);
        float dy = startY + labelSize + gap;
        for (int i = 0; i < count; i++) {
            SatoshiFont.draw(graphics, lines.get(i), x, dy, descSize, TextGradient.mist(0.76f * alpha, theme), SatoshiWeight.MEDIUM);
            dy += descLineStep;
        }
    }

    private static void drawWrappedDesc(
        GuiGraphicsExtractor graphics,
        String desc,
        float x, float startY, float maxW, float fontSize, float lineStep,
        float alpha, NightTheme theme
    ) {
        if (desc == null || desc.isEmpty()) return;
        List<String> lines = SatoshiFont.wrapLines(desc, maxW, fontSize, SatoshiWeight.MEDIUM);
        int limit = Math.min(2, lines.size());
        float dy = startY;
        for (int i = 0; i < limit; i++) {
            SatoshiFont.draw(graphics, lines.get(i), x, dy, fontSize, TextGradient.mist(0.76f * alpha, theme), SatoshiWeight.MEDIUM);
            dy += lineStep;
        }
    }
}
