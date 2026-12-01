// src/main/java/dev/nightlib/render/SmoothScroller.java
package dev.nightlib.render;

import dev.nightlib.theme.NightTheme;
import dev.nightlib.theme.NightThemeContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class SmoothScroller {
    private float target;
    private float current;
    private float maxScroll;
    private float overscroll;
    private float velocity;
    private float activity;
    private float trackHover;
    private boolean dragging;

    private float trackX;
    private float trackY;
    private float trackW;
    private float trackH;
    private float lastViewportH = 1.0f;
    private float lastContentH = 1.0f;

    public void reset() {
        target = 0.0f;
        current = 0.0f;
        maxScroll = 0.0f;
        overscroll = 0.0f;
        velocity = 0.0f;
        activity = 0.0f;
        trackHover = 0.0f;
        dragging = false;
    }

    public float target() { return target; }
    public float current() { return current; }
    public float maxScroll() { return maxScroll; }
    public float overscroll() { return overscroll; }
    public float velocity() { return velocity; }
    public float activity() { return activity; }
    public boolean isDragging() { return dragging; }
    public void setDragging(boolean dragging) { this.dragging = dragging; }
    public float trackX() { return trackX; }
    public float trackY() { return trackY; }
    public float trackW() { return trackW; }
    public float trackH() { return trackH; }

    public void scrollTo(float targetY) {
        this.target = Math.clamp(targetY, 0.0f, maxScroll);
        this.activity = 1.0f;
    }

    public void updateBounds(float newMaxScroll, float viewportH, float contentH) {
        maxScroll = Math.max(0.0f, newMaxScroll);
        lastViewportH = Math.max(1.0f, viewportH);
        lastContentH = Math.max(1.0f, contentH);
        target = Math.clamp(target, 0.0f, maxScroll);
        if (maxScroll <= 0.1f) {
            current = Math.min(current, 2.0f);
        }
    }

    public void onWheel(float deltaPx) {
        activity = 1.0f;
        if (maxScroll <= 0.5f) {
            overscroll = Math.clamp(overscroll + deltaPx * 0.16f, -10.0f, 10.0f);
            return;
        }
        float raw = target + deltaPx;
        if (raw < 0.0f) {
            target = 0.0f;
            overscroll = Math.clamp(overscroll + raw * 0.24f, -16.0f, 0.0f);
        } else if (raw > maxScroll) {
            overscroll = Math.clamp(overscroll + (raw - maxScroll) * 0.24f, 0.0f, 16.0f);
            target = maxScroll;
        } else {
            target = raw;
        }
    }

    public boolean hitTestScrollbar(float localX, float localY) {
        return maxScroll > 1.0f
            && trackW > 0.0f
            && localX >= trackX - 5.0f
            && localX <= trackX + trackW + 5.0f
            && localY >= trackY - 4.0f
            && localY <= trackY + trackH + 4.0f;
    }

    public void dragToLocalY(float localY) {
        if (maxScroll <= 0.5f || trackH <= 4.0f) {
            return;
        }
        float thumbH = computeThumbHeight();
        float usable = Math.max(1.0f, trackH - thumbH);
        float frac = Math.clamp((localY - trackY - thumbH * 0.5f) / usable, 0.0f, 1.0f);
        target = frac * maxScroll;
        current = target;
        overscroll = 0.0f;
        activity = 1.0f;
    }

    public void update(float animDt, float dt) {
        float prev = current;
        float speed = dragging ? 30.0f : 17.5f;
        current = NightRender.approachExp(current, target, speed, animDt);
        overscroll = NightRender.approachExp(overscroll, 0.0f, 13.5f, animDt);
        float instVel = (current - prev) / Math.max(0.001f, dt);
        velocity = NightRender.approachExp(velocity, instVel, 22.0f, dt);

        boolean isMoving = Math.abs(current - target) > 0.25f
            || Math.abs(overscroll) > 0.2f
            || dragging
            || trackHover > 0.08f;
        activity = NightRender.approachExp(activity, isMoving ? 1.0f : 0.0f, isMoving ? 18.0f : 3.2f, dt);
    }

    public float visualOffset() {
        return current + overscroll;
    }

    public float accordionShift(int index, int totalItems) {
        if (Math.abs(overscroll) < 0.05f || totalItems <= 1) {
            return 0.0f;
        }
        if (overscroll < 0.0f) {
            return index * (-overscroll * 0.12f);
        }
        return -((totalItems - 1 - index) * (overscroll * 0.08f));
    }

    public float edgeFadeAlpha(float itemTop, float itemH, float viewTop, float viewBottom) {
        float band = 13.0f;
        float denom = Math.max(1.0f, Math.min(itemH, band * 2.0f));
        float topRatio = Math.clamp((itemTop + itemH - viewTop) / denom, 0.0f, 1.0f);
        float botRatio = Math.clamp((viewBottom - itemTop) / denom, 0.0f, 1.0f);
        return Math.clamp(
            Math.min(NightRender.easeOutCubic(topRatio), NightRender.easeOutCubic(botRatio)),
            0.15f,
            1.0f
        );
    }

    public float computeThumbHeight() {
        float ratio = Math.clamp(lastViewportH / Math.max(lastViewportH, lastContentH), 0.14f, 1.0f);
        return Math.max(20.0f, trackH * ratio);
    }

    public void drawScrollbar(
        GuiGraphicsExtractor graphics,
        float x,
        float viewTop,
        float viewBottom,
        float lx,
        float ly,
        float animDt,
        float alpha,
        boolean interactive
    ) {
        drawScrollbar(graphics, x, viewTop, viewBottom, lx, ly, animDt, alpha, interactive, NightThemeContext.current());
    }

    public void drawScrollbar(
        GuiGraphicsExtractor graphics,
        float x,
        float viewTop,
        float viewBottom,
        float lx,
        float ly,
        float animDt,
        float alpha,
        boolean interactive,
        NightTheme theme
    ) {
        if (maxScroll <= 1.0f || alpha <= 0.02f) {
            trackW = 0.0f;
            trackH = 0.0f;
            return;
        }
        float padY = 4.0f;
        trackX = x;
        trackY = viewTop + padY;
        trackW = 4.2f;
        trackH = Math.max(24.0f, (viewBottom - viewTop) - padY * 2.0f);

        boolean hit = interactive && hitTestScrollbar(lx, ly);
        trackHover = NightRender.approachExp(trackHover, (hit || dragging) ? 1.0f : 0.0f, 16.0f, animDt);

        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();
        float visBoost = (0.34f + 0.66f * Math.max(activity, trackHover)) * alpha;

        NightRender.drawRoundedRect(
            graphics,
            trackX,
            trackY,
            trackW,
            trackH,
            trackW * 0.5f,
            NightColor.argb(Math.round((26.0f + 16.0f * trackHover) * alpha), 255, 255, 255)
        );

        float thumbH = computeThumbHeight();
        float frac = Math.clamp(current / Math.max(0.01f, maxScroll), 0.0f, 1.0f);
        float travel = Math.max(0.0f, trackH - thumbH);
        float thumbY = trackY + travel * frac + Math.clamp(overscroll * 0.28f, -4.0f, 4.0f);
        float clampedThumbY = Math.clamp(thumbY, trackY, trackY + trackH - thumbH);

        int topCol = NightColor.multiplyAlpha(accent, (0.70f + 0.30f * trackHover) * visBoost);
        int botCol = NightColor.multiplyAlpha(secondary, (0.58f + 0.32f * trackHover) * visBoost);
        NightRender.drawRoundedGradient(
            graphics,
            trackX,
            clampedThumbY,
            trackW,
            thumbH,
            trackW * 0.5f,
            topCol,
            botCol
        );
    }
}
