// src/main/java/dev/nightlib/bind/BindMode.java
package dev.nightlib.bind;

import java.util.Locale;

public enum BindMode {
    TOGGLE("Toggle", "T", "Press once to turn on, press again to turn off."),
    HOLD("Hold", "H", "Stays on only while you hold the key or button down."),
    AUTO("Auto", "A", "Tap once to toggle, or hold down to turn off when released.");

    private final String label;
    private final String shortTag;
    private final String description;

    BindMode(String label, String shortTag, String description) {
        this.label = label;
        this.shortTag = shortTag;
        this.description = description;
    }

    public String label() {
        return label;
    }

    public String shortTag() {
        return shortTag;
    }

    public String description() {
        return description;
    }

    public BindMode next() {
        return switch (this) {
            case TOGGLE -> HOLD;
            case HOLD -> AUTO;
            case AUTO -> TOGGLE;
        };
    }

    public BindMode previous() {
        return switch (this) {
            case TOGGLE -> AUTO;
            case HOLD -> TOGGLE;
            case AUTO -> HOLD;
        };
    }

    public static BindMode fromName(String raw) {
        if (raw == null || raw.isBlank()) {
            return TOGGLE;
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "HOLD" -> HOLD;
            case "AUTO", "AUTO_DETECT", "AUTODETECT", "HYBRID" -> AUTO;
            default -> TOGGLE;
        };
    }
}
