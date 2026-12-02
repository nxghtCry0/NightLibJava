---
description: Configure NightScreen with NightUiConfig and NightNavigationMemory, customize NightClientOverview and NightColorPickerModal, and understand NightLib's internal view pipeline.
---

# Screens & Modals

`NightScreen` is NightLib's main interactive Minecraft `Screen`. Whether created through `NightApp#createScreen()` or instantiated directly via `new NightScreen(config)`, it orchestrates window dragging/resizing, layout styles, search, detail views, dashboards, modals, tooltips, ripples, and toasts.

## Public vs. Internal Classes in `dev.nightlib.screen`

Understanding visibility avoids accidental imports of package-private internals:

| Class | Visibility | Role |
| --- | --- | --- |
| `NightScreen` | `public` | Main `Screen` subclass implementing `NightScreenActions`. |
| `NightUiConfig` | `public` | Immutable configuration object built via `NightUiConfig.builder(catalog)`. |
| `NightNavigationMemory` | `public` | Persists selected category, per-category tab/filter pill, search filter, and window drag/resize geometry across screen opens. |
| `NightClientOverview` | `public` | Built-in `NightDashboardProvider` showing player stats, coordinates, pinned/active mods, recent activity, and quick actions. |
| `NightColorPickerModal` | `public` | Built-in HSB + alpha + hex + quick-swatch color picker implementing `NightModal`. |
| `NightScreenState` | *package-private* | Per-screen mutable animation, hitbox, focus, and navigation history state. |
| `NightChrome` | *package-private* | Renders outer glass surface, resize grip, Classic icon rail/header, Client sidebar/header/pill bar, ripples, tooltips, and toasts. |
| `NightCardsView` | *package-private* | Renders Classic tab cards, Client tiles, keybind pills, and search results. |
| `NightDetailView` | *package-private* | Renders a card's full settings screen in Client grouped style or Classic two-column style. |
| `NightDashboardView` | *package-private* | Renders `NightDashboardProvider.Snapshot` (hero banner, stat cards, split panel, quick actions). |
| `NightControlsRenderer` | *package-private* | Measures and draws all 10 `NightControl` types for both Classic cells and Client grouped rows. |
| `NightBindSettingsModal` | *package-private* | Built-in keybind popover modal (assign/clear key and switch `BindMode` between Toggle, Hold, and Auto). |

## Configuring `NightUiConfig`

When using `NightApp`, NightLib builds `NightUiConfig` for you and lets you tweak any field via `.customizeUiConfig(cfg -> ...)`. When using `NightScreen` standalone without `NightApp`, construct `NightUiConfig` directly:

```java
NightNavigationMemory navMemory = new NightNavigationMemory();

NightUiConfig config = NightUiConfig.builder(catalog)
    .title("My Mod")
    .sidebarBrandTitle("MY MOD")
    .sidebarSubtitle("Fabric 26.3")
    .allowLayoutSwitch(true)
    .panelSize(668.0f, 432.0f)
    .resizeBounds(536.0f, 940.0f, 340.0f, 640.0f)
    .draggableWindow(true)
    .resizableWindow(true)
    .pauseGame(false)
    .theme(theme)
    .sounds(sounds)
    .keybinds(keybindManager)
    .dashboard(new NightClientOverview(catalog, configStore::save))
    .notifications(notificationOverlay)
    .hudManager(hudManager)
    .searchEnabled(true)
    .searchPrompts(List.of("Search settings..."))
    .defaultFooterHint("Right-click a card for detailed settings.")
    .smartEscape(() -> true)
    .showSaveButton(true)
    .saveToastMessage("Configuration saved")
    .onSave(configStore::save)
    .onAutoSave(configStore::save)
    .isToggleCloseKey(ev -> ev.key() == InputConstants.KEY_RSHIFT)
    .isCancelBindKey(code -> code == InputConstants.KEY_RSHIFT)
    .onUnhandledKeyPressed((event, actions) -> false)
    .onCardToggle((card, enabled) -> { /* optional UI-level toggle hook */ })
    .onChoiceChange((card, idx) -> { /* optional UI-level choice hook */ })
    .onControlChange(control -> { /* optional UI-level control hook */ })
    .navigationMemory(navMemory)
    .build();

Minecraft.getInstance().gui.setScreen(new NightScreen(config));
```

### Default Panel Dimensions & Resizing
- In `CLASSIC` layout, the default panel size is `668 × 432` (configurable via `panelSize(w, h)`).
- In `CLIENT` layout, `NightScreen#panelWidth()` and `panelHeight()` enforce a minimum default of `748 × 448` unless resized by the user.
- Dragging the bottom-right grip resizes within `resizeBounds(minW, maxW, minH, maxH)` (defaults: width `536–940`, height `340–640`) and stores custom dimensions in `NightNavigationMemory`.
- Double-clicking the header drag region (or the sidebar brand header in `CLIENT` layout) resets window position and size via `navMemory.resetWindowGeometry()`.

## Preserving Navigation State with `NightNavigationMemory`

Pass a shared `NightNavigationMemory` instance into `NightUiConfig` (done automatically by `NightApp`) so reopening the menu restores:
- Last selected category (`selectedCategoryIndex()`).
- Last selected tab per category (`tabForCategory(catIdx, tabCount)`).
- Last selected Client filter pill (`CLIENT_PILL_ALL = -1`, `CLIENT_PILL_PINNED = -2`, or tab index `>= 0`).
- Active `NightCatalog.SearchFilter`.
- Dragged window offset (`windowOffsetX()`, `windowOffsetY()`) and custom panel dimensions (`customPanelWidth()`, `customPanelHeight()`).

When bound to `NightConfigStore`, window offset and panel dimensions are also persisted to disk across game restarts.

