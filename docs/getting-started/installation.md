---
description: Exact Gradle, Fabric Loom, Maven Local, composite build, and fabric.mod.json setup for integrating NightLib into your Fabric mod.
---

# Installation

NightLib (`main` branch) is built for **Minecraft 26.3** using **Java 25**, **Fabric Loader 0.20.1+**, **Fabric API**, and unobfuscated **Fabric Loom** (`net.fabricmc.fabric-loom`). Because NightLib publishes to `mavenLocal()` and builds as a standard unobfuscated Fabric Loom library, you can depend on it via Maven Local, a Gradle composite build, or Jar-in-Jar bundling.

## Verified Toolchain & Coordinates

The library's `gradle.properties`, `build.gradle`, and `fabric.mod.json` declare the following exact coordinates and versions:

| Property | Value |
| --- | --- |
| **Maven Group** | `dev.nightlib` |
| **Artifact ID** | `nightlib` |
| **Version** | `1.0.0` |
| **Mod ID** | `nightlib` |
| **Minecraft** | `26.3` (`~26.3`) |
| **Fabric Loader** | `0.20.1` (`>=0.20.1`) |
| **Fabric API** | `0.166.2+26.3` |
| **Fabric Loom Plugin** | `net.fabricmc.fabric-loom` `1.19-SNAPSHOT` |
| **Mappings** | None required (unobfuscated Minecraft 26.3) |
| **Java Release** | `25` (`JavaVersion.VERSION_25`) |
| **Gradle Wrapper** | `9.8.2` |

{% hint style="warning" %}
Minecraft `26.3` ships unobfuscated, so NightLib uses `net.fabricmc.fabric-loom` with standard `implementation` dependencies and no `mappings` block. Make sure your consuming mod also targets Minecraft `26.3`, Java `25`, and Fabric Loader `>=0.20.1`. (If you are maintaining a mod for Minecraft `1.21.11`, use the repository's separate `1.21.11` git branch instead.)
{% endhint %}

## Option 1: Local Maven (`mavenLocal`)

NightLib's `build.gradle` configures a `mavenJava` publication targeting `mavenLocal()`.

### 1. Publish NightLib locally

From the NightLib repository root, run:

```bash
./gradlew publishToMavenLocal
```

On Windows PowerShell:

```powershell
.\gradlew.bat publishToMavenLocal
```

This installs `dev.nightlib:nightlib:1.0.0` (along with its sources jar) into your local Maven repository (`~/.m2/repository/dev/nightlib/nightlib/1.0.0/`).

### 2. Depend on NightLib in your mod's `build.gradle`

Ensure your `settings.gradle` resolves Fabric's Maven repository for Loom:

```groovy
pluginManagement {
    repositories {
        maven {
            name = 'Fabric'
            url = 'https://maven.fabricmc.net/'
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
```

Then add `mavenLocal()` and `implementation` in your mod's `build.gradle`:

```groovy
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

## Option 2: Gradle Composite Build (`includeBuild`)

If you are developing your mod alongside a local checkout of NightLib and want live changes without running `publishToMavenLocal` every time, wire it as a composite build.

In your mod's `settings.gradle`:

```groovy
includeBuild('../NightLibJava')
```

Then declare the same dependency coordinate in your mod's `build.gradle`:

```groovy
dependencies {
    implementation "dev.nightlib:nightlib:1.0.0"
}
```

Gradle automatically substitutes `dev.nightlib:nightlib:1.0.0` with the included `NightLibJava` project.

## Option 3: Jar-in-Jar (JiJ) Bundling

To ship NightLib inside your mod's distributed JAR (so players do not need to install NightLib separately), combine `implementation` with Loom's `include` configuration:

```groovy
dependencies {
    implementation "dev.nightlib:nightlib:1.0.0"
    include "dev.nightlib:nightlib:1.0.0"
}
```

{% hint style="warning" %}
**License Compliance:** NightLib is licensed under the **Night Public Software License (NPSL) Version 1.0** (`LICENSE` and `src/main/java/dev/nightlib/README.txt`). Before bundling or redistributing NightLib, review the license terms: unmodified redistribution and open-source usage require preserving copyright notices, attributing **Nxght (`nxghtCry0`)**, and including a complete unmodified copy of `LICENSE`. Closed-source distribution and sharing private modifications of NightLib are prohibited without explicit written permission from the copyright holder.
{% endhint %}

## Declare Dependency & Entrypoint in `fabric.mod.json`

Declare `nightlib` in your mod's `depends` block and register a `client` entrypoint where you build and register your `NightApp`:

```json
{
  "schemaVersion": 1,
  "id": "my_mod",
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

## What NightLib Initializes Automatically

When NightLib is loaded as a Fabric mod, its own `fabric.mod.json` registers:

- **`main` entrypoint (`dev.nightlib.NightLib`)** — Calls `NightSounds.init()` to register all eight `nightlib:*` sound events in `BuiltInRegistries.SOUND_EVENT`.
- **`client` entrypoint (`dev.nightlib.client.NightLibClient`)** — Registers `BlockIconRenderer.NightItemPipRenderer` with Fabric's `PictureInPictureRendererRegistry`, marks the PiP renderer active, and hooks `ClientTickEvents.END_CLIENT_TICK` to tick `NightSessionTracker` and flush queued keybind actions.
- **Client mixins (`nightlib.mixins.json`, `"compatibilityLevel": "JAVA_25"`)** — Applies `HudMixin` (`Hud#extractRenderState`), `KeyboardHandlerMixin` (`KeyboardHandler#keyPress`), and `MouseHandlerMixin` (`MouseHandler#onButton`) automatically. You do **not** need to register any mixins or tick events in your own mod just to open menus, render HUD elements, display notifications, or trigger keybinds.

{% hint style="info" %}
In development environments, `NightLibClient` checks on the first client tick whether `NightLib.apps()` is empty. As soon as your client entrypoint registers its own `NightApp`, the built-in showcase (`NightDevShowcase`) stays disabled automatically. You can also disable the showcase explicitly via `-Dnightlib.showcase=false`.
{% endhint %}

## Next Step

Follow the [Quick Start](quick-start.md) to build your first catalog and register a working `NightApp`.
