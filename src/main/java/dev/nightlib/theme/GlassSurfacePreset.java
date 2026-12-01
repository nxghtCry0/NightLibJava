// src/main/java/dev/nightlib/theme/GlassSurfacePreset.java
package dev.nightlib.theme;

public enum GlassSurfacePreset {
    OBSIDIAN("Obsidian"),
    SLATE("Slate"),
    MIDNIGHT("Midnight"),
    GLACIER("Frost"),
    GRAPHITE("Graphite"),
    AMOLED("Pitch Black");

    private final String displayName;

    GlassSurfacePreset(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static GlassSurfacePreset fromIndex(int index) {
        GlassSurfacePreset[] values = values();
        return (index >= 0 && index < values.length) ? values[index] : OBSIDIAN;
    }
}
