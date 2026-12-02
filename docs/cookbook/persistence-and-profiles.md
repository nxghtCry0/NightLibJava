---
description: Save and load card states, control values, keybinds, HUD layouts, themes, and named profiles with NightConfigStore, NightStatePersistence, and NightCatalogSnapshot.
---

# Persistence & Profiles

NightLib provides a JSON persistence pipeline built around three classes in `dev.nightlib.persist`:

- `NightCatalogSnapshot` — the serializable data container (schema version `2`).
- `NightStatePersistence` — pure `capture(...)` and `apply(...)` functions that snapshot or restore `NightCatalog`, `NightKeybindManager`, `NightHudManager`, and `NightNavigationMemory`.
- `NightConfigStore` — file manager that writes the main config to `<fabricConfigDir>/<appId>.json` and named profiles to `<fabricConfigDir>/<appId>-profiles/<name>.json`.

## What Is Saved Automatically

When `NightStatePersistence.capture(catalog, keybinds, hudManager, navMemory)` runs, it records:

| Snapshot Field | Source |
| --- | --- |
| `cards`, `pinnedCards`, `choices` | Enabled state of toggleable cards, pinned flags, and selected `NightChoice` index |
| `toggles`, `sliders`, `ranges`, `selects`, `texts`, `colors` | Every control in `NightCatalog` **plus** every custom setting registered on `NightHudElement` instances |
| `keybinds` | Every bound key/mouse input (`mouse`, `code`, `modifiers`) and non-default `BindMode` |
| `hudElements` | Each HUD element's `anchor`, `offsetX`, `offsetY`, `scale`, `opacity`, and `enabled` flag |
| `panelWidth`, `panelHeight`, `windowOffsetX`, `windowOffsetY` | Window geometry remembered by `NightNavigationMemory` |
| `customData` | `Map<String, String>` for any extra mod or standalone theme data via `onCaptureExtra` / `onApplyExtra` |

{% hint style="info" %}
**How themes are persisted:** When you use `NightApp` with `includeSettingsStudio(true)` (the default), `NightThemeStudio` registers its appearance, sound, and alert controls inside your `NightCatalog`. Because `NightStatePersistence.apply(...)` restores those catalog controls and invokes their change callbacks, your `MutableNightTheme` and `StudioSoundSink` are saved and restored automatically with zero extra code.

If you **disable** `NightThemeStudio` (`includeSettingsStudio(false)`) or use a standalone `NightConfigStore`, save theme fields explicitly through `onCaptureExtra` / `onApplyExtra` into `snap.customData` as shown below.
{% endhint %}

## Complete Recipe: `NightConfigStore` + Profiles + Custom Theme Data

This recipe wires a standalone `NightConfigStore`, persists a custom `MutableNightTheme` and mod metadata via `snap.customData`, and exposes named profile actions (`saveProfile`, `loadProfile`, `deleteProfile`, `listProfiles`) directly inside your GUI.

