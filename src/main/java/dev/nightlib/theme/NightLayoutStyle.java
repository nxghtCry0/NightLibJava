// src/main/java/dev/nightlib/theme/NightLayoutStyle.java
package dev.nightlib.theme;

public enum NightLayoutStyle {
    CLASSIC("Compact"),
    CLIENT("Sidebar");

    private final String displayName;

    NightLayoutStyle(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static NightLayoutStyle fromIndex(int index) {
        NightLayoutStyle[] values = values();
        return (index >= 0 && index < values.length) ? values[index] : CLASSIC;
    }
}
