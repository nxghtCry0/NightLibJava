// src/main/java/dev/nightlib/theme/NightCardStyle.java
package dev.nightlib.theme;

public enum NightCardStyle {
    AUTO("Match Layout"),
    DETAILED("Detailed"),
    CLIENT_TILE("Tiles");

    private final String displayName;

    NightCardStyle(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public NightCardStyle resolve(NightLayoutStyle layout) {
        if (this != AUTO) {
            return this;
        }
        return layout == NightLayoutStyle.CLIENT ? CLIENT_TILE : DETAILED;
    }

    public static NightCardStyle fromIndex(int index) {
        NightCardStyle[] values = values();
        return (index >= 0 && index < values.length) ? values[index] : AUTO;
    }
}
