---
description: Drop a working NightLib GUI with toggles, sliders, and a keybind into any Fabric 26.3 client mod.
---

# Minimal Mod Menu

This recipe gets a working NightLib menu into your Fabric mod in one client initializer class. Pressing **Right Shift** opens the glass window, changes save automatically to `config/<app-id>.json`, and every toggleable card can be keybound directly inside the UI.

## Option 1: Fastest Setup with `NightApp` (Recommended)

`NightApp` bundles the catalog, theme, sound sink, keybind manager, notification overlay, HUD manager, navigation memory, Settings Studio, Overview dashboard, and JSON config store into a single builder.

```java
package com.example.mymod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.NightApp;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.model.NightCatalog;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

public final class MyModClient implements ClientModInitializer {
    private static NightApp app;

    @Override
    public void onInitializeClient() {
        app = NightApp.builder("my-mod", "My Mod")
            .openKey(InputConstants.KEY_RSHIFT)
            .catalog(catalog -> catalog
                .category("general", "General", LucideIcon.SLIDERS_HORIZONTAL, cat -> cat
                    .group("Features")
                    .tab("movement", "Movement", LucideIcon.FEATHER, tab -> {
                        tab.card("auto_sprint", "Auto Sprint", LucideIcon.FEATHER, card -> {
                            card.subtitle("Automatically sprints while walking forward")
                                .summary("Keeps sprint active whenever you press forward on the ground.")
                                .enabled(true)
                                .pinned(true);
                            card.toggle(
                                "auto_sprint_water",
                                "Allow In Water",
                                false,
                                LucideIcon.DROPLET,
                                "Also triggers swimming sprint when underwater.",
                                null
                            );
                        });

                        tab.card("zoom", "Smooth Zoom", LucideIcon.SEARCH, card -> {
                            card.subtitle("Adjustable camera FOV zoom")
                                .summary("Reduces FOV smoothly when enabled or held.");
                            card.slider(
                                "zoom_factor",
                                "Zoom Factor",
                                4.0f, 1.5f, 10.0f, 0.5f,
                                "x", 1,
                                LucideIcon.SEARCH,
                                "Magnification multiplier while zoomed.",
                                null
                            );
                            card.toggle(
                                "zoom_smooth_cam",
                                "Smooth Camera",
                                true,
                                LucideIcon.EYE,
                                "Dampens mouse sensitivity while zoomed.",
                                null
                            );
                        });
                    })
                )
            )
            .register();

        // Read live values from the catalog anywhere in your client tick or mixins
        ClientTickEvents.END_CLIENT_TICK.register(MyModClient::onClientTick);
    }

    private static void onClientTick(Minecraft mc) {
        if (mc.player == null || app == null) {
            return;
        }
        NightCatalog catalog = app.catalog();

        if (catalog.isEnabled("auto_sprint")) {
            boolean allowWater = catalog.getBool("auto_sprint_water", false);
            if (!mc.player.isInWater() || allowWater) {
                if (mc.options.keyUp.isDown() && !mc.player.isShiftKeyDown()) {
                    mc.player.setSprinting(true);
                }
            }
        }
    }

    public static float currentZoomFactor() {
        if (app == null || !app.catalog().isEnabled("zoom")) {
            return 1.0f;
        }
        return app.catalog().getFloat("zoom_factor", 4.0f);
    }

    public static NightApp app() {
        return app;
    }
}
```

### What `register()` Wires Automatically

When you call `.register()`, `NightLib.registerApp(app)` attaches your app to `NightLibClient`:

- **Menu open key**: Pressing `InputConstants.KEY_RSHIFT` (or whatever you pass to `.openKey(...)`) when no screen is open calls `app.openScreen()`. Pressing it again closes `NightScreen` cleanly because `NightApp` configures `isToggleCloseKey` automatically.
- **In-game card keybinds**: `NightLibClient` routes raw keyboard and mouse inputs to `app.keybinds()` and flushes queued action-card callbacks every client tick.
- **Persistence**: `NightApp` creates a `NightConfigStore("my-mod")` pointing to `config/my-mod.json`, loads it immediately on construction, and auto-saves when cards toggle or controls change.
- **Built-in Settings & Overview**: By default, `includeSettingsStudio(true)` appends the `Settings` category (Appearance, Layout, General) and `includeOverview(true)` attaches `NightClientOverview`. Disable either with `.includeSettingsStudio(false)` or `.includeOverview(false)`.

{% hint style="warning" %}
**Watch the argument order on `CardBuilder` vs `NightControl` constructors!**

