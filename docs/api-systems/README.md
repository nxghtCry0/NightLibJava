---
description: Complete Java API reference for NightLib's runtime subsystems — HUD rendering and editor, keybind management, notification overlays, UI audio, and Fabric mixins.
---

# Systems & Mixins API Reference

The **Systems & Mixins** packages provide NightLib's client-side runtime infrastructure: draggable HUD overlays, keyboard and mouse keybinds with `Toggle`/`Hold`/`Auto` modes, animated notification toasts, themed UI sound effects, and the Fabric mixins that tie those subsystems into Minecraft's render and input loops.

{% hint style="info" %}
When you register a mod via `NightApp.builder(...).register()`, NightLib automatically instantiates, wires, persists, and drives a `NightHudManager`, `NightKeybindManager`, `NightNotificationOverlay`, and `StudioSoundSink` for your app. Each subsystem can also be used independently by registering standalone instances on `NightLib`.
{% endhint %}

## Package Overview

| Package | Page | Responsibility |
| :--- | :--- | :--- |
| `dev.nightlib.hud` | [HUD System](hud.md) | Anchor math, custom & built-in HUD elements, HUD manager rendering, and the full-screen interactive HUD editor. |
| `dev.nightlib.bind` | [Keybinds & Input](keybinds.md) | Keyboard/mouse input bind records, `Toggle` / `Hold` / `Auto` activation modes, provider contract, and in-game input dispatch. |
| `dev.nightlib.notify` | [Notifications](notifications.md) | Configurable, animated notification toast overlay for both in-game HUD and inside-panel `NightScreen` display. |
| `dev.nightlib.audio` | [Audio & Sound System](audio.md) | Bundled `nightlib:*` sound events, `NightSoundSink` interface, and the multi-profile `StudioSoundSink` implementation. |
| `dev.nightlib.mixin` | [Mixins & Lifecycle](mixins.md) | Client-only SpongePowered mixins (`Hud`, `KeyboardHandler`, `MouseHandler`) and runtime hook order. |

## Complete Class & Resource Index

### `dev.nightlib.hud` — [HUD System](hud.md)

| Type | Kind | Description |
| :--- | :--- | :--- |
| `NightHudAnchor` | `enum` | 9-point normalized screen anchor (`TOP_LEFT` through `BOTTOM_RIGHT`) with screen coordinate math and nearest-anchor detection. |
| `NightHudElement` | `abstract class` | Base class for HUD widgets with anchor, offset, scale, opacity, enable state, custom inspector settings, and built-in factories (`custom`, `watermark`, `activeCardsList`). |
| `NightHudElement.CustomRenderer` | `@FunctionalInterface` | Lambda renderer interface used by `NightHudElement.custom(...)`. |
| `NightHudManager` | `final class` | Registry and renderer for `NightHudElement` instances; clamps elements to the GUI viewport and hides while `NightHudEditorScreen` is open. |
| `NightHudEditorScreen` | `final class extends Screen` | Full-screen drag-and-drop HUD editor with alignment grids, magnetic snapping, scroll-to-scale, and a right-click inspector popover. |

### `dev.nightlib.bind` — [Keybinds & Input](keybinds.md)

| Type | Kind | Description |
| :--- | :--- | :--- |
| `BindMode` | `enum` | Activation mode (`TOGGLE`, `HOLD`, `AUTO`) with UI labels, short tags, descriptions, cycling helpers, and name parser. |
| `NightInputBind` | `record` | Immutable key or mouse button binding with optional Shift/Ctrl/Alt modifiers, event matching, and compact label formatting. |
| `NightKeybindProvider` | `interface` | Read/write abstraction for item keybinds and bind modes consumed by `NightScreen` and `NightControl.Keybind`. |
| `NightKeybindManager` | `final class` | Thread-safe `NightKeybindProvider` implementation that drives catalog cards on in-game press/release events and queues action-card callbacks. |

### `dev.nightlib.notify` — [Notifications](notifications.md)

| Type | Kind | Description |
| :--- | :--- | :--- |
| `NightNotificationKind` | `enum` | Semantic category (`ENABLED`, `DISABLED`, `ACTION`, `INFO`, `WARNING`, `ERROR`) controlling toast accent color and rim tinting. |
| `NightNotificationLayout` | `enum` | Screen placement and density preset (`BOTTOM_RIGHT`, `TOP_RIGHT`, `TOP_LEFT`, `BOTTOM_LEFT`, `CENTER`, `COMPACT`). |
| `NightNotificationConfig` | `record` | Reactive configuration supplying enabled state, layout, duration, theme, sound sink, and HUD screen-suppression predicate. |
| `NightNotificationOverlay` | `final class` | Animated notification queue (max 5 visible toasts) supporting deduplicated toggle toasts, HUD rendering, and inside-panel rendering. |
| `NightNotificationOverlay.Entry` | `final class` | Individual notification entry holding immutable content/timing fields and mutable slide/vertical animation state. |

### `dev.nightlib.audio` — [Audio & Sound System](audio.md)

| Type | Kind | Description |
| :--- | :--- | :--- |
| `NightSounds` | `final class` | Registers all 8 `nightlib:*` variable-range `SoundEvent`s into `BuiltInRegistries.SOUND_EVENT`. |
| `NightSoundSink` | `interface` | UI feedback sound abstraction with default no-op methods and a `SILENT` singleton. |
| `StudioSoundSink` | `final class` | Configurable `NightSoundSink` implementation with 5 audio profiles, volume scaling, toggle-chime switching, and rate-limited typing/scrubbing feedback. |
| `StudioSoundSink.Profile` | `enum` | Sound profile selector (`GLASS`, `THOCK`, `MINIMAL`, `VANILLA`, `MUTED`). |
| `assets/nightlib/sounds.json` | JSON resource | Sound event definitions mapping all 8 `nightlib:*` events to bundled `.ogg` files. |

### `dev.nightlib.mixin` — [Mixins & Lifecycle](mixins.md)

| Type | Kind | Description |
| :--- | :--- | :--- |
| `HudMixin` | `@Mixin(Hud.class)` | Injects at `RETURN` of `Hud#extractRenderState` to draw all registered HUD managers and notification overlays. |
| `KeyboardHandlerMixin` | `@Mixin(KeyboardHandler.class)` | Injects at `HEAD` (cancellable) of `KeyboardHandler#keyPress` for bind capture, `NightApp` open keys, and in-game keybinds. |
| `MouseHandlerMixin` | `@Mixin(MouseHandler.class)` | Injects at `HEAD` (cancellable) of `MouseHandler#onButton` for mouse bind capture and in-game mouse keybinds. |
| `nightlib.mixins.json` | JSON resource | Fabric mixin configuration registering the three client mixins under `JAVA_25` with `defaultRequire: 1`. |

## Standalone Registration Quick Reference

If you use any runtime subsystem outside of `NightApp`, register it during client initialization so NightLib's mixins and tick handler automatically drive it:

```java
import dev.nightlib.NightLib;
import dev.nightlib.bind.NightKeybindManager;
import dev.nightlib.hud.NightHudManager;
import dev.nightlib.notify.NightNotificationOverlay;

NightHudManager hudManager = new NightHudManager();
NightKeybindManager keybindManager = new NightKeybindManager(myCatalog);
NightNotificationOverlay notifications = new NightNotificationOverlay();

NightLib.registerHudManager(hudManager);
NightLib.registerKeybindManager(keybindManager);
NightLib.registerNotificationOverlay(notifications);
```
