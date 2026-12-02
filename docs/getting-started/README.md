---
description: Overview of NightLib — a glass GUI, HUD, typography, notification, keybind, and config framework for Fabric 1.21.11 mods.
---

# Getting Started with NightLib

**NightLib** (`dev.nightlib:nightlib:1.0.0`) is a client-focused UI and systems framework for **Fabric** mods targeting **Minecraft 1.21.11** on **Java 21**. It gives your mod a cohesive dark-glass interface, interactive HUD widgets, custom Satoshi typography, multi-mode keybindings, animated notifications, a live theme studio, and JSON configuration persistence out of the box.

## What NightLib Provides

- **Declarative Catalog Model** — Organize features into categories, tabs, cards, mode choices, and ten control types using `NightCatalog.builder()`.
- **Dual Layouts & Card Styles** — Switch live between the compact floating icon rail (`NightLayoutStyle.CLASSIC`) and the full linear sidebar with filter pills and tiles (`NightLayoutStyle.CLIENT`).
- **One-Call App Wiring (`NightApp`)** — Assemble a catalog, theme studio, keybind manager, HUD manager, notification overlay, client overview dashboard, and JSON persistence store in a single fluent builder.
- **Input & Multi-Mode Keybinds** — Bind keyboard keys, modifier chords (`Ctrl` / `Alt` / `Shift`), and extra mouse buttons (`MB3+`) with `TOGGLE`, `HOLD`, and `AUTO` (tap-to-toggle / hold-to-release) behavior.
- **Draggable HUD & Visual Editor** — Register custom `NightHudElement` widgets or use built-in watermark and active-card list widgets, complete with a full-screen grid-snapping `NightHudEditorScreen`.
- **Satoshi Font & Vector Primitives** — Render anti-aliased rounded gradients, glass cards, dynamic pointer-reactive hover lighting, 51 bundled Lucide icons, and high-resolution Picture-in-Picture (PiP) block/item icons.
- **Audio Feedback & Notifications** — Built-in sound profiles (`StudioSoundSink`) and toast/overlay notifications (`NightNotificationOverlay`).

## Platform Requirements

| Requirement | Version |
| --- | --- |
| **Minecraft** | `1.21.11` (`~1.21.11`) |
| **Java** | `21` (`>=21`) |
| **Fabric Loader** | `>=0.20.1` |
| **Fabric API** | `0.141.6+1.21.11` (`*`) |
| **Mappings** | Official Mojang Mappings (`loom.officialMojangMappings()`) |
| **Fabric Loom** | `net.fabricmc.fabric-loom-remap` `1.19-SNAPSHOT` |
| **Gradle** | `9.8.2` |

## Where to Start

1. **[Installation](installation.md)** — Add NightLib to your Fabric mod project via Maven Local, a Gradle composite build, or Jar-in-Jar (JiJ), and configure your client entrypoint.
2. **[Quick Start](quick-start.md)** — Build and register a complete working `NightApp` with categories, cards, controls, live settings lookup, and an automatic hotkey.
3. **[Architecture](architecture.md)** — Understand how NightLib's packages, `NightApp`, mixins, and rendering pipeline fit together.
4. **[Showcase Walkthrough](showcase-walkthrough.md)** — Tour the built-in `NightDevShowcase` and `NightLibClient` to see every feature wired together.

{% hint style="success" %}
Running `./gradlew runClient` directly inside the NightLib repository automatically registers the built-in demo (`NightDevShowcase`) whenever no other `NightApp` is registered in a development environment. Press **Right Shift** in-game to explore every widget live.
{% endhint %}

## Next Steps

Once you have a working screen, dive into the **[Guides & Concepts](../guides/README.md)** space for deep dives into:

- [Catalogs & Layout](../guides/catalogs-and-layout.md)
- [Controls & Bindings](../guides/controls-and-bindings.md)
- [Screens & Modals](../guides/screens-and-modals.md)
- [Keybinds & Input](../guides/keybinds-and-input.md)
- [HUD System](../guides/hud-system.md)
- [Notifications](../guides/notifications.md)
- [Persistence & Profiles](../guides/persistence.md)
- [Theming & Theme Studio](../guides/theming-and-studio.md)
- [Rendering, Assets & Audio](../guides/rendering-assets-audio.md)
