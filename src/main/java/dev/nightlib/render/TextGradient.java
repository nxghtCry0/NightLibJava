// src/main/java/dev/nightlib/render/TextGradient.java
package dev.nightlib.render;

import dev.nightlib.theme.FontGradientStyle;
import dev.nightlib.theme.NightTheme;
import dev.nightlib.theme.NightThemeContext;

public record TextGradient(int topLeft, int topRight, int bottomLeft, int bottomRight) {

    public static TextGradient solid(int color) {
        return new TextGradient(color, color, color, color);
    }

    public TextGradient withOpacity(float multiplier) {
        float m = Math.clamp(multiplier, 0.0f, 1.0f);
        return new TextGradient(
            NightColor.multiplyAlpha(topLeft, m),
            NightColor.multiplyAlpha(topRight, m),
            NightColor.multiplyAlpha(bottomLeft, m),
            NightColor.multiplyAlpha(bottomRight, m)
        );
    }

    public int sample(float hx, float vy) {
        float tx = Math.clamp(hx, 0.0f, 1.0f);
        float ty = Math.clamp(vy, 0.0f, 1.0f);
        int top = NightColor.lerp(topLeft, topRight, tx);
        int bot = NightColor.lerp(bottomLeft, bottomRight, tx);
        return NightColor.lerp(top, bot, ty);
    }

    public static TextGradient lerp(TextGradient a, TextGradient b, float t) {
        float f = Math.clamp(t, 0.0f, 1.0f);
        return new TextGradient(
            NightColor.lerp(a.topLeft, b.topLeft, f),
            NightColor.lerp(a.topRight, b.topRight, f),
            NightColor.lerp(a.bottomLeft, b.bottomLeft, f),
            NightColor.lerp(a.bottomRight, b.bottomRight, f)
        );
    }

    public static TextGradient pearl(float alpha, int accentColor, float accentMix) {
        return pearl(alpha, accentColor, accentMix, NightThemeContext.current());
    }

    public static TextGradient pearl(float alpha, int accentColor, float accentMix, NightTheme theme) {
        int solidAccent = accentColor | 0xFF000000;
        int secAccent = theme.secondaryAccentColor() | 0xFF000000;
        float strength = theme.gradientStrength();
        FontGradientStyle style = theme.fontGradientStyle();

        return switch (style) {
            case AURORA -> {
                int tr = NightColor.lerp(0xFFFFFFFF, solidAccent, Math.clamp(0.32f * strength, 0.0f, 1.0f));
                int bl = NightColor.lerp(0xFFE8EFFA, solidAccent, Math.clamp(0.45f * strength, 0.0f, 1.0f));
                int br = NightColor.lerp(0xFFDEE8F7, secAccent, Math.clamp(0.68f * strength, 0.0f, 1.0f));
                yield new TextGradient(0xFFFFFFFF, tr, bl, br).withOpacity(alpha);
            }
            case CHAMPAGNE -> {
                int warmGold = 0xFFF5D08A;
                int warmBronze = 0xFFD9A86C;
                int tr = NightColor.lerp(0xFFFFFCF5, warmGold, Math.clamp(0.36f * strength, 0.0f, 1.0f));
                int br = NightColor.lerp(0xFFE6DFD5, warmBronze, Math.clamp(0.60f * strength, 0.0f, 1.0f));
                yield new TextGradient(0xFFFFFEFA, tr, 0xFFEDE4D7, br).withOpacity(alpha);
            }
            case PLATINUM -> {
                int ice = 0xFFB8D4F2;
                int br = NightColor.lerp(0xFFD6DEE8, ice, Math.clamp(0.50f * strength, 0.0f, 1.0f));
                yield new TextGradient(0xFFFFFFFF, 0xFFF4F8FC, 0xFFD4DCE6, br).withOpacity(alpha);
            }
            case MONOCHROME -> new TextGradient(0xFFFFFFFF, 0xFFF6F7F9, 0xFFDFE3EA, 0xFFD3D8E2).withOpacity(alpha);
            case PEARL -> {
                float mix = Math.clamp(accentMix * strength, 0.0f, 1.0f);
                int tr = NightColor.lerp(0xFFF6F9FF, solidAccent, mix * 0.30f);
                int br = NightColor.lerp(0xFFD8E0EC, secAccent, mix * 0.85f);
                yield new TextGradient(0xFFFFFFFF, tr, 0xFFDEE4EE, br).withOpacity(alpha);
            }
        };
    }