## Built-in User Interactions & Shortcuts

`NightScreen` supports rich keyboard and mouse ergonomics automatically:

| Action | Trigger |
| --- | --- |
| **Open Card Detail View** | Right-click any card, click the upper body of a Client tile that has settings/choices, or click `Options` on a settings card. |
| **Toggle Card** | Left-click switch/header (Detailed), bottom strip (Client tile), or Overview chip. |
| **Pin / Unpin Card** | Hover a card and click its top pin icon, or click the pin button in Client Detail View header. |
| **Assign Keybind** | Left-click a bind pill, then press any key (with optional `Ctrl`/`Alt`/`Shift`) or `MB3+`. Press `Esc`/`Backspace`/`Delete` or right-click to clear. |
| **Keybind Options Modal** | Right-click any keybind pill to open `NightBindSettingsModal` (`Toggle` / `Hold` / `Auto`, assign, clear). |
| **Quick Cycle Bind Mode** | Middle-click a card's keybind pill to cycle `Toggle -> Hold -> Auto`. |
| **Focus Search** | Click the search box or press `Ctrl+F`. |
| **Type Exact Slider Value** | Click/right-click/double-click a slider's value label (or right-click the slider row in Detail View). Press `Enter` to apply, `Esc` to cancel. |
| **Nudge Slider / Range** | Hover a slider (or near a range slider handle) and scroll the mouse wheel. |
| **Navigate History** | Click Back / Forward arrows in Client header, click breadcrumb category name, or use `Mouse Button 4` / `Mouse Button 5`. |
| **Smart Escape** | `Esc` steps out cleanly in order: active modal -> inline text/slider edit -> custom section focus -> Overview dashboard -> Card Detail View -> active search/filter (if `smartEscape` is `true`) -> animated close. |
| **Scroll Active View** | Mouse wheel, drag scrollbar thumb, or `Up` / `Down` / `Page Up` / `Page Down`. |
| **Recenter Window** | Double-click the header bar (or Client sidebar title area). |
| **Close Smoothly** | Press the configured `isToggleCloseKey` (e.g., `Right Shift`), click the Close/Power button, or call `nightScreen.requestAnimatedClose()`. |

{% hint style="info" %}
`NightScreen` overrides Minecraft 26.3's `Screen#isInputCaptured()` and coordinates text-entry focus with `minecraft.textInputManager()` (`startTextInput(this)` / `stopTextInput(this)`) inside `syncTextInput()` and `removed()`. Check `nightScreen.isInputCaptured()` whenever your mod listens to custom keyboard hooks and needs to know whether the user is currently typing into search, a `NightControl.Text`, a slider numeric field, a modal text input, a custom section input, or listening for a keybind.
{% endhint %}

## Built-in Modals

### `NightColorPickerModal`
Opened automatically when clicking any `NightControl.ColorPicker` swatch, or manually via `actions.openModal(new NightColorPickerModal(colorControl, anchorX, anchorY))`:
- 2D **Saturation / Brightness** box + horizontal **Hue** rainbow bar.
- Optional **Alpha** bar over checkerboard when `control.allowAlpha()` is `true`.
- **8 Quick Swatches** (`OCEAN_SKY`, `EMERALD`, `ROSE_PINK`, `AMETHYST`, `AMBER_GOLD`, `CRIMSON`, `ICE_CYAN`, and white `0xFFFFFFFF`).
- Live hex input box supporting `#RGB`, `#RRGGBB`, `#AARRGGBB`, `Ctrl+V` hex paste, and a one-click **Copy** button.

### `NightBindSettingsModal`
Internal modal opened by right-clicking any card bind pill or `NightControl.Keybind` pill:
- Displays the target's icon and title, an **Assigned Key** button (click to listen, right-click or click **Clear** to unbind), and—for toggleable targets—radio rows for `BindMode.TOGGLE`, `BindMode.HOLD`, and `BindMode.AUTO` with descriptions and short tags (`T`, `H`, `A`).

## How `NightDetailView` Adapts to Card Style

`NightDetailView` inspects `theme.effectiveCardStyle()`:
- **`NightCardStyle.CLIENT_TILE`:** Renders a clean header bar with a tile icon box, pin button, master toggle/action button, and stacked rounded **group cards**. Every `NightControl.Separator` starts a new titled group card; choices and keybind rows render inline with sliding accent pill indicators.
- **`NightCardStyle.DETAILED`:** Renders a Back button header with an active setting count badge, a dedicated keybind bar, a full-width choice pill strip, and a **two-column glass cell grid** where controls without `fullWidth(true)` pair side-by-side.

## How `NightClientOverview` Works

`NightClientOverview(NightCatalog catalog, Runnable onSave)` builds a live `NightDashboardProvider.Snapshot` every frame from `NightSessionTracker` and `catalog`:
1. **Hero Banner:** Player avatar (circular face + hat layer via `NightRender.drawCircularPlayerAvatar`), online status dot, username, world/dimension/biome subtitle, session duration badge, and clickable coordinates badge (copies `"X Y Z (Dimension)"` to clipboard).
2. **4 Stat Cards:** **Distance** (walk/sprint breakdown), **Explored** (visited biomes + Y-elevation span), **Activity** (swings + jumps), and **World Time** (in-game day/clock + played duration).
3. **Two-Column Split:** **Pinned & Active** (up to 6 clickable chips—pinned visible cards first, then enabled toggleable cards outside the `"settings"` and `"nightlib_settings"` categories) alongside **Recent Activity** (latest 4 events from `NightSessionTracker`).
4. **Quick Actions Strip:** **Copy Coords**, **Edit HUD**, **Save Setup** (if `onSave != null`), and **Turn All Off** (danger-styled button calling `catalog.disableMatching(c -> !c.id().startsWith("nl_"))`).
