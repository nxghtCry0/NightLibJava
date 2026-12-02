---
description: Wire in-game keyboard and mouse binds (Toggle, Hold, Auto) with NightKeybindManager and fire animated glass toasts with NightNotificationOverlay.
---

# Keybinds & Notifications

NightLib pairs an input-binding engine (`NightKeybindManager`, `NightInputBind`, `BindMode`) with an animated glass toast overlay (`NightNotificationOverlay`). Both plug into NightLib's built-in mixins (`KeyboardHandlerMixin`, `MouseHandlerMixin`, `HudMixin`) so they work immediately during gameplay without custom mixins in your mod.

## Understanding `BindMode`

Every bindable card (or sub-control keybind target) uses one of three modes from `dev.nightlib.bind.BindMode`:

| `BindMode` | Short Tag | Behavior in `NightKeybindManager` |
| --- | --- | --- |
| `BindMode.TOGGLE` | `T` | Press once to turn on; press again to turn off. (Default for toggleable cards.) |
| `BindMode.HOLD` | `H` | Turns on on key/button `PRESS`; turns off on `RELEASE`. |
| `BindMode.AUTO` | `A` | Hybrid mode with a 220 ms hold threshold: quick tap toggles state; holding >= 220 ms turns the card off automatically on release. |

{% hint style="info" %}
In `NightScreen`, players can **left-click** a card's bind pill to listen for a new key or mouse button (Middle Click or `MB4`–`MB8`; `Escape`/`Backspace`/`Delete` clears the bind), and **right-click** the bind pill to open `NightBindSettingsModal` and switch between `TOGGLE`, `HOLD`, and `AUTO`.
{% endhint %}

## Wiring Default Keybinds & Toasts Inside `NightApp`

When you use `NightApp`, `app.keybinds()` and `app.notifications()` are already created, bound to your catalog, saved to disk, and connected to card toggle notifications. You can pre-assign default binds after registration (if none were loaded from disk) and push custom alerts at any time:

```java
package com.example.mymod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.NightApp;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.bind.BindMode;
import dev.nightlib.bind.NightInputBind;
import dev.nightlib.bind.NightKeybindManager;
import dev.nightlib.notify.NightNotificationKind;
import dev.nightlib.notify.NightNotificationOverlay;
import net.fabricmc.api.ClientModInitializer;

public final class BindsAndToastsAppMod implements ClientModInitializer {
    private static NightApp app;

    @Override
    public void onInitializeClient() {
        app = NightApp.builder("binds-demo", "Binds Demo")
            .openKey(InputConstants.KEY_RSHIFT)
            .catalog(catalog -> catalog
                .category("controls", "Controls", LucideIcon.MOUSE, cat -> cat
                    .tab("main", "Gameplay", tab -> {
                        // TOGGLE card (defaultBindMode defaults to BindMode.TOGGLE)
                        tab.card("fullbright", "Fullbright", LucideIcon.SUN, card -> card
                            .subtitle("Press once to toggle cave lighting")
                            .defaultBindMode(BindMode.TOGGLE));

                        // HOLD card: active only while the bound key/button is held down
                        tab.card("freelook", "Freelook", LucideIcon.EYE, card -> card
                            .subtitle("Hold to rotate camera without turning player")
                            .defaultBindMode(BindMode.HOLD));

                        // AUTO card: quick tap toggles, long hold acts as hold-to-use
                        tab.card("zoom", "Camera Zoom", LucideIcon.SEARCH, card -> card
                            .subtitle("Tap to lock zoom or hold for quick peek")
                            .defaultBindMode(BindMode.AUTO));

                        // Action card (non-toggleable, explicitly bindable): runs onAction on client tick!
                        tab.card("quick_screenshot", "Quick Bookmark", LucideIcon.PIN, card -> card
                            .subtitle("Saves your current coordinates to activity log")
                            .toggleable(false)
                            .bindable(true)
                            .actionLabel("Save")
                            .onAction(() -> {
                                if (app != null) {
                                    app.notifications().push(
                                        "Bookmark Saved",
                                        "SAVED",
                                        "Recorded current position",
                                        LucideIcon.PIN_FILLED,
                                        NightNotificationKind.ACTION,
                                        false
                                    );
                                    app.sounds().playNotify();
                                }
                            }));

                        // Sub-control keybind inside a card detail view
                        tab.card("waypoints", "Waypoints", LucideIcon.COMPASS, card -> {
                            card.subtitle("Manage custom world markers")
                                .toggleable(false);
                            card.keybind(
                                "wp_quick_add",
                                "Quick Add Key",
                                "quick_screenshot", // binds the same targetId in NightKeybindManager
                                false,
                                LucideIcon.MOUSE,
                                "Shortcut to trigger Quick Bookmark.",
                                (bind, mode) -> {
                                    if (app != null) {
                                        app.notifications().pushInfo(
                                            "Keybind Updated",
                                            bind.isBound() ? ("Assigned " + bind.formatLabel()) : "Cleared bind"
                                        );
                                    }
                                }
                            );
                        });
                    })
                )
            )
            .register();

        // Assign defaults ONLY if the user has not bound them yet (config was already loaded)
        NightKeybindManager kb = app.keybinds();
        if (!kb.getBind("fullbright").isBound()) {
            kb.setBind("fullbright", NightInputBind.key(InputConstants.KEY_G));
            kb.setBindMode("fullbright", BindMode.TOGGLE);
        }
        if (!kb.getBind("freelook").isBound()) {
            // Modifier combo example: Left Alt + V (or single key / mouse button)
            kb.setBind("freelook", NightInputBind.key(InputConstants.KEY_V, NightInputBind.MOD_ALT));
            kb.setBindMode("freelook", BindMode.HOLD);
        }
        if (!kb.getBind("zoom").isBound()) {
            // Side mouse button bind (MB4 / MB5 / Middle Click supported in-game)
            kb.setBind("zoom", NightInputBind.mouse(InputConstants.MOUSE_BUTTON_4));
            kb.setBindMode("zoom", BindMode.AUTO);
        }
    }

    public static void pushCustomAlerts() {
        NightNotificationOverlay notify = app.notifications();
        notify.pushInfo("Sync Complete", "Loaded 3 server presets");
        notify.pushWarning("Low Durability", "Helmet is below 15%");
        notify.pushError("Connection Lost", "Could not reach remote profile");
    }
}
```

