// src/main/java/dev/nightlib/theme/NightThemeContext.java
package dev.nightlib.theme;

public final class NightThemeContext {
    private static volatile NightTheme current = new MutableNightTheme();

    private NightThemeContext() {
    }

    public static NightTheme current() {
        return current;
    }

    public static void setCurrent(NightTheme theme) {
        if (theme != null) {
            current = theme;
        }
    }
}
