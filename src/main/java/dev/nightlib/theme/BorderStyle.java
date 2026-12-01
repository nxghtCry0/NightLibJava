// src/main/java/dev/nightlib/theme/BorderStyle.java
package dev.nightlib.theme;

public enum BorderStyle {
    SUBTLE("Soft"),
    ACCENT("Coloured"),
    CRISP("Sharp"),
    MINIMAL("Thin"),
    GLOW("Glow");

    private final String displayName;

    BorderStyle(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static BorderStyle fromIndex(int index) {
        BorderStyle[] values = values();
        return (index >= 0 && index < values.length) ? values[index] : SUBTLE;
    }
}
