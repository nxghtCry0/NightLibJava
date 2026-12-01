// src/main/java/dev/nightlib/theme/AccentPreset.java
package dev.nightlib.theme;

public enum AccentPreset {
    OCEAN_SKY("Blue", 0xFF3B82F6),
    EMERALD("Mint", 0xFF2ED89A),
    ROSE_PINK("Rose", 0xFFFF5C8A),
    AMETHYST("Violet", 0xFFA855F7),
    AMBER_GOLD("Amber", 0xFFF59E0B),
    CRIMSON("Red", 0xFFEF4444),
    ICE_CYAN("Cyan", 0xFF22D3EE),
    CUSTOM("Custom", 0xFF3B82F6);

    private final String displayName;
    private final int baseColor;

    AccentPreset(String displayName, int baseColor) {
        this.displayName = displayName;
        this.baseColor = baseColor;
    }

    public String displayName() {
        return displayName;
    }

    public int baseColor() {
        return baseColor;
    }

    public static AccentPreset fromIndex(int index) {
        AccentPreset[] values = values();
        return (index >= 0 && index < values.length) ? values[index] : OCEAN_SKY;
    }
}
