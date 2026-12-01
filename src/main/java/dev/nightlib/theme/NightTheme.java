// src/main/java/dev/nightlib/theme/NightTheme.java
package dev.nightlib.theme;

import dev.nightlib.render.NightColor;

public interface NightTheme {
    float uiSizeScale();

    float cornerRadiusScale();

    float glassOpacityScale();

    float animationSpeedScale();

    int accentColor();

    int secondaryAccentColor();

    FontGradientStyle fontGradientStyle();

    float gradientStrength();

    GlassSurfacePreset glassSurface();

    float cardFrostScale();

    float backdropScrimBase();

    BorderStyle borderStyle();

    float activeGlowScale();

    MotionCurve motionCurve();

    boolean blurEnabled();

    boolean toastsEnabled();

    default boolean tooltipsEnabled() {
        return true;
    }

    default NightLayoutStyle layoutStyle() {
        return NightLayoutStyle.CLASSIC;
    }

    default NightCardStyle cardStyle() {
        return NightCardStyle.AUTO;
    }

    default NightCardStyle effectiveCardStyle() {
        return cardStyle().resolve(layoutStyle());
    }

    default int successColor() {
        return 0xFF2ED89A;
    }

    default int warningColor() {
        return 0xFFF59E0B;
    }

    default int dangerColor() {
        return 0xFFFF6470;
    }

    default int windowTopColor(int alpha) {
        return switch (glassSurface()) {
            case OBSIDIAN -> NightColor.argb(alpha, 19, 22, 30);
            case SLATE -> NightColor.argb(alpha, 27, 32, 43);
            case MIDNIGHT -> NightColor.argb(alpha, 22, 20, 38);
            case GLACIER -> NightColor.argb(alpha, 23, 33, 46);
            case GRAPHITE -> NightColor.argb(alpha, 25, 26, 30);
            case AMOLED -> NightColor.argb(alpha, 10, 11, 14);
        };
    }

    default int windowBottomColor(int alpha) {
        return switch (glassSurface()) {
            case OBSIDIAN -> NightColor.argb(alpha, 11, 13, 19);
            case SLATE -> NightColor.argb(alpha, 16, 20, 28);
            case MIDNIGHT -> NightColor.argb(alpha, 12, 11, 23);
            case GLACIER -> NightColor.argb(alpha, 13, 20, 30);
            case GRAPHITE -> NightColor.argb(alpha, 14, 15, 18);
            case AMOLED -> NightColor.argb(alpha, 5, 6, 8);
        };
    }

    default int sidebarTopColor(int alpha) {
        return switch (glassSurface()) {
            case OBSIDIAN -> NightColor.argb(alpha, 13, 15, 22);
            case SLATE -> NightColor.argb(alpha, 18, 22, 31);
            case MIDNIGHT -> NightColor.argb(alpha, 15, 14, 27);
            case GLACIER -> NightColor.argb(alpha, 15, 22, 32);
            case GRAPHITE -> NightColor.argb(alpha, 17, 18, 21);
            case AMOLED -> NightColor.argb(alpha, 6, 7, 9);
        };
    }

    default int sidebarBottomColor(int alpha) {
        return switch (glassSurface()) {
            case OBSIDIAN -> NightColor.argb(alpha, 9, 10, 15);
            case SLATE -> NightColor.argb(alpha, 12, 15, 21);
            case MIDNIGHT -> NightColor.argb(alpha, 9, 9, 18);
            case GLACIER -> NightColor.argb(alpha, 10, 15, 22);
            case GRAPHITE -> NightColor.argb(alpha, 11, 12, 14);
            case AMOLED -> NightColor.argb(alpha, 3, 4, 6);
        };
    }

    default int backdropScrimAlpha(float easedOpen) {
        return Math.clamp((int) (Math.clamp(backdropScrimBase(), 0.0f, 175.0f) * easedOpen), 0, 205);
    }
}
