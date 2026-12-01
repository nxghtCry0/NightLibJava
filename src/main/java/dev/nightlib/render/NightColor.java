// src/main/java/dev/nightlib/render/NightColor.java
package dev.nightlib.render;

import java.util.Locale;

public final class NightColor {
    private NightColor() {
    }

    public static int argb(int a, int r, int g, int b) {
        return (Math.clamp(a, 0, 255) << 24)
            | (Math.clamp(r, 0, 255) << 16)
            | (Math.clamp(g, 0, 255) << 8)
            | Math.clamp(b, 0, 255);
    }

    public static int alpha(int color) {
        return (color >>> 24) & 0xFF;
    }

    public static int red(int color) {
        return (color >>> 16) & 0xFF;
    }

    public static int green(int color) {
        return (color >>> 8) & 0xFF;
    }

    public static int blue(int color) {
        return color & 0xFF;
    }

    public static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (Math.clamp(alpha, 0, 255) << 24);
    }

    public static int multiplyAlpha(int color, float factor) {
        int baseA = (color >>> 24) & 0xFF;
        int nextA = Math.clamp(Math.round(baseA * Math.clamp(factor, 0.0f, 1.0f)), 0, 255);
        return (color & 0x00FFFFFF) | (nextA << 24);
    }

    public static int lerp(int c0, int c1, float t) {
        float f = Math.clamp(t, 0.0f, 1.0f);
        int a0 = (c0 >>> 24) & 0xFF;
        int r0 = (c0 >>> 16) & 0xFF;
        int g0 = (c0 >>> 8) & 0xFF;
        int b0 = c0 & 0xFF;

        int a1 = (c1 >>> 24) & 0xFF;
        int r1 = (c1 >>> 16) & 0xFF;
        int g1 = (c1 >>> 8) & 0xFF;
        int b1 = c1 & 0xFF;

        return argb(
            Math.round(a0 + (a1 - a0) * f),
            Math.round(r0 + (r1 - r0) * f),
            Math.round(g0 + (g1 - g0) * f),
            Math.round(b0 + (b1 - b0) * f)
        );
    }

    public static int hsbToArgb(float hueDeg, float satNorm, float briNorm, int alpha) {
        float h = ((hueDeg / 360.0f) % 1.0f + 1.0f) % 1.0f;
        float s = Math.clamp(satNorm, 0.0f, 1.0f);
        float b = Math.clamp(briNorm, 0.0f, 1.0f);

        if (s <= 0.0001f) {
            int v = Math.round(b * 255.0f);
            return argb(alpha, v, v, v);
        }

        float sector = h * 6.0f;
        int i = (int) Math.floor(sector);
        float f = sector - i;
        float p = b * (1.0f - s);
        float q = b * (1.0f - s * f);
        float t = b * (1.0f - s * (1.0f - f));

        float rf;
        float gf;
        float bf;
        switch (i % 6) {
            case 0 -> { rf = b; gf = t; bf = p; }
            case 1 -> { rf = q; gf = b; bf = p; }
            case 2 -> { rf = p; gf = b; bf = t; }
            case 3 -> { rf = p; gf = q; bf = b; }
            case 4 -> { rf = t; gf = p; bf = b; }
            default -> { rf = b; gf = p; bf = q; }
        }
        return argb(alpha, Math.round(rf * 255.0f), Math.round(gf * 255.0f), Math.round(bf * 255.0f));
    }

    public static float[] argbToHsba(int color) {
        int a = (color >>> 24) & 0xFF;
        int r = (color >>> 16) & 0xFF;
        int g = (color >>> 8) & 0xFF;
        int b = color & 0xFF;

        int cMax = Math.max(r, Math.max(g, b));
        int cMin = Math.min(r, Math.min(g, b));
        float bri = cMax / 255.0f;
        float sat = cMax != 0 ? (float) (cMax - cMin) / (float) cMax : 0.0f;
        float hue;
        if (sat == 0.0f) {
            hue = 0.0f;
        } else {
            float span = (float) (cMax - cMin);
            float rc = (cMax - r) / span;
            float gc = (cMax - g) / span;
            float bc = (cMax - b) / span;
            if (r == cMax) {
                hue = bc - gc;
            } else if (g == cMax) {
                hue = 2.0f + rc - bc;
            } else {
                hue = 4.0f + gc - rc;
            }
            hue /= 6.0f;
            if (hue < 0.0f) {
                hue += 1.0f;
            }
        }
        return new float[]{hue * 360.0f, sat, bri, a / 255.0f};
    }

    public static String toHexString(int argb, boolean includeAlpha) {
        if (includeAlpha) {
            return String.format(Locale.ROOT, "#%08X", argb);
        }
        return String.format(Locale.ROOT, "#%06X", argb & 0x00FFFFFF);
    }

    public static Integer parseHex(String text, boolean allowAlpha) {
        if (text == null) {
            return null;
        }
        String clean = text.trim();
        if (clean.startsWith("#")) {
            clean = clean.substring(1);
        } else if (clean.startsWith("0x") || clean.startsWith("0X")) {
            clean = clean.substring(2);
        }
        try {
            if (clean.length() == 6) {
                int rgb = Integer.parseUnsignedInt(clean, 16);
                return 0xFF000000 | rgb;
            }
            if (clean.length() == 8 && allowAlpha) {
                return Integer.parseUnsignedInt(clean, 16);
            }
            if (clean.length() == 3) {
                int r = Character.digit(clean.charAt(0), 16);
                int g = Character.digit(clean.charAt(1), 16);
                int b = Character.digit(clean.charAt(2), 16);
                if (r >= 0 && g >= 0 && b >= 0) {
                    return argb(255, r * 17, g * 17, b * 17);
                }
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }
}
