---
description: Copy-paste-ready Java integration recipes for dropping NightLib into any Fabric 26.3 mod.
---

# Integration Cookbook

Welcome to the **NightLib Integration Cookbook**. Every page in this space is a self-contained, copy-paste-ready recipe written against the exact NightLib `1.0.0` Java API (Fabric Loader `>=0.20.1`, Minecraft `26.3`, Java `25`, unobfuscated Fabric Loom).

{% hint style="info" %}
All recipes include complete `import` blocks and target `dev.nightlib.*` classes as shipped in NightLib. Where both a high-level `NightApp` approach and a standalone manual approach exist, each recipe shows the shortest path first and then breaks down the manual wiring.
{% endhint %}

## Recipe Picker

Choose the recipe that matches what you are building:

| Goal | Recipe | Key APIs Covered |
| --- | --- | --- |
| Open a NightLib menu in a brand-new Fabric mod in under 5 minutes | [Minimal Mod Menu](minimal-mod-menu.md) | `NightApp`, `NightLib`, `NightCatalog`, `NightScreen`, `NightUiConfig` |
| Build a full multi-category feature suite with custom sections, live header badges, and a dashboard | [Full Feature Suite](full-feature-suite.md) | `NightCatalogBuilder`, `TabLayoutMode`, `NightSection`, `NightHeaderAccessory`, `NightBinding`, `NightDashboardProvider`, `NightClientOverview` |
| Render draggable, scalable, snap-to-grid HUD overlays with per-widget settings | [Custom HUD Elements](custom-hud-elements.md) | `NightHudElement`, `NightHudAnchor`, `NightHudManager`, `NightHudEditorScreen`, `NightRender`, `SatoshiFont` |
| Wire keyboard/mouse hotkeys (Toggle, Hold, Auto) and push glass notification toasts | [Keybinds & Notifications](keybinds-and-notifications.md) | `NightKeybindManager`, `NightInputBind`, `BindMode`, `NightControl.Keybind`, `NightNotificationOverlay`, `NightNotificationConfig` |
| Persist card states, controls, keybinds, HUD layouts, themes, and named user profiles | [Persistence & Profiles](persistence-and-profiles.md) | `NightConfigStore`, `NightStatePersistence`, `NightCatalogSnapshot`, `NightNavigationMemory` |
| Brand your mod's look with presets, custom accents, glass surfaces, and an embedded Theme Studio | [Custom Theming & Studio](custom-theming-and-studio.md) | `MutableNightTheme`, `AccentPreset`, `GlassSurfacePreset`, `BorderStyle`, `FontGradientStyle`, `MotionCurve`, `NightThemeStudio` |
| Draw glass cards, gradients, Satoshi typography, 3D block/item icons, smooth scroll lists, and UI audio | [Custom Rendering & Audio](custom-rendering-and-audio.md) | `NightRender`, `NightColor`, `SatoshiFont`, `TextGradient`, `SmoothScroller`, `BlockIconRenderer`, `LucideIcon`, `NightSounds`, `StudioSoundSink` |

## Prerequisites

Add NightLib to your Fabric mod project before pasting any recipe:

```groovy
// build.gradle
plugins {
    id 'net.fabricmc.fabric-loom' version '1.19-SNAPSHOT'
}

repositories {
    mavenLocal()
}

dependencies {
    minecraft "com.mojang:minecraft:26.3"
    implementation "net.fabricmc:fabric-loader:0.20.1"
    implementation "net.fabricmc.fabric-api:fabric-api:0.166.2+26.3"
    implementation "dev.nightlib:nightlib:1.0.0"
}

tasks.withType(JavaCompile).configureEach {
    it.options.encoding = "UTF-8"
    it.options.release = 25
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}
```

And declare `nightlib` in your `fabric.mod.json`:

```json
{
  "schemaVersion": 1,
  "id": "mymod",
  "version": "${version}",
  "name": "My Mod",
  "environment": "client",
  "entrypoints": {
    "client": [
      "com.example.mymod.MyModClient"
    ]
  },
  "depends": {
    "fabricloader": ">=0.20.1",
    "minecraft": "~26.3",
    "java": ">=25",
    "fabric-api": "*",
    "nightlib": ">=1.0.0"
  }
}
```

{% hint style="success" %}
NightLib ships its own mixins (`HudMixin`, `KeyboardHandlerMixin`, and `MouseHandlerMixin`) and registers its `END_CLIENT_TICK` handler automatically. Once you call `NightApp.Builder#register()` (or register standalone managers with `NightLib`), your open key, in-game keybinds, HUD overlays, and toast notifications work with zero extra mixins in your mod.
{% endhint %}
