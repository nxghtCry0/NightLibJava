---
description: Build and register a complete working Fabric mod menu with NightApp, NightCatalog, NightCatalogBuilder, and NightScreen in under 5 minutes.
---

# Quick Start

This walkthrough builds a complete, working client mod integration using `NightCatalog`, `NightCatalogBuilder`, `NightApp`, and `NightScreen`. When you finish, pressing **Right Shift** in-game opens your glass menu with working toggles, sliders, choices, keybinds, notifications, an overview dashboard, theme customization, and automatic JSON saving.

## 1. Create Your Client Entrypoint

Create a `ClientModInitializer` that builds a `NightCatalog` and registers a `NightApp`:

```java
package com.example.mymod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.NightApp;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.asset.NightIcon;
import dev.nightlib.bind.BindMode;
import dev.nightlib.hud.NightHudElement;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightControl;
import dev.nightlib.theme.NightLayoutStyle;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.world.item.Items;

import java.util.List;

public final class MyModClient implements ClientModInitializer {
    private static NightApp app;
    private static NightCatalog catalog;

    @Override
    public void onInitializeClient() {
        catalog = NightCatalog.builder()
            .category("movement", "Movement", LucideIcon.FEATHER, cat -> {
                cat.group("Gameplay");

                cat.tab("core", "Core", LucideIcon.ZAP, tab -> {
                    tab.card("auto_sprint", "Auto Sprint", LucideIcon.FEATHER, card -> card
                        .subtitle("Hold forward to sprint automatically")
                        .summary("Keeps your player sprinting without holding the sprint key.")
                        .enabled(true)
                        .pinned(true)
                        .toggle("sprint_omni", "Sprint in Water", false, LucideIcon.DROPLET,
                            "Continue sprinting while swimming.", null)
                    );

                    tab.card("camera_zoom", "Camera Zoom", NightIcon.ofItem(Items.SPYGLASS), card -> {
                        NightControl.Slider zoomFactor = card.slider(
                            "zoom_factor", "Zoom Factor", 4.0f, 1.5f, 10.0f, 0.5f,
                            "x", 1, LucideIcon.SEARCH, "Target FOV magnification.", null
                        );

                        card.subtitle("Smooth magnification without overlay")
                            .summary("Tap your bound key to toggle zoom, or hold it to peek.")
                            .defaultBindMode(BindMode.AUTO)
                            .quickControl(zoomFactor)
                            .choice("Smooth", LucideIcon.FEATHER, "Dampens camera movement.")
                            .choice("Instant", LucideIcon.ZAP, "Snaps immediately to target FOV.");
                    });
                });
            })
            .category("visuals", "Visuals", LucideIcon.EYE, cat -> {
                cat.group("Gameplay");

                cat.tab("world", "World", LucideIcon.SUN, tab -> {
                    tab.card("fullbright", "Fullbright", LucideIcon.SUN, card -> card
                        .subtitle("Brightens caves and night time")
                        .summary("Raises effective lighting underground.")
                        .slider("fb_level", "Brightness", 100f, 25f, 100f, 5f,
                            "%", 0, LucideIcon.SUN, "Target brightness percentage.", null)
                    );
                });
            })
            .build();

        app = NightApp.builder("my_mod", "My Mod")
            .openKey(InputConstants.KEY_RSHIFT)
            .layoutStyle(NightLayoutStyle.CLIENT)
            .sidebarBrandTitle("MY MOD")
            .sidebarSubtitle("v1.0.0")
            .catalog(catalog)
            .searchPrompts(List.of("Search modules..."))
            .hudElement(NightHudElement.watermark("my_watermark", () -> "My Mod", LucideIcon.SPARKLES))
            .hudElement(NightHudElement.activeCardsList("my_active_list", catalog))
            .register();

        // Example: read NightCatalog state from your mod's game loop
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) {
                return;
            }
            if (catalog.isEnabled("auto_sprint") && mc.options.keyUp.isDown()) {
                if (!mc.player.isInWater() || catalog.getBool("sprint_omni", false)) {
                    mc.player.setSprinting(true);
                }
            }
        });
    }

    public static NightApp app() {
        return app;
    }

    public static NightCatalog catalog() {
        return catalog;
    }
}
```