    public static TextGradient silver(float alpha, NightTheme theme) {
        float strength = theme.gradientStrength();
        int sec = theme.secondaryAccentColor() | 0xFF000000;
        return switch (theme.fontGradientStyle()) {
            case AURORA -> new TextGradient(
                0xFFFAFBFD,
                NightColor.lerp(0xFFF0F5FB, sec, Math.clamp(0.22f * strength, 0.0f, 0.8f)),
                0xFFCBD4E1,
                NightColor.lerp(0xFFBCC8D8, sec, Math.clamp(0.38f * strength, 0.0f, 0.9f))
            ).withOpacity(alpha);
            case CHAMPAGNE -> new TextGradient(0xFFFFFBF2, 0xFFF8EEDB, 0xFFD8CBB8, 0xFFCCB89C).withOpacity(alpha);
            case MONOCHROME -> new TextGradient(0xFFF8F9FA, 0xFFF1F3F5, 0xFFCACFD8, 0xFFBEC5CF).withOpacity(alpha);
            default -> new TextGradient(
                0xFFF8FAFC,
                0xFFF1F5F9,
                0xFFCBD5E1,
                NightColor.lerp(0xFFC0CCDC, sec, Math.clamp(0.16f * strength, 0.0f, 0.6f))
            ).withOpacity(alpha);
        };
    }

    public static TextGradient mist(float alpha, NightTheme theme) {
        float strength = theme.gradientStrength();
        int acc = theme.accentColor() | 0xFF000000;
        return switch (theme.fontGradientStyle()) {
            case AURORA -> new TextGradient(
                0xFFE2E8F0,
                NightColor.lerp(0xFFDCE6F2, acc, Math.clamp(0.18f * strength, 0.0f, 0.7f)),
                0xFF9AA7B8,
                NightColor.lerp(0xFF8E9CB0, acc, Math.clamp(0.28f * strength, 0.0f, 0.8f))
            ).withOpacity(alpha);
            case CHAMPAGNE -> new TextGradient(0xFFF0EAE0, 0xFFEAE0CE, 0xFFB0A494, 0xFFA49480).withOpacity(alpha);
            case MONOCHROME -> new TextGradient(0xFFDFE3E8, 0xFFDBE0E6, 0xFF98A1AE, 0xFF8E97A4).withOpacity(alpha);
            default -> new TextGradient(0xFFDFE5EE, 0xFFDCE4EF, 0xFF9AA6B8, 0xFF8F9CB0).withOpacity(alpha);
        };
    }

    public static TextGradient accent(float alpha, int accentColor, NightTheme theme) {
        int solidAccent = accentColor | 0xFF000000;
        int secAccent = theme.secondaryAccentColor() | 0xFF000000;
        float strength = Math.clamp(theme.gradientStrength(), 0.35f, 1.50f);
        return new TextGradient(
            0xFFFFFFFF,
            NightColor.lerp(0xFFFFFFFF, solidAccent, Math.clamp(0.28f * strength, 0.0f, 1.0f)),
            NightColor.lerp(0xFFDDEEFF, solidAccent, Math.clamp(0.52f * strength, 0.0f, 1.0f)),
            NightColor.lerp(0xFFCBE4FF, secAccent, Math.clamp(0.78f * strength, 0.0f, 1.0f))
        ).withOpacity(alpha);
    }
}
