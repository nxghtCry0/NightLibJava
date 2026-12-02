---
description: Customize NightLib's glass look with AccentPreset, GlassSurfacePreset, MutableNightTheme, and embed NightThemeStudio settings into your mod.
---

# Custom Theming & Studio

Every window, card, HUD widget, notification toast, and `TextGradient` in NightLib reads its palette and geometry from a `NightTheme` implementation — normally `MutableNightTheme`. You can configure a signature default brand palette for your mod, mutate it live at runtime, and optionally expose `NightThemeStudio` so users can fine-tune everything themselves.

## Starting from Presets & Mutating `MutableNightTheme`

Create a `MutableNightTheme`, pick your presets (`AccentPreset`, `GlassSurfacePreset`, `BorderStyle`, `FontGradientStyle`, `MotionCurve`, `NightLayoutStyle`, `NightCardStyle`), and pass it into `NightApp.Builder#theme(...)` or `NightUiConfig.Builder#theme(...)`:

```java
package com.example.mymod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.NightApp;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.theme.AccentPreset;
import dev.nightlib.theme.BorderStyle;
import dev.nightlib.theme.FontGradientStyle;
import dev.nightlib.theme.GlassSurfacePreset;
import dev.nightlib.theme.MotionCurve;
import dev.nightlib.theme.MutableNightTheme;
import dev.nightlib.theme.NightCardStyle;
import dev.nightlib.theme.NightLayoutStyle;
import dev.nightlib.theme.NightThemeContext;
import net.fabricmc.api.ClientModInitializer;

public final class BrandedThemeMod implements ClientModInitializer {
    private static NightApp app;

    @Override
    public void onInitializeClient() {
        MutableNightTheme theme = createSignatureTheme();

        app = NightApp.builder("aurora-mod", "Aurora")
            .openKey(InputConstants.KEY_RSHIFT)
            .theme(theme)
            .layoutStyle(NightLayoutStyle.CLIENT)
            .cardStyle(NightCardStyle.AUTO)
            .allowLayoutSwitch(true)
            .includeSettingsStudio(true) // Adds Appearance, Layout, and General tabs automatically
            .catalog(catalog -> catalog
                .category("modules", "Modules", LucideIcon.SPARKLES, cat -> cat
                    .group("Aurora")
                    .tab("main", "Core", tab -> tab
                        .card("ambient_glow", "Ambient Glow", LucideIcon.SUN, card -> card
                            .subtitle("Soft client lighting polish")
                            .enabled(true))
                    )
                )
            )
            .register();
    }

    public static MutableNightTheme createSignatureTheme() {
        MutableNightTheme theme = new MutableNightTheme(NightLayoutStyle.CLIENT);

        // 1. Accent color: pick a built-in AccentPreset OR switch to AccentPreset.CUSTOM
        theme.setAccentPreset(AccentPreset.AMETHYST);
        theme.setDualToneShift(28.0f); // Hue shift (-90 to +90 deg) for secondaryAccentColor()

        // Or use an exact custom brand ARGB hex color:
        // theme.setAccentPreset(AccentPreset.CUSTOM);
        // theme.setCustomAccentColor(0xFF7C5CFF);

        // 2. Glass surface & backdrop
        theme.setGlassSurface(GlassSurfacePreset.MIDNIGHT);
        theme.setGlassOpacityScale(1.02f);    // clamped 0.55 - 1.20
        theme.setCardFrostScale(1.08f);       // clamped 0.55 - 1.50
        theme.setBackdropScrimBase(96.0f);    // clamped 0.0 - 175.0
        theme.setBlurEnabled(true);

        // 3. Borders, corners, and glow
        theme.setBorderStyle(BorderStyle.GLOW);
        theme.setCornerRadiusScale(1.10f);    // clamped 0.35 - 1.50
        theme.setActiveGlowScale(0.85f);      // clamped 0.0 - 1.35

        // 4. Typography gradient & motion feel
        theme.setFontGradientStyle(FontGradientStyle.AURORA);
        theme.setGradientStrength(1.0f);      // clamped 0.0 - 1.50
        theme.setMotionCurve(MotionCurve.SPRING);
        theme.setAnimationSpeedScale(1.10f);  // clamped 0.35 - 2.25
        theme.setUiSizeScale(0.96f);          // clamped 0.65 - 1.25

        // 5. Toasts & hover tooltips
        theme.setToastsEnabled(true);
        theme.setTooltipsEnabled(true);

        // Publish as the active global theme context
        NightThemeContext.setCurrent(theme);
        return theme;
    }
}
```

### Preset Enum Reference

