---
description: Display animated glass HUD and in-panel toast notifications with NightNotificationOverlay, NightNotificationConfig, NightNotificationKind, and NightNotificationLayout.
---

# Notifications

`NightNotificationOverlay` displays stacked, animated glass notification cards with icons, status tags, titles, subtitles, and shrinking lifetime progress bars. It renders on the live Minecraft HUD via `HudMixin`, and seamlessly transitions **inside** `NightScreen` whenever your mod's menu is open.

## Pushing Notifications

Every `NightApp` creates and registers a `NightNotificationOverlay` accessible via `app.notifications()`:

```java
NightNotificationOverlay notify = app.notifications();

// Convenience helpers
notify.pushInfo("Profile Loaded", "Switched to Survival layout");
notify.pushWarning("Low Durability", "Diamond Chestplate below 15%");
notify.pushError("Save Failed", "Could not write config file");
notify.pushToggle("Auto Sprint", "Enabled • R", LucideIcon.FEATHER, true);

// Full custom notification
notify.push(
    "Waypoint Saved",              // title
    "ACTION",                      // pill tag shown on top right
    "Overworld • 128, 64, -320",   // subtitle (hidden in COMPACT & inside-panel mode)
    LucideIcon.COMPASS,            // any NightIcon (Lucide, item, block, or texture)
    NightNotificationKind.ACTION,  // status color semantics
    false                          // dedupeToggle
);
```

### Automatic Toggle Notifications in `NightApp`
When a player toggles any `NightCard` (either inside `NightScreen` or via an in-game keybind), `NightApp`'s catalog listener automatically calls `notifications.pushToggle(...)`, appending the card's bound key label if assigned (e.g., `"Enabled • R"`).

### Stack Behavior & Deduplication
- **Maximum Stack Size:** Up to **5** notifications are active simultaneously; pushing a 6th evicts the oldest entry.
- **Toggle Deduplication:** Passing `dedupeToggle = true` (used by `pushToggle`) removes any existing `ENABLED` or `DISABLED` notification with the same `title`, preventing spam when a player rapidly toggles a module on and off.
- **Duration Clamping:** Duration is clamped to `1.0f–6.0f` seconds (default `2.2s`), with a `0.24s` slide-out fade animation and a smooth countdown bar along the bottom edge.
- **Management:** Call `notify.hasActiveNotifications()` to inspect state and `notify.clear()` to dismiss all active cards immediately.

## Notification Kinds (`NightNotificationKind`)

Each kind maps to a semantic color from the active `NightTheme`:

| Kind | Accent Color Source | Default Tag via Helper |
| --- | --- | --- |
| `ENABLED` | `theme.accentColor()` | `"ON"` (`pushToggle(..., true)`) |
| `DISABLED` | `theme.dangerColor()` | `"OFF"` (`pushToggle(..., false)`) |
| `ACTION` | `theme.secondaryAccentColor()` | Custom via `push(...)` |
| `INFO` | `theme.accentColor()` | `"INFO"` (`pushInfo`) |
| `WARNING` | `theme.warningColor()` | `"WARN"` (`pushWarning`) |
| `ERROR` | `theme.dangerColor()` | `"ERR"` (`pushError`) |

## Layout Positions (`NightNotificationLayout`)

`NightNotificationLayout` controls where HUD alerts stack and whether they use full two-line cards (`190 × 34px`) or slim single-line cards (`158 × 26px`):

| Constant | Display Name | Position & Stack Direction | Style |
| --- | --- | --- | --- |
| `BOTTOM_RIGHT` *(default)* | `"Bottom Right"` | Bottom-right corner (`14px` margin), stacks upward | Full (`190 × 34`) |
| `TOP_RIGHT` | `"Top Right"` | Top-right corner (`14px` margin), stacks downward | Full (`190 × 34`) |
| `TOP_LEFT` | `"Top Left"` | Top-left corner (`14px` margin), stacks downward | Full (`190 × 34`) |
| `BOTTOM_LEFT` | `"Bottom Left"` | Bottom-left corner (`14px` margin), stacks upward | Full (`190 × 34`) |
| `CENTER` | `"Centre"` | Horizontally centered `50px` above bottom edge, stacks upward (no horizontal slide) | Full (`190 × 34`) |
| `COMPACT` | `"Compact"` | Bottom-right corner (`14px` margin), stacks upward | Compact single-line (`158 × 26`) |

When rendered inside `NightScreen` via `renderInsidePanel(...)`, notifications automatically use a compact `164 × 28px` single-line card anchored `12px` from the bottom-right corner of the glass panel.

## Configuring a Standalone `NightNotificationOverlay`

`NightNotificationConfig` is an immutable record of live suppliers so settings changes take effect immediately without rebuilding the overlay:

```java
NightNotificationConfig config = new NightNotificationConfig(
    () -> myConfig.alertsEnabled,                   // BooleanSupplier enabled
    () -> myConfig.alertLayout,                     // Supplier<NightNotificationLayout>
    () -> myConfig.alertDurationSec,                // DoubleSupplier durationSeconds (1.0..6.0)
    () -> myTheme,                                  // Supplier<NightTheme>
    mySoundSink,                                    // NightSoundSink (nullable -> SILENT)
    screen -> screen instanceof NightScreen         // Predicate<Screen> suppressHudForScreen
);

NightNotificationOverlay overlay = new NightNotificationOverlay(config);

// Register with NightLib so HudMixin renders it automatically
NightLib.registerNotificationOverlay(overlay);
```

You can also start quickly with `NightNotificationConfig.defaults()` (`enabled = true`, `BOTTOM_RIGHT`, `2.2s`, `NightThemeContext::current`, `NightSoundSink.SILENT`, never suppressed) and swap configs later with `overlay.setConfig(newConfig)`.

{% hint style="info" %}
**Notifications vs. Toasts:** `NightNotificationOverlay` is for persistent cross-screen alerts (module toggles, warnings, status changes) that appear on the live HUD and inside `NightScreen`. For tiny ephemeral confirmation pills at the bottom center of `NightScreen` (such as `"Copied #3B82F6"` or `"Settings saved"`), use `NightScreenActions#showToast(String)` instead.
{% endhint %}
