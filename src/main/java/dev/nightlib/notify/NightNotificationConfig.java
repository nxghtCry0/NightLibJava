// src/main/java/dev/nightlib/notify/NightNotificationConfig.java
package dev.nightlib.notify;

import dev.nightlib.audio.NightSoundSink;
import dev.nightlib.theme.NightTheme;
import dev.nightlib.theme.NightThemeContext;
import net.minecraft.client.gui.screens.Screen;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

public record NightNotificationConfig(
    BooleanSupplier enabled,
    Supplier<NightNotificationLayout> layout,
    DoubleSupplier durationSeconds,
    Supplier<NightTheme> theme,
    NightSoundSink sounds,
    Predicate<Screen> suppressHudForScreen
) {
    public NightNotificationConfig {
        Objects.requireNonNull(enabled, "enabled");
        Objects.requireNonNull(layout, "layout");
        Objects.requireNonNull(durationSeconds, "durationSeconds");
        Objects.requireNonNull(theme, "theme");
        if (sounds == null) sounds = NightSoundSink.SILENT;
        if (suppressHudForScreen == null) suppressHudForScreen = s -> false;
    }

    public static NightNotificationConfig defaults() {
        return new NightNotificationConfig(
            () -> true,
            () -> NightNotificationLayout.BOTTOM_RIGHT,
            () -> 2.2,
            NightThemeContext::current,
            NightSoundSink.SILENT,
            s -> false
        );
    }
}