| Enum | Available Constants |
| --- | --- |
| `AccentPreset` | `OCEAN_SKY`, `EMERALD`, `ROSE_PINK`, `AMETHYST`, `AMBER_GOLD`, `CRIMSON`, `ICE_CYAN`, `CUSTOM` |
| `GlassSurfacePreset` | `OBSIDIAN`, `SLATE`, `MIDNIGHT`, `GLACIER`, `GRAPHITE`, `AMOLED` |
| `BorderStyle` | `SUBTLE`, `ACCENT`, `CRISP`, `MINIMAL`, `GLOW` |
| `FontGradientStyle` | `PEARL`, `AURORA`, `CHAMPAGNE`, `PLATINUM`, `MONOCHROME` |
| `MotionCurve` | `LINEAR`, `SPRING`, `EASE`, `SNAPPY` |
| `NightLayoutStyle` | `CLASSIC` (slim icon rail + top tabs), `CLIENT` (full sidebar + filter pills) |
| `NightCardStyle` | `AUTO` (matches layout), `DETAILED`, `CLIENT_TILE` |

{% hint style="info" %}
`NightApp` calls `theme.configureDefaultLayout(layoutStyle, cardStyle)` internally, so when a user clicks **Reset Theme** (`theme.resetDefaults()`), the theme resets back to the default `NightLayoutStyle` and `NightCardStyle` you configured for your app.
{% endhint %}

## Embedding `NightThemeStudio` Manually

If you are building your own `NightCatalog` + `NightScreen` without `NightApp` (or want full control over where the Settings category appears and what happens on every theme change), call `NightThemeStudio.createSettingsCategory(...)` directly and append it via `addCategory(...)` or `catalog.appendCategory(...)`:

```java
package com.example.mymod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.NightLib;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.audio.StudioSoundSink;
import dev.nightlib.bind.NightKeybindManager;
import dev.nightlib.hud.NightHudManager;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightCategory;
import dev.nightlib.notify.NightNotificationConfig;
import dev.nightlib.notify.NightNotificationOverlay;
import dev.nightlib.persist.NightConfigStore;
import dev.nightlib.screen.NightNavigationMemory;
import dev.nightlib.screen.NightScreen;
import dev.nightlib.screen.NightUiConfig;
import dev.nightlib.theme.AccentPreset;
import dev.nightlib.theme.GlassSurfacePreset;
import dev.nightlib.theme.MutableNightTheme;
import dev.nightlib.theme.NightLayoutStyle;
import dev.nightlib.theme.NightThemeContext;
import dev.nightlib.theme.NightThemeStudio;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

public final class EmbeddedStudioMod implements ClientModInitializer {
    private static NightUiConfig uiConfig;

    @Override
    public void onInitializeClient() {
        MutableNightTheme theme = new MutableNightTheme(NightLayoutStyle.CLASSIC);
        theme.setAccentPreset(AccentPreset.ICE_CYAN);
        theme.setGlassSurface(GlassSurfacePreset.SLATE);

        StudioSoundSink sounds = new StudioSoundSink();
        NightThemeStudio.StudioBindingState studioState = new NightThemeStudio.StudioBindingState();
        NightNavigationMemory navMemory = new NightNavigationMemory();
        NightConfigStore configStore = new NightConfigStore("embedded-studio");

        Runnable onStudioSync = () -> {
            NightThemeContext.setCurrent(theme);
            if (studioState.autoSave) {
                configStore.save();
            }
        };

        // Generate the complete Settings category (Appearance, Layout, General)
        NightCategory settingsCategory = NightThemeStudio.createSettingsCategory(
            "my_settings",
            theme,
            sounds,
            studioState,
            configStore,
            navMemory,
            onStudioSync,
            true // allowLayoutSwitch: set false to lock your mod to CLASSIC or CLIENT
        );

        NightCatalog catalog = NightCatalog.builder()
            .category("gameplay", "Gameplay", LucideIcon.ZAP, cat -> cat
                .group("Mod")
                .tab("main", "Main", tab -> tab
                    .card("auto_tool", "Auto Tool", LucideIcon.GAVEL, card -> card
                        .subtitle("Selects the best hotbar tool for mined blocks"))
                )
            )
            .addCategory(settingsCategory)
            .build();

        NightKeybindManager keybinds = new NightKeybindManager(catalog);
        NightHudManager hudManager = new NightHudManager(() -> theme);
        NightNotificationOverlay notifications = new NightNotificationOverlay(new NightNotificationConfig(
            () -> studioState.notificationsEnabled,
            () -> studioState.notificationLayout,
            () -> studioState.notificationDuration,
            () -> theme,
            sounds,
            scr -> scr instanceof NightScreen
        ));

        configStore.bind(catalog, keybinds, hudManager, navMemory);
        configStore.load();

        NightThemeContext.setCurrent(theme);
        NightLib.registerKeybindManager(keybinds);
        NightLib.registerHudManager(hudManager);
        NightLib.registerNotificationOverlay(notifications);

        uiConfig = NightUiConfig.builder(catalog)
            .title("Custom Studio")
            .theme(theme)
            .sounds(sounds)
            .keybinds(keybinds)
            .hudManager(hudManager)
            .notifications(notifications)
            .navigationMemory(navMemory)
            .smartEscape(() -> studioState.smartEscape)
            .showSaveButton(true)
            .onSave(configStore::save)
            .onAutoSave(() -> {
                if (studioState.autoSave) {
                    configStore.save();
                }
            })
            .isToggleCloseKey(ev -> ev.key() == InputConstants.KEY_RSHIFT)
            .build();
    }

    public static void openMenu() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && uiConfig != null) {
            mc.gui.setScreen(new NightScreen(uiConfig));
        }
    }
}
```

