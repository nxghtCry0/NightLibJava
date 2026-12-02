---
description: Deep, practical developer guides covering every NightLib subsystem — catalogs, controls, screens, keybinds, HUD, notifications, persistence, theming, rendering, assets, and audio.
---

# Guides & Concepts

These practical guides cover every subsystem in **NightLib** in depth, showing verified APIs, real code patterns, and how each piece behaves at runtime.

## Guide Index

| Guide | Topics Covered |
| --- | --- |
| **[Catalogs & Layout](catalogs-and-layout.md)** | `NightCatalog`, `NightCatalogBuilder`, `NightCategory`, `NightTab`, `TabLayoutMode`, `NightCard`, `NightSection`, `NightHeaderAccessory`, `NightDashboardProvider`, `NightSessionTracker` |
| **[Controls & Bindings](controls-and-bindings.md)** | All 10 `NightControl` types, `NightBinding`, `NightChoice`, `NightModal`, `NightScreenActions`, `NightHitRect` |
| **[Screens & Modals](screens-and-modals.md)** | `NightScreen`, `NightUiConfig`, `NightNavigationMemory`, `NightClientOverview`, `NightColorPickerModal`, and internal view architecture (`NightScreenState`, `NightChrome`, `NightCardsView`, `NightDetailView`, `NightDashboardView`, `NightControlsRenderer`, `NightBindSettingsModal`) |
| **[Keybinds & Input](keybinds-and-input.md)** | `NightKeybindManager`, `NightKeybindProvider`, `NightInputBind`, `BindMode` (`TOGGLE`/`HOLD`/`AUTO`), `KeyboardHandlerMixin`, `MouseHandlerMixin` |
| **[HUD System](hud-system.md)** | `NightHudManager`, `NightHudElement`, `NightHudAnchor`, `NightHudEditorScreen`, `HudMixin` |
| **[Notifications](notifications.md)** | `NightNotificationOverlay`, `NightNotificationConfig`, `NightNotificationKind`, `NightNotificationLayout` |
| **[Persistence & Profiles](persistence.md)** | `NightConfigStore`, `NightStatePersistence`, `NightCatalogSnapshot`, named profiles, and custom persistence hooks |
| **[Theming & Theme Studio](theming-and-studio.md)** | `NightTheme`, `MutableNightTheme`, `NightThemeContext`, `NightThemeStudio`, presets, layouts, and card styles |
| **[Rendering, Assets & Audio](rendering-assets-audio.md)** | `NightRender`, `NightColor`, `SatoshiFont`, `SatoshiWeight`, `TextGradient`, `SmoothScroller`, `BlockIconRenderer`, `NightAssets`, `NightIcon`, `LucideIcon`, `NightSounds`, `NightSoundSink`, `StudioSoundSink` |

{% hint style="info" %}
New to NightLib? Start with [Installation](../getting-started/installation.md) and the [Quick Start](../getting-started/quick-start.md) first to set up Gradle and register a working `NightApp`.
{% endhint %}
