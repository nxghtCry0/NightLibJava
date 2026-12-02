---
description: Guided tour of NightDevShowcase.java and NightLibClient.java showing how NightLib wires categories, controls, HUD widgets, keybinds, notifications, and Theme Studio.
---

# Showcase Walkthrough

NightLib ships with a complete, runnable demo inside `dev.nightlib.client.NightDevShowcase` (invoked automatically by `dev.nightlib.client.NightLibClient` in development environments). Walking through these two classes is the fastest way to see idiomatic NightLib code in action.

## How `NightLibClient` Triggers the Showcase

In `NightLibClient`, the showcase is **lazy and non-intrusive**:

```java
// From NightLibClient.java
private static boolean checkedDevShowcase = false;

private static void onEndClientTick(Minecraft client) {
    if (!checkedDevShowcase) {
        checkedDevShowcase = true;
        if (FabricLoader.getInstance().isDevelopmentEnvironment() && NightLib.apps().isEmpty()) {
            NightDevShowcase.registerIfNoAppsPresent();
        }
    }
    // ... ticks NightSessionTracker and flushes keybind queues
}
```

And inside `NightDevShowcase.registerIfNoAppsPresent()`:
- If any mod already registered a `NightApp` (`!NightLib.apps().isEmpty()`), it exits immediately.
- If the JVM property `-Dnightlib.showcase=false` is set, it also exits immediately.
- Otherwise, it registers a `NightApp` with ID `"nightlib-showcase"`, title `"NightLib"`, and open key `InputConstants.KEY_RSHIFT`.

{% hint style="success" %}
You can launch the standalone showcase right from the NightLib repository with `./gradlew runClient`, join a world (the open hotkey triggers whenever no screen is open, i.e., `mc.gui.screen() == null`), and press **Right Shift**.
{% endhint %}

## 1. Building the Showcase Catalog

`NightDevShowcase` builds a two-category catalog (`"showcase_controls"` and `"showcase_overlays"`) that both share the sidebar group `"Mods & Options"`. Because `NightApp` appends the built-in **Settings** category in group `"Personalisation"` by default, the `CLIENT` sidebar cleanly renders two distinct section headers: **MODS & OPTIONS** and **PERSONALISATION**.

### Category 1: `"Mods"` (`showcase_controls`)

This category demonstrates all three tab styles and nearly every control type:

#### Tab 1: `"Controls"` (`tab_widgets`)
1. **`demo_sliders` ("Sliders & Binds")** — Non-toggleable (`toggleable(false)`), pinned (`pinned(true)`), with:
   - A `NightControl.RangeSlider` (`demo_delay_range`, `0–250ms`, step `5`) attached both as a card `quickControl(delayRange)` and full-width detail control (`card.control(delayRange.fullWidth(true))`), plus `.tooltip(...)`.
   - Four `NightChoice` options (`Auto`, `Smooth`, `Fixed`, `Custom`) with Lucide icons and hover descriptions.
   - Two `NightControl.Separator` headings (`"Sliders"` and `"Keybinds"`) that act as section headers in Classic detail view and split controls into rounded card groups in Client detail view.
   - Two single `NightControl.Slider` instances (`demo_fov` with `0` decimals and `"°"`, `demo_smooth` with `2` decimals and `"x"`).
   - A standalone `NightControl.Keybind` (`demo_hold_bind`) targeting `"demo_hold_override"` with `allowModeSwitch = true`.
   - A `NightControl.Select` (`demo_priority`) cycling through `["Nearest", "Crosshair", "Lowest Health", "Recent"]`.
2. **`demo_visuals` ("Colours")** — Uses `NightIcon.ofItem(Items.AMETHYST_SHARD)` as its card icon, showcases a `NightControl.ColorPicker` with alpha enabled (`0xDC3B82F6`) as both `quickControl` and detail control, a second translucent color picker (`0x552ED89A`), and a `NightControl.Toggle`.
3. **`demo_inputs` ("Text & Actions")** — Demonstrates:
   - A `NightControl.Text` (`demo_watermark_tag`, default `"NightLib"`, max length `28`) wired directly to the live HUD watermark.
   - A masked password `NightControl.Text` (`demo_secret`, `password = true`, max length `64`, `fullWidth(true)`).
   - A two-click confirmation `NightControl.Action` (`demo_safe_reset`, `confirmRequired = true`, toast `"Cache cleared"`).
4. **`demo_world` ("Blocks & Items")** — Demonstrates `NightIcon.ofBlock(Block, fallbackColor)` and `NightIcon.ofItem(Item)` rendered at high resolution via `BlockIconRenderer`'s Picture-in-Picture `GuiItemAtlas` renderer on both the card header and its four `NightChoice` pills (`Obsidian`, `Anchor`, `Crystal`, `Totem`).

