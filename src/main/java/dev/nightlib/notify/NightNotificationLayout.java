// src/main/java/dev/nightlib/notify/NightNotificationLayout.java
package dev.nightlib.notify;

public enum NightNotificationLayout {
    BOTTOM_RIGHT("Bottom Right"),
    TOP_RIGHT("Top Right"),
    TOP_LEFT("Top Left"),
    BOTTOM_LEFT("Bottom Left"),
    CENTER("Centre"),
    COMPACT("Compact");

    private final String displayName;

    NightNotificationLayout(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static NightNotificationLayout fromIndex(int index) {
        NightNotificationLayout[] values = values();
        return (index >= 0 && index < values.length) ? values[index] : BOTTOM_RIGHT;
    }
}