```java
package com.example.mymod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.NightLib;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.audio.StudioSoundSink;
import dev.nightlib.bind.NightKeybindManager;
import dev.nightlib.hud.NightHudElement;
import dev.nightlib.hud.NightHudManager;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.persist.NightCatalogSnapshot;
import dev.nightlib.persist.NightConfigStore;
import dev.nightlib.screen.NightNavigationMemory;
import dev.nightlib.screen.NightScreen;
import dev.nightlib.screen.NightUiConfig;
import dev.nightlib.theme.AccentPreset;
import dev.nightlib.theme.BorderStyle;
import dev.nightlib.theme.GlassSurfacePreset;
import dev.nightlib.theme.MutableNightTheme;
import dev.nightlib.theme.NightThemeContext;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

import java.util.List;

public final class PersistenceRecipeMod implements ClientModInitializer {
    private static NightCatalog catalog;
    private static NightKeybindManager keybinds;
    private static NightHudManager hudManager;
    private static NightNavigationMemory navMemory;
    private static MutableNightTheme theme;
    private static NightConfigStore configStore;
    private static NightUiConfig uiConfig;

    private static String activeProfile = "survival";
    private static int launchCount = 0;

    @Override
    public void onInitializeClient() {
        theme = new MutableNightTheme();
        StudioSoundSink sounds = new StudioSoundSink();
        navMemory = new NightNavigationMemory();

        // 1. Build catalog with profile management controls
        catalog = NightCatalog.builder()
            .category("features", "Features", LucideIcon.ZAP, cat -> cat
                .tab("main", "Main", tab -> {
                    tab.card("fast_place", "Fast Place", LucideIcon.CUBOID, card -> {
                        card.subtitle("Reduces block placement delay");
                        card.slider("fast_place_delay", "Tick Delay", 1f, 0f, 4f, 1f, "t", 0, LucideIcon.CLOCK, "Delay in ticks.", null);
                    });
                    tab.card("reach_display", "Speed Meter", LucideIcon.GAUGE, card -> card
                        .subtitle("Tracks horizontal travel velocity")
                        .enabled(true));
                })
            )
            .category("profiles", "Profiles", LucideIcon.SAVE, cat -> cat
                .tab("manage", "Profiles", tab -> {
                    tab.card("profile_manager", "Named Profiles", LucideIcon.SAVE, card -> {
                        card.subtitle("Switch between saved mod setups")
                            .summary("Profiles are stored as JSON files inside config/mymod-profiles/.")
                            .toggleable(false);

                        card.text(
                            "profile_name_input", "Profile Name", activeProfile,
                            "survival, pvp, builder", 28, false,
                            LucideIcon.TAG, "Filename for saving or loading a profile.",
                            name -> activeProfile = name
                        ).fullWidth(true);

                        card.action(
                            "profile_save_btn", "Save Profile", "Save", "Profile saved",
                            false, LucideIcon.SAVE, "Writes current state to config/mymod-profiles/<name>.json.",
                            () -> configStore.saveProfile(activeProfile)
                        );
                        card.action(
                            "profile_load_btn", "Load Profile", "Load", "Profile loaded",
                            false, LucideIcon.LOG_IN, "Loads profile and makes it the active config.",
                            () -> configStore.loadProfile(activeProfile)
                        );
                        card.action(
                            "profile_delete_btn", "Delete Profile", "Delete", "Profile deleted",
                            true, LucideIcon.DANGER, "Click twice to permanently delete this profile file.",
                            () -> configStore.deleteProfile(activeProfile)
                        ).fullWidth(true);
                    });
                })
            )
            .build();

        keybinds = new NightKeybindManager(catalog);
        hudManager = new NightHudManager(() -> theme)
            .register(NightHudElement.watermark("mymod_wm", () -> "MyMod", LucideIcon.SPARKLES));

        // 2. Bind NightConfigStore (writes to config/mymod.json and config/mymod-profiles/*.json)
        configStore = new NightConfigStore("mymod")
            .bind(catalog, keybinds, hudManager, navMemory)
            .onCaptureExtra(PersistenceRecipeMod::captureThemeAndMeta)
            .onApplyExtra(PersistenceRecipeMod::applyThemeAndMeta);

        // 3. Load saved state from disk BEFORE opening any screens
        configStore.load();
        launchCount++;
        configStore.save();

        // 4. Auto-save whenever keybinds or toggles change
        keybinds.setOnChanged(configStore::save);
        catalog.setOnCardToggleListener((card, enabled, notify) -> configStore.save());

        NightLib.registerKeybindManager(keybinds);
        NightLib.registerHudManager(hudManager);
        NightThemeContext.setCurrent(theme);

        uiConfig = NightUiConfig.builder(catalog)
            .title("MyMod")
            .theme(theme)
            .sounds(sounds)
            .keybinds(keybinds)
            .hudManager(hudManager)
            .navigationMemory(navMemory)
            .showSaveButton(true)
            .onSave(configStore::save)
            .onAutoSave(configStore::save)
            .isToggleCloseKey(ev -> ev.key() == InputConstants.KEY_RSHIFT)
            .build();
    }

    private static void captureThemeAndMeta(NightCatalogSnapshot snap) {
        snap.customData.put("theme.accentPreset", theme.accentPreset().name());
        snap.customData.put("theme.customAccentColor", Integer.toString(theme.customAccentColor()));
        snap.customData.put("theme.glassSurface", theme.glassSurface().name());
        snap.customData.put("theme.borderStyle", theme.borderStyle().name());
        snap.customData.put("theme.cornerRadiusScale", Float.toString(theme.cornerRadiusScale()));
        snap.customData.put("meta.launchCount", Integer.toString(launchCount));
    }

    private static void applyThemeAndMeta(NightCatalogSnapshot snap) {
        if (snap.customData == null) {
            return;
        }
        String presetName = snap.customData.get("theme.accentPreset");
        if (presetName != null) {
            try {
                theme.setAccentPreset(AccentPreset.valueOf(presetName));
            } catch (IllegalArgumentException ignored) {
            }
        }
        String customColor = snap.customData.get("theme.customAccentColor");
        if (customColor != null && theme.accentPreset() == AccentPreset.CUSTOM) {
            try {
                theme.setCustomAccentColor(Integer.parseInt(customColor));
            } catch (NumberFormatException ignored) {
            }
        }
        String surface = snap.customData.get("theme.glassSurface");
        if (surface != null) {
            try {
                theme.setGlassSurface(GlassSurfacePreset.valueOf(surface));
            } catch (IllegalArgumentException ignored) {
            }
        }
        String border = snap.customData.get("theme.borderStyle");
        if (border != null) {
            try {
                theme.setBorderStyle(BorderStyle.valueOf(border));
            } catch (IllegalArgumentException ignored) {
            }
        }
        String radius = snap.customData.get("theme.cornerRadiusScale");
        if (radius != null) {
            try {
                theme.setCornerRadiusScale(Float.parseFloat(radius));
            } catch (NumberFormatException ignored) {
            }
        }
        String launches = snap.customData.get("meta.launchCount");
        if (launches != null) {
            try {
                launchCount = Integer.parseInt(launches);
            } catch (NumberFormatException ignored) {
            }
        }
        NightThemeContext.setCurrent(theme);
    }

    public static List<String> availableProfiles() {
        return configStore != null ? configStore.listProfiles() : List.of();
    }

    public static void openMenu() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && uiConfig != null) {
            mc.gui.setScreen(new NightScreen(uiConfig));
        }
    }
}
```

