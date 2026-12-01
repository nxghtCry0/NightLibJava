// src/main/java/dev/nightlib/hud/NightHudAnchor.java
package dev.nightlib.hud;

public enum NightHudAnchor {
    TOP_LEFT(0.0f, 0.0f),
    TOP_CENTER(0.5f, 0.0f),
    TOP_RIGHT(1.0f, 0.0f),
    CENTER_LEFT(0.0f, 0.5f),
    CENTER(0.5f, 0.5f),
    CENTER_RIGHT(1.0f, 0.5f),
    BOTTOM_LEFT(0.0f, 1.0f),
    BOTTOM_CENTER(0.5f, 1.0f),
    BOTTOM_RIGHT(1.0f, 1.0f);

    private final float normX;
    private final float normY;

    NightHudAnchor(float normX, float normY) {
        this.normX = normX;
        this.normY = normY;
    }

    public float normX() { return normX; }
    public float normY() { return normY; }

    public float computeScreenX(float screenW, float elemW, float offsetX) {
        return (screenW - elemW) * normX + offsetX;
    }

    public float computeScreenY(float screenH, float elemH, float offsetY) {
        return (screenH - elemH) * normY + offsetY;
    }

    public static NightHudAnchor nearestFor(float elemX, float elemY, float elemW, float elemH, float screenW, float screenH) {
        float cx = elemX + elemW * 0.5f;
        float cy = elemY + elemH * 0.5f;
        int col = cx < screenW * 0.33f ? 0 : (cx > screenW * 0.67f ? 2 : 1);
        int row = cy < screenH * 0.33f ? 0 : (cy > screenH * 0.67f ? 2 : 1);
        return values()[row * 3 + col];
    }

    public static NightHudAnchor fromName(String name) {
        if (name == null) return TOP_LEFT;
        try {
            return valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return TOP_LEFT;
        }
    }
}
