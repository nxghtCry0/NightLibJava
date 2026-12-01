// src/main/java/dev/nightlib/model/NightHitRect.java
package dev.nightlib.model;

public record NightHitRect(float x, float y, float w, float h) {
    public static final NightHitRect EMPTY = new NightHitRect(0f, 0f, 0f, 0f);

    public boolean contains(float px, float py) {
        return w > 0.0f && h > 0.0f && px >= x && px <= x + w && py >= y && py <= y + h;
    }

    public NightHitRect expand(float padX, float padY) {
        return new NightHitRect(x - padX, y - padY, w + padX * 2.0f, h + padY * 2.0f);
    }

    public float centerX() {
        return x + w * 0.5f;
    }

    public float centerY() {
        return y + h * 0.5f;
    }
}