#### Tab 2: `"Utility"` (`tab_utility`)
Shows typical toggleable Minecraft mod cards:
- `cmp_sprint` (enabled, pinned)
- `cmp_fullbright` (enabled, with a `Brightness` slider)
- `cmp_zoom` (item icon `Items.SPYGLASS`, `defaultBindMode(BindMode.AUTO)`, zoom factor slider, smooth camera toggle)
- `cmp_time` (`bindable(false)`, three sky choices: `Day`, `Sunset`, `Midnight`)
- `cmp_weather` & `cmp_grass` (`bindable(false)`, enabled by default; `cmp_grass` uses `NightIcon.ofBlock(Blocks.GRASS_BLOCK, 0xFF4ADE80)`).

#### Tab 3: `"Compact Rows"` (`tab_compact`)
Sets `tab.layoutMode(TabLayoutMode.COMPACT_LIST)` and a custom `footerHint(...)` to render dense single-row cards (`43px` tall) in Classic view, including an action-only card (`cmp_hud_hint`) whose `onAction` callback launches `showcaseApp.openHudEditor()`.

### Category 2: `"Overlays"` (`showcase_overlays`)
Adds three toggleable overlay cards (`ov_coords`, `ov_armour`, `ov_potions`) with `bindable(false)`, plus an `"Open HUD Editor"` action card (`toggleable(false)`, `actionLabel("Edit HUD")`, `onAction(() -> showcaseApp.openHudEditor())`).

## 2. Custom & Built-in HUD Elements

`NightDevShowcase` registers three HUD widgets on the app:

1. **Built-in Watermark (`NightHudElement.watermark`)** — Reads the live text from the `"demo_watermark_tag"` text box in `showcaseCatalog`:
   ```java
   NightHudElement.watermark(
       "nl_watermark",
       () -> showcaseCatalog.getText("demo_watermark_tag", "NightLib"),
       LucideIcon.SPARKLES
   )
   ```
   Typing into **Text & Actions -> HUD Label** immediately updates the on-screen watermark.
2. **Built-in Active Cards List (`NightHudElement.activeCardsList`)** — Automatically lists all currently enabled toggleable cards from `showcaseCatalog`, sorted widest-first, aligned to its anchor side (`TOP_RIGHT` by default).
3. **Custom Subclass (`coordsElement`)** — Subclasses `NightHudElement` anchored to `NightHudAnchor.BOTTOM_LEFT` at `(10, -10)`:
   - Registers two custom inspector settings with `toggleSetting(...)`: `"Show Direction"` (`nl_coords_dir`) and `"Background"` (`nl_coords_bg`). Right-clicking the Coordinates widget inside `NightHudEditorScreen` exposes both toggles in the inspector popover, and `NightStatePersistence` persists them automatically.
   - Implements `measureWidth`, `measureHeight`, and `renderContent(GuiGraphicsExtractor, NightTheme, float, float, float, boolean)` using `NightRender.drawGlassCard`, `NightRender.drawIcon`, `SatoshiFont.draw`, and `TextGradient.silver`, honoring the `alpha` opacity parameter and active `NightTheme`.

## 3. Registering the `NightApp`

Finally, `NightDevShowcase` wires everything together in a single builder chain:

```java
showcaseApp = NightApp.builder("nightlib-showcase", "NightLib")
    .openKey(InputConstants.KEY_RSHIFT)
    .layoutStyle(NightLayoutStyle.CLIENT)
    .catalog(showcaseCatalog)
    .searchPrompts(List.of("Search mods..."))
    .hudElement(NightHudElement.watermark(
        "nl_watermark",
        () -> showcaseCatalog.getText("demo_watermark_tag", "NightLib"),
        LucideIcon.SPARKLES
    ))
    .hudElement(NightHudElement.activeCardsList("nl_active_list", showcaseCatalog))
    .hudElement(coordsElement)
    .register();
```

Because `includeSettingsStudio` and `includeOverview` both default to `true`, the showcase also gets:
- The full **Settings** category (`NightThemeStudio`) with live color/glass/typography/border/layout/sound/alert/profile tabs.
- The **Overview** dashboard (`NightClientOverview`) accessible from the sidebar player avatar.
- Full persistence at `<minecraft>/config/nightlib-showcase.json` and profiles under `<minecraft>/config/nightlib-showcase-profiles/`.

## Next Steps

Ready to dive deep into every subsystem? Head to the **[Guides & Concepts](../guides/README.md)** space, starting with [Catalogs & Layout](../guides/catalogs-and-layout.md).