{% hint style="warning" %}
`NightKeybindManager#handleInGameInput` intentionally ignores left click (`MOUSE_BUTTON_LEFT`) and right click (`MOUSE_BUTTON_RIGHT`) so you cannot accidentally break normal block breaking or item use. Middle click (`MOUSE_BUTTON_MIDDLE`) and extra mouse buttons (`MOUSE_BUTTON_4` and above, including `MOUSE_BUTTON_4`–`MOUSE_BUTTON_8`) work for in-game mouse binds.
{% endhint %}

## Standalone Wiring (Without `NightApp`)

If you assemble `NightCatalog`, `NightKeybindManager`, `NightNotificationOverlay`, and `NightUiConfig` yourself, register the standalone managers with `NightLib` so NightLib's mixins dispatch inputs and render toasts automatically:

```java
package com.example.mymod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.NightLib;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.audio.StudioSoundSink;
import dev.nightlib.bind.BindMode;
import dev.nightlib.bind.NightInputBind;
import dev.nightlib.bind.NightKeybindManager;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.notify.NightNotificationConfig;
import dev.nightlib.notify.NightNotificationLayout;
import dev.nightlib.notify.NightNotificationOverlay;
import dev.nightlib.screen.NightScreen;
import dev.nightlib.screen.NightUiConfig;
import dev.nightlib.theme.MutableNightTheme;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

public final class StandaloneBindsMod implements ClientModInitializer {
    private static NightCatalog catalog;
    private static NightKeybindManager keybinds;
    private static NightNotificationOverlay notifications;
    private static NightUiConfig uiConfig;

    @Override
    public void onInitializeClient() {
        MutableNightTheme theme = new MutableNightTheme();
        StudioSoundSink sounds = new StudioSoundSink();

        catalog = NightCatalog.builder()
            .category("tools", "Tools", LucideIcon.ZAP, cat -> cat
                .tab("main", "Main", tab -> {
                    tab.card("night_vision", "Night Vision", LucideIcon.EYE, card -> card
                        .subtitle("Toggle client brightness boost")
                        .defaultBindMode(BindMode.TOGGLE));

                    tab.card("sneak_hold", "Safe Walk", LucideIcon.SHIELD, card -> card
                        .subtitle("Active only while holding key")
                        .defaultBindMode(BindMode.HOLD));
                })
            )
            .build();

        // 1. Configure notification overlay
        NightNotificationConfig notifConfig = new NightNotificationConfig(
            () -> true,                              // enabled supplier
            () -> NightNotificationLayout.TOP_RIGHT, // screen corner / layout
            () -> 2.5,                               // duration in seconds (clamped 1.0 - 6.0)
            () -> theme,                             // theme supplier
            sounds,                                  // sound sink
            screen -> screen instanceof NightScreen  // suppress HUD toast when NightScreen draws it inside the panel
        );
        notifications = new NightNotificationOverlay(notifConfig);

        // 2. Create and configure keybind manager
        keybinds = new NightKeybindManager(catalog);
        keybinds.setIgnoredKeyPredicate(keyCode -> keyCode == InputConstants.KEY_RSHIFT);
        keybinds.setBind("night_vision", NightInputBind.key(InputConstants.KEY_N));
        keybinds.setBind("sneak_hold", NightInputBind.key(InputConstants.KEY_C));
        keybinds.setBindMode("sneak_hold", BindMode.HOLD);

        // 3. Fire toasts + sound whenever a card toggles via keybind OR UI click
        catalog.setOnCardToggleListener((card, enabled, notify) -> {
            if (!notify) {
                return;
            }
            sounds.playToggle(enabled);
            NightInputBind bind = keybinds.getBind(card.id());
            String suffix = bind.isBound() ? (" • " + bind.formatLabel()) : "";
            notifications.pushToggle(
                card.title(),
                (enabled ? "Enabled" : "Disabled") + suffix,
                card.icon(),
                enabled
            );
        });

        // 4. Register standalone managers with NightLib so mixins tick & render them
        NightLib.registerKeybindManager(keybinds);
        NightLib.registerNotificationOverlay(notifications);

        // 5. Pass both into NightUiConfig so NightScreen displays bind pills & in-panel toasts
        uiConfig = NightUiConfig.builder(catalog)
            .title("Standalone Binds")
            .theme(theme)
            .sounds(sounds)
            .keybinds(keybinds)
            .notifications(notifications)
            .isToggleCloseKey(ev -> ev.key() == InputConstants.KEY_RSHIFT)
            .isCancelBindKey(code -> code == InputConstants.KEY_RSHIFT)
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

## Notification Reference

### `NightNotificationLayout` Values

- `NightNotificationLayout.BOTTOM_RIGHT` — stacked cards in the bottom-right corner (default).
- `NightNotificationLayout.TOP_RIGHT` — top-down stack in the top-right corner.
- `NightNotificationLayout.TOP_LEFT` — top-down stack in the top-left corner.
- `NightNotificationLayout.BOTTOM_LEFT` — bottom-up stack in the bottom-left corner.
- `NightNotificationLayout.CENTER` — centered horizontally above the hotbar.
- `NightNotificationLayout.COMPACT` — compact single-line toast cards (`158 × 26`) without subtitles.

### `NightNotificationKind` Status Colors

| `NightNotificationKind` | Theme Accent Used | Convenience Helper |
| --- | --- | --- |
| `ENABLED` | `theme.accentColor()` | `pushToggle(title, subtitle, icon, true)` |
| `DISABLED` | `theme.dangerColor()` | `pushToggle(title, subtitle, icon, false)` |
| `INFO` | `theme.accentColor()` | `pushInfo(title, subtitle)` |
| `WARNING` | `theme.warningColor()` | `pushWarning(title, subtitle)` |
| `ERROR` | `theme.dangerColor()` | `pushError(title, subtitle)` |
| `ACTION` | `theme.secondaryAccentColor()` | `push(title, tag, subtitle, icon, NightNotificationKind.ACTION, false)` |

{% hint style="success" %}
Pass `dedupeToggle = true` to `push(...)` (which `pushToggle(...)` already does) so rapidly toggling a feature replaces its previous ON/OFF toast instead of filling the 5-toast queue with duplicates.
{% endhint %}