## 2. What `NightApp.Builder#register()` Wired For You

That single `NightApp.builder(...).register()` call automatically configured and connected all of NightLib's subsystems:

1. **Menu Open Hotkey** — `KeyboardHandlerMixin` -> `NightLibClient.onKeyInput(...)` watches for `openKey` (`InputConstants.KEY_RSHIFT` by default) when no screen is open and calls `app.openScreen()`. Pressing the same key again while `NightScreen` is open (and not typing/binding) closes it smoothly.
2. **Built-in Settings Studio** — Because `includeSettingsStudio` defaults to `true`, NightLib appended a **Settings** category (`id = "settings"`, group `"Personalisation"`) containing live controls for accent colors, glass surfaces, typography, borders, layout switching, animations, notifications, audio profiles, and saved config profiles.
3. **Overview Dashboard** — Because `includeOverview` defaults to `true`, clicking the player avatar opens `NightClientOverview`, displaying session coordinates, distance/biomes/activity/world-time stats, pinned & active cards, recent activity, and quick actions.
4. **Keybinds, Audio, & Notifications** — Toggling any card in the UI or via keybind plays a toggle chime (`StudioSoundSink`), records an activity entry in `NightSessionTracker`, pushes an animated `NightNotificationOverlay` alert, and auto-saves.
5. **Automatic Persistence** — `NightConfigStore` binds your catalog, keybinds, HUD elements, and window geometry to `<minecraft>/config/my_mod.json`, loads any existing config immediately during construction, and auto-saves whenever settings change.

## 3. Reading & Updating Values at Runtime

`NightCatalog` provides typed getters and setters indexed by card or control ID:

```java
// Card toggle state
boolean sprintOn = catalog.isEnabled("auto_sprint");
catalog.setEnabled("auto_sprint", true);          // notifies listeners, sound, & notification
catalog.setEnabled("auto_sprint", false, false);  // silent update (no sound or toast)

// Control values (with safe fallbacks)
boolean swimSprint = catalog.getBool("sprint_omni", false);
float zoom = catalog.getFloat("zoom_factor", 4.0f);
int brightness = catalog.getInt("fb_level", 100);
int modeIndex = catalog.getChoice("camera_zoom", 0); // 0 = Smooth, 1 = Instant

// Programmatic notifications
app.notifications().pushInfo("Preset Loaded", "Switched to exploration profile.");
app.notifications().pushWarning("Low Durability", "Check your armor pieces.");
```

## 4. Opening `NightScreen` or the HUD Editor Programmatically

You can open your mod's menu or HUD editor from a command, Mod Menu integration, or custom keybind at any time:

```java
// Open via NightApp convenience methods
app.openScreen();
app.openHudEditor();

// Or construct a NightScreen directly (useful for Mod Menu config screen factories)
NightScreen screen = app.createScreen();
```

{% hint style="success" %}
If you need lower-level control over `NightUiConfig` (for example, custom `resizeBounds(...)`, `onUnhandledKeyPressed(...)`, or `defaultFooterHint(...)`) while keeping all of `NightApp`'s automatic wiring, pass `.customizeUiConfig(cfg -> ...)` to `NightApp.builder(...)`.
{% endhint %}

## 5. Run & Test

Launch the Fabric client and join a world:

- Press **Right Shift** to open `My Mod`.
- Click a card to toggle it, or **right-click** a card to open its full detail view (`NightDetailView`).
- Hover a card and click its **pin** icon to pin it to the **Pinned** filter and Overview dashboard.
- Click the keybind pill on any toggleable card to assign a key or mouse button (`MB3+`), and **right-click** the bind pill to switch between **Toggle**, **Hold**, and **Auto**.
- Click **Edit HUD** in the sidebar to drag, snap, resize (scroll), or right-click HUD widgets to inspect their opacity and custom settings.

## Next Steps

- Learn how all pieces fit together in [Architecture](architecture.md).
- Explore every built-in pattern in the [Showcase Walkthrough](showcase-walkthrough.md).
- Read [Catalogs & Layout](../guides/catalogs-and-layout.md) and [Controls & Bindings](../guides/controls-and-bindings.md) to master every widget and layout option.