## Building a Slim Custom Theme Tab (Cherry-Picked Controls)

If you want only a few theme options inside your own existing settings tab (instead of the entire 3-tab `NightThemeStudio` category), build cards directly against `MutableNightTheme` and call `NightThemeContext.setCurrent(theme)` when values change:

```java
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.model.NightCatalogBuilder;
import dev.nightlib.model.NightHeaderAccessory;
import dev.nightlib.theme.AccentPreset;
import dev.nightlib.theme.GlassSurfacePreset;
import dev.nightlib.theme.MutableNightTheme;
import dev.nightlib.theme.NightThemeContext;

import java.util.List;

public final class SlimThemeTab {
    public static void addThemeCards(
        NightCatalogBuilder.TabBuilder tab,
        MutableNightTheme theme,
        Runnable onSave
    ) {
        Runnable sync = () -> {
            NightThemeContext.setCurrent(theme);
            if (onSave != null) {
                onSave.run();
            }
        };

        tab.card("slim_theme", "Mod Appearance", LucideIcon.PALETTE, card -> {
            card.subtitle("Accent colour and glass backdrop")
                .toggleable(false)
                .headerAccessory(NightHeaderAccessory.dualColorSwatch(
                    t -> new int[]{t.accentColor(), t.secondaryAccentColor()}
                ));

            card.select(
                "slim_accent", "Accent Preset",
                List.of("Blue", "Mint", "Rose", "Violet", "Amber", "Red", "Cyan", "Custom"),
                theme.accentPreset().ordinal(),
                LucideIcon.PALETTE, "Choose a preset or Custom.",
                idx -> {
                    theme.setAccentPreset(AccentPreset.fromIndex(idx));
                    sync.run();
                }
            );

            card.color(
                "slim_custom_hex", "Custom Hex", theme.accentColor(), false,
                LucideIcon.DROPLET, "Used when Accent Preset is Custom.",
                argb -> {
                    theme.setAccentPreset(AccentPreset.CUSTOM);
                    theme.setCustomAccentColor(argb);
                    sync.run();
                }
            ).visibleWhen(() -> theme.accentPreset() == AccentPreset.CUSTOM);

            card.select(
                "slim_surface", "Glass Surface",
                List.of("Obsidian", "Slate", "Midnight", "Frost", "Graphite", "Pitch Black"),
                theme.glassSurface().ordinal(),
                LucideIcon.LAYERS, "Window background glass tone.",
                idx -> {
                    theme.setGlassSurface(GlassSurfacePreset.fromIndex(idx));
                    sync.run();
                }
            );

            card.slider(
                "slim_radius", "Corner Rounding", theme.cornerRadiusScale() * 100f,
                40f, 145f, 5f, "%", 0,
                LucideIcon.BOX, "Corner radius multiplier.",
                pct -> {
                    theme.setCornerRadiusScale(pct / 100f);
                    sync.run();
                }
            );

            card.toggle(
                "slim_blur", "Background Blur", theme.blurEnabled(),
                LucideIcon.EYE, "Blurs the world behind the menu.",
                enabled -> {
                    theme.setBlurEnabled(enabled);
                    sync.run();
                }
            );
        });
    }
}
```

{% hint style="success" %}
`NightApp.Builder#includeSettingsStudio(false)` suppresses the automatic `Settings` category cleanly when you supply your own slim theme tab like the one above.
{% endhint %}