## Using `NightConfigStore` with `NightApp`

If you already created a `NightApp`, you do not need a second `NightConfigStore`. Access the app's store directly via `app.configStore()`:

```java
// Attach extra customData hooks to a NightApp's built-in config store
app.configStore()
    .onCaptureExtra(snap -> snap.customData.put("mymod.lastServer", currentServerIp))
    .onApplyExtra(snap -> {
        if (snap.customData != null) {
            currentServerIp = snap.customData.getOrDefault("mymod.lastServer", "");
        }
    });

// Re-load once so your newly attached onApplyExtra hook runs against the saved file
app.configStore().load();

// Manage named profiles from anywhere (e.g., chat command or keybind)
app.configStore().saveProfile("pvp");
List<String> profiles = app.configStore().listProfiles();
app.configStore().loadProfile("pvp");
app.configStore().deleteProfile("old-backup");
```

{% hint style="success" %}
`NightConfigStore#loadProfile(String)` automatically calls `save()` after a successful load so the loaded profile becomes the active main config (`config/<appId>.json`) on the next game restart.
{% endhint %}

## In-Memory Snapshots & Undo / Clipboard Export

You can use `NightStatePersistence` and `NightCatalogSnapshot` directly with Gson without touching the filesystem — useful for Undo buffers or shareable preset strings:

```java
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.nightlib.NightApp;
import dev.nightlib.persist.NightCatalogSnapshot;
import dev.nightlib.persist.NightStatePersistence;

public final class SnapshotHelper {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static String exportToJson(NightApp app) {
        NightCatalogSnapshot snap = NightStatePersistence.capture(
            app.catalog(),
            app.keybinds(),
            app.hudManager(),
            app.navigationMemory()
        );
        return GSON.toJson(snap);
    }

    public static boolean importFromJson(NightApp app, String json) {
        NightCatalogSnapshot snap = GSON.fromJson(json, NightCatalogSnapshot.class);
        if (snap == null) {
            return false;
        }
        NightStatePersistence.apply(
            snap,
            app.catalog(),
            app.keybinds(),
            app.hudManager(),
            app.navigationMemory()
        );
        app.configStore().save();
        return true;
    }
}
```
