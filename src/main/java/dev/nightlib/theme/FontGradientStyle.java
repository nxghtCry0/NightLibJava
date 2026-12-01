// src/main/java/dev/nightlib/theme/FontGradientStyle.java
package dev.nightlib.theme;

public enum FontGradientStyle {
    PEARL("Soft"),
    AURORA("Accent"),
    CHAMPAGNE("Warm"),
    PLATINUM("Cool"),
    MONOCHROME("Plain");

    private final String displayName;

    FontGradientStyle(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static FontGradientStyle fromIndex(int index) {
        FontGradientStyle[] values = values();
        return (index >= 0 && index < values.length) ? values[index] : PEARL;
    }
}
