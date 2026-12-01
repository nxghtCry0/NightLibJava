// src/main/java/dev/nightlib/theme/MotionCurve.java
package dev.nightlib.theme;

public enum MotionCurve {
    LINEAR("Linear"),
    SPRING("Spring"),
    EASE("Smooth"),
    SNAPPY("Fast");

    private final String displayName;

    MotionCurve(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static MotionCurve fromIndex(int index) {
        MotionCurve[] values = values();
        return (index >= 0 && index < values.length) ? values[index] : EASE;
    }
}