On `CardBuilder` helpers (`card.toggle(...)`, `card.slider(...)`, `card.select(...)`, `card.text(...)`, `card.color(...)`, `card.keybind(...)`, `card.action(...)`), **`NightIcon` comes BEFORE `description`**.

When instantiating `new NightControl.Toggle(...)` or `new NightControl.Slider(...)` directly, **`description` comes BEFORE `NightIcon`**.
{% endhint %}

## Option 2: Bare-Minimum Manual `NightScreen` (No `NightApp`)

If you already manage your own keybinding (for example via Fabric's `KeyMappingHelper`) and want only a standalone `NightScreen` without the Settings Studio or `NightClientOverview`, build `NightCatalog` and `NightUiConfig` directly:

```java
package com.example.mymod;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.audio.StudioSoundSink;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.screen.NightNavigationMemory;
import dev.nightlib.screen.NightScreen;
import dev.nightlib.screen.NightUiConfig;
import dev.nightlib.theme.MutableNightTheme;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class ManualScreenMod implements ClientModInitializer {
    private static NightCatalog catalog;
    private static NightUiConfig uiConfig;
    private static KeyMapping openMenuKey;

    @Override
    public void onInitializeClient() {
        catalog = NightCatalog.builder()
            .category("tools", "Tools", LucideIcon.SETTINGS, cat -> cat
                .tab("main", "Main", tab -> {
                    tab.card("fullbright", "Fullbright", LucideIcon.SUN, card -> {
                        card.subtitle("Brightens dark areas locally")
                            .enabled(false)
                            .bindable(false);
                        card.slider("fb_gamma", "Brightness", 100f, 25f, 100f, 5f, "%", 0, LucideIcon.SUN, "Target brightness.", null);
                    });

                    tab.card("fog_toggle", "Clear Fog", LucideIcon.WIND, card -> {
                        card.subtitle("Reduces underwater and nether fog")
                            .bindable(false);
                        card.toggle("fog_nether", "Nether Fog", true);
                        card.toggle("fog_water", "Water Fog", true);
                    });
                })
            )
            .build();

        MutableNightTheme theme = new MutableNightTheme();
        StudioSoundSink sounds = new StudioSoundSink();
        NightNavigationMemory navMemory = new NightNavigationMemory();

        uiConfig = NightUiConfig.builder(catalog)
            .title("Manual Tools")
            .sidebarSubtitle("v1.0.0")
            .theme(theme)
            .sounds(sounds)
            .navigationMemory(navMemory)
            .searchPrompts(List.of("Search tools..."))
            .panelSize(620f, 400f)
            .pauseGame(false)
            .isToggleCloseKey(ev -> ev.key() == InputConstants.KEY_M)
            .build();

        openMenuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.mymod.open_menu",
            InputConstants.Type.KEYBOARD,
            GLFW.GLFW_KEY_M,
            KeyMapping.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openMenuKey.consumeClick()) {
                openMenu(mc);
            }
        });
    }

    public static void openMenu(Minecraft mc) {
        if (mc != null && uiConfig != null) {
            mc.gui.setScreen(new NightScreen(uiConfig));
        }
    }
}
```

{% hint style="success" %}
NightLib suppresses its built-in development showcase (`NightDevShowcase`) automatically as soon as at least one `NightApp` is registered via `NightLib.registerApp(...)`. If you use Option 2 (no `NightApp`) in a dev environment and want to disable the showcase, pass `-Dnightlib.showcase=false` to your runClient JVM args.
{% endhint %}

## Reading Values from `NightCatalog`

Use the typed lookup helpers on `NightCatalog` wherever your mod logic runs:

```java
boolean enabled   = catalog.isEnabled("auto_sprint");
boolean boolVal   = catalog.getBool("auto_sprint_water", false);
float floatVal    = catalog.getFloat("zoom_factor", 4.0f);
int intVal        = catalog.getInt("fb_gamma", 100);
int selectIdx     = catalog.getSelectIndex("sort_order", 0);
String textVal    = catalog.getText("custom_label", "");
int argbColor     = catalog.getColor("outline_color", 0xFF3B82F6);
float rangeLow    = catalog.getRangeLow("delay_range", 40f);
float rangeHigh   = catalog.getRangeHigh("delay_range", 120f);
int activeChoice  = catalog.getChoice("sky_time", 0);
```

## Next Steps

- Add multiple tabs, custom sections, header badges, and a custom overview dashboard in [Full Feature Suite](full-feature-suite.md).
- Wire toggle/hold/auto hotkeys and toast popups in [Keybinds & Notifications](keybinds-and-notifications.md).
