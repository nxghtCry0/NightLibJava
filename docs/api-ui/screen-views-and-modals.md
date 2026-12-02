---
description: Complete API reference for NightCardsView, NightDetailView, NightDashboardView, NightClientOverview, NightControlsRenderer, NightColorPickerModal, and NightBindSettingsModal in dev.nightlib.screen.
---

# Screen Views, Controls & Modals

Package: `dev.nightlib.screen`

This page documents all view renderers, the built-in player overview provider, the control row/cell renderer, and the built-in modal dialogs.

---

## `NightCardsView`

```java
final class NightCardsView // package-private (dev.nightlib.screen)
```

Renders the main catalog grids (Classic cards, compact list rows, Client square tiles), card keybind badges, and global search results.

### Package-Private Methods

| Signature | Description |
| --- | --- |
| `static void renderClientCategoryView(GuiGraphicsExtractor, NightUiConfig, NightScreenState, NightScreenActions, NightCategory category, int clientPill, float panelW, float panelH, float lx, float ly, float animDt, float dt, float panelAlpha, boolean interactive)` | Dispatches based on `clientPill`: delegates to `renderActiveTab` when targeting a specific tab index or single-tab `CLIENT_PILL_ALL`; collects deduplicated pinned cards (falling back across all categories if the active category has none, or displaying an empty hint) for `CLIENT_PILL_PINNED`; or merges all visible cards across all tabs in the category for multi-tab `CLIENT_PILL_ALL`. |
| `static void renderActiveTab(GuiGraphicsExtractor, NightUiConfig, NightScreenState, NightScreenActions, NightTab tab, boolean pillBarVisible, float panelW, float panelH, float lx, float ly, float animDt, float dt, float panelAlpha, boolean interactive)` | Renders a single `NightTab` including its optional `topSection()`, card grid using `tab.layoutMode()`, optional `customSection()` footer section, or footer hint text. |
| `static void renderCard(GuiGraphicsExtractor, NightUiConfig, NightScreenState, NightScreenActions, NightCard card, float x, float y, float w, float h, float radius, float lx, float ly, float animDt, float dt, float alpha, boolean interactive, boolean compactRow)` | Renders a Classic glass card (`72 px` height without body widget, `96 px` with choices or quick control) or a `COMPACT_LIST` row (`43 px` height). Includes dynamic hover lighting (`drawDynamicThemedGlassCard`), icon, title, subtitle (swapping to hovered choice description when hovering a choice), toggle switch / instant action pill / options pill, keybind pill, hover/active pin icon, inline choice circles, or embedded `quickControl()` row. |
| `static float renderKeybindPill(GuiGraphicsExtractor, NightUiConfig, NightScreenState, NightScreenActions, String itemId, float rightEdgeX, float topY, float lx, float ly, float parentHover, float alpha, boolean alwaysVisible, boolean registerHitbox)` | Renders a card's keybind badge (`Press...`, bound label, or `Bind`, plus `• H` / `• A` mode suffix for non-`TOGGLE` toggleable cards) right-aligned to `rightEdgeX`. Uses rounded keycap styling in `CLIENT_TILE` card style and capsule styling in `DETAILED` style. Returns total horizontal space consumed (`pillW + 5.0f`), or `0.0f` when hidden or `config.keybinds() == null`. |
| `static void renderSearchResults(GuiGraphicsExtractor, NightUiConfig, NightScreenState, NightScreenActions, float panelW, float panelH, float lx, float ly, float animDt, float panelAlpha, boolean interactive)` | Queries `config.catalog().search(state.searchQuery, filter, config.keybinds())` and renders a 2-column (or 3-column at `areaW >= 690.0f`) grid of `56 px`-tall result cards. Highlights matched control labels (`Setting: <label>`) with click-to-jump support, or renders up to 2 wrapped summary lines. |

### Grid Column & Tile Sizing Rules

* **Client Tiles (`NightCardStyle.CLIENT_TILE`, when `mode != COMPACT_LIST`)**:
  * `AUTO_GRID`: 4 columns when `areaW >= 510f`, 3 when `>= 365f`, 2 when `>= 220f`, else 1.
  * Fixed tile height `68.0f` with a `17.5f` bottom toggle/title strip, `8.5f` column and row gaps, centered large icon (`26.5f` item / `22.0f` texture), top-left pin icon, and top-right settings slider indicator + keybind badge on hover.
* **Classic Detailed / Compact Cards**:
  * `AUTO_GRID`: 3 columns when `areaW >= 690f`, 1 when `< 420f`, else 2.
  * Row heights: `43.0f` (`COMPACT_LIST`), `96.0f` (row contains choices or visible `quickControl`), or `72.0f` (summary-only row).
* **Cascade & Scroll Physics**: Cards apply staggered entry (`cascadeFactor`: `slot * 0.07f` delay over `0.60f`), `accordionShift`, velocity lag (`-velocity * 0.0038f * (row + 1)` clamped to `±3.0f`), and `edgeFadeAlpha`.

---

## `NightDetailView`

```java
final class NightDetailView // package-private (dev.nightlib.screen)
```

Renders the dedicated settings view opened when right-clicking a card, clicking its Options button, or clicking a Client tile that has extra controls/choices/custom sections.

### Package-Private Entry Point

| Signature | Description |
| --- | --- |
| `static void render(GuiGraphicsExtractor, NightUiConfig, NightScreenState, NightScreenActions, String cardId, float panelW, float panelH, float lx, float ly, float animDt, float dt, float alpha, boolean interactive)` | Looks up `cardId` in `config.catalog()` and renders either `renderClientDetail(...)` (when `theme.effectiveCardStyle() == NightCardStyle.CLIENT_TILE`) or `renderClassicDetail(...)` (when `DETAILED`). |

### Presentation Modes

* **Client Detail (`CLIENT_TILE`)**:
  * Top summary card (`headerH = 36.0f`) with Back button (only in `CLASSIC` layout; `CLIENT` layout uses the header breadcrumb), framed icon box, title + summary/subtitle, optional `NightHeaderAccessory`, pin button, and master `Enabled`/`Disabled` switch or action button.
  * Groups controls into rounded panel containers split whenever a `NightControl.Separator` is encountered. Choices render in the first group as a right-aligned sliding segmented control (`30.0f` height). Bindable cards append a `"Shortcut"` group at the bottom with a sliding `BindMode` selector, key pill, and clear `X` button.
  * Supports `pendingScrollToControlId` highlight/auto-scroll and trailing `card.customSection()`.
* **Classic Detail (`DETAILED`)**:
  * Glass header card (`headerH = 35.0f`) with Back pill, icon, title, optional `NightHeaderAccessory`, master switch / action pill, keybind pill, non-separator setting count pill (`N Settings`), and summary line.
  * Optional full-width Keybind glass row (`28.5f` height) with sliding `BindMode` selector, key button, and clear button.
  * Optional full-width Mode bar (`25.0f` or `34.0f` height if any choice has a description) showing all `NightChoice` segments and dynamic description preview.
  * Auto-packed 2-column grid of glass control cells (`colGap = 8.0f`, `rowGap = 5.5f`); `isFullWidth()` controls and `Separator`s span the full width. Draws subtle top/bottom accent scroll-shadow indicators when `maxScroll > 2.0f`.

---

## `NightDashboardView`

```java
final class NightDashboardView // package-private (dev.nightlib.screen)
```

Renders the scrollable Overview dashboard whenever `state.dashboardOpen` is active (toggled via the player avatar button) and `config.dashboard() != null`.

### Package-Private Entry Point

| Signature | Description |
| --- | --- |
| `static void render(GuiGraphicsExtractor, Minecraft, NightUiConfig, NightScreenState, NightScreenActions, float panelW, float panelH, float lx, float ly, float animDt, float alpha, boolean interactive)` | Calls `config.dashboard().buildSnapshot(minecraft)` and lays out four stacked sections inside `state.dashboardScroller`. |

### Dashboard Sections

1. **Hero Player & World Banner (`56.0f` height)**: Back button (Classic layout only), `17.5f`-radius circular player avatar with dual-accent ring and active status dot (`theme.successColor()` vs `#8C94A0`), title (`snapshot.title()`), optional badge pill, subtitle, and clickable `LocationBadge` box (`130–226 px` wide) that copies `clipboardText()` to the system clipboard on click.
2. **Session Milestone Stat Cards (`66.0f` height each)**: Up to 4 columns when `areaW >= 480.0f` (else up to 2). Each card shows an icon badge, label, large value, detail text, and a bottom accent-to-secondary progress bar (`st.progress()` clamped to `[0, 1]`).
3. **Two-Column Split (`122.0f` height)** (shown when `snapshot.showPinnedAndActive()` or `!activity.isEmpty()`):
   * **Left — Pinned & Active**: Up to 6 quick-access `NightCard` chips (pinned cards first, then active toggleable cards excluding categories `"settings"` and `"nightlib_settings"`). Left-click toggles/triggers/opens detail; right-click opens detail.
   * **Right — Recent Activity**: Up to 4 `ActivityItem` rows (`23.5f` pitch) with icon badge, title, detail, and right-aligned `timeAgo`.
4. **Quick Actions Strip (`33.5f` height)**: Equal-width row of `DashboardAction` glass buttons (danger actions styled with `theme.dangerColor()`).

---

## `NightClientOverview`

```java
public final class NightClientOverview implements NightDashboardProvider
```

Built-in, ready-to-use `NightDashboardProvider` that integrates live data from `NightSessionTracker` and `NightCatalog`.

### Constructor

| Signature | Description |
| --- | --- |
| `public NightClientOverview(NightCatalog catalog, Runnable onSave)` | Creates an overview provider bound to `catalog` (optional, enables active-status checks and the **Turn All Off** button) and `onSave` (optional, enables the **Save Setup** button). |

### Public Methods

| Signature | Return Type | Description |
| --- | --- | --- |
| `public boolean hasActiveStatus()` | `boolean` | Returns `true` when `NightSessionTracker.isInWorld()` or `(catalog != null && catalog.activeCardCount() > 0)`. |
| `public Snapshot buildSnapshot(Minecraft mc)` | `NightDashboardProvider.Snapshot` | Builds a live `Snapshot` containing: player username, world/dimension/biome subtitle (or Main Menu status), `"Session <duration>"` badge, clickable XYZ/facing/XP/HP/speed `LocationBadge`, 4 `StatCard`s (**Distance**, **Explored**, **Activity**, **World Time**), up to 5 recent `NightSessionTracker.ActivityEntry` items, `showPinnedAndActive = true`, and up to 4 `DashboardAction` buttons (**Copy Coords** when in-world/visited, **Edit HUD**, **Save Setup** when `onSave != null`, and danger **Turn All Off** disabling cards whose ID does not start with `"nl_"`). |

### Usage Example

```java
import dev.nightlib.screen.NightClientOverview;
import dev.nightlib.screen.NightUiConfig;

NightUiConfig config = NightUiConfig.builder(catalog)
    .dashboard(new NightClientOverview(catalog, () -> configStore.save()))
    .build();
```

---

## `NightControlsRenderer`

```java
final class NightControlsRenderer // package-private (dev.nightlib.screen)
```

Measures and renders every `NightControl` subtype across three presentation contexts: Classic detail glass cells, compact inline card quick-controls, and Client grouped-panel rows.

### Package-Private Methods

| Signature | Return Type | Description |
| --- | --- | --- |
| `static float measureCellHeight(NightControl control)` | `float` | Returns Classic cell height: `Separator` `20.0f`, `Custom` `control.preferredHeight()`, `Text` `38.0f`, `RangeSlider` `36.0f`/`31.0f`, `Slider` `35.0f`/`30.0f`, others `32.0f`/`26.5f` (with/without description). |
| `static void renderControlCell(GuiGraphicsExtractor, NightUiConfig, NightScreenState, NightScreenActions, NightControl, float x, float y, float w, float h, float radius, float lx, float ly, float animDt, float dt, float alpha, boolean interactive)` | `void` | Renders a Classic glass card wrapper (or full-width `Separator`), decays `animHighlight`, pushes hover tooltips, and delegates body drawing to `renderInlineControlRow(..., compact = false)`. |
| `static void renderInlineControlRow(GuiGraphicsExtractor, NightUiConfig, NightScreenState, NightScreenActions, NightControl row, float x, float y, float w, float h, float lx, float ly, float animDt, float dt, float alpha, boolean interactive, boolean compact)` | `void` | Renders all `NightControl` variants (`Toggle`, `Slider`, `RangeSlider`, `Select`, `Text`, `ColorPicker`, `Keybind`, `Action`, `Custom`, `Separator`) in either compact card-body layout or Classic cell layout, registering per-frame hitboxes in `NightScreenState`. |
| `static float measureClientRowHeight(NightControl control)` | `float` | Returns Client grouped-row height: `Separator` `16.0f`, `Custom` `control.preferredHeight()`, `Text` `31.0f`/`26.5f`, `Slider` & `RangeSlider` `30.5f`/`26.0f`, others `30.0f`/`25.5f` (with/without description). |
| `static void renderClientControlRow(GuiGraphicsExtractor, NightUiConfig, NightScreenState, NightScreenActions, NightControl, float x, float y, float w, float h, boolean roundTop, boolean roundBot, float groupRadius, float lx, float ly, float animDt, float dt, float alpha, boolean interactive)` | `void` | Renders a clean horizontal Client settings row with selective top/bottom hover fill rounding, right-aligned widgets (inline value boxes for sliders/ranges, `< Value >` chevron selector for `Select`, dark swatch pill for `ColorPicker`, inline text box, keybind/mode pills, and two-step confirm button for `Action`). |

### Supported Control Interaction Summary

| `NightControl` Subtype | Registered Hitbox | Interaction |
| --- | --- | --- |
| `NightControl.Toggle` | `ToggleHit` | Left-click toggles boolean value. |
| `NightControl.Slider` | `SliderHit` | Left-drag track, mouse wheel ±1 step, click value box or double-click / right-click to type an exact number. |
| `NightControl.RangeSlider` | `RangeSliderHit` | Left-drag nearer thumb (anchored to opposite thumb), mouse wheel steps nearer thumb, click low/high value boxes or double-click/right-click to type. |
| `NightControl.Select` | `SelectHit` | Left-click cycles forward (left chevron zone in Client row cycles backward); right-click cycles backward. |
| `NightControl.Text` | `TextHit` | Click box to focus (`Backspace`, `Ctrl+Backspace`, `Delete`, `Ctrl+V` filtered paste, `Ctrl+C` copy when not password); click `X` to clear. |
| `NightControl.ColorPicker` | `ColorHit` | Click swatch pill to open `NightColorPickerModal`. |
| `NightControl.Keybind` | `KeybindCtrlHit` | Left-click key pill to capture bind; right-click key pill to open `NightBindSettingsModal`; left/right-click mode pill to cycle `BindMode` forward/backward. |
| `NightControl.Action` | `ActionHit` | Click triggers `onTrigger()`; if `isConfirmRequired()`, first click enters a `2.4f`-second red `"Confirm?"` state. |
| `NightControl.Custom` | `CustomCtrlHit` | Delegates rendering to `renderer()` and left-clicks to `clickHandler()`. |
| `NightControl.Separator` | *(none)* | Visual section divider (Classic) or starts a new grouped container (Client). |

---

## `NightColorPickerModal`

```java
public final class NightColorPickerModal implements NightModal
```

Floating modal popover for editing any `NightControl.ColorPicker` via HSB, optional alpha, quick preset swatches, or typed/pasted hex codes.

### Constructor

| Signature | Description |
| --- | --- |
| `public NightColorPickerModal(NightControl.ColorPicker control, float anchorX, float anchorY)` | Creates a picker modal anchored near `(anchorX, anchorY)` in panel-local coordinates and initializes its HSB/alpha/hex state from `control.get()`. |

### Layout & Features

* **Dimensions**: `186.0f × 198.0f` when `control.allowAlpha()` is `true`, or `186.0f × 176.0f` when `false`; automatically clamped inside panel bounds with a dark backdrop veil.
* **Saturation / Brightness Box (`166 × 78`)**: Horizontal white→pure-hue gradient overlaid with transparent→black vertical gradient; draggable cursor updates `sat` and `bri` live.
* **Hue Rainbow Bar (`166 × 8`)**: 6-segment RGB rainbow spectrum (`0°–360°`).
* **Alpha Bar (`166 × 8`, optional)**: Checkerboard background with transparent→opaque horizontal gradient when `control.allowAlpha()` is `true`.
* **8 Quick Swatches**: `OCEAN_SKY`, `EMERALD`, `ROSE_PINK`, `AMETHYST`, `AMBER_GOLD`, `CRIMSON`, `ICE_CYAN`, and `0xFFFFFFFF` (preserving current alpha when alpha is enabled).
* **Preview, Hex Input & Copy Button**: Checkerboard color preview square, editable hex field (`#RRGGBB` max 7 chars or `#AARRGGBB` max 9 chars, supporting `Ctrl+V` clipboard paste via `NightColor.parseHex`, `Ctrl+Backspace` reset to `#`, `Enter` commit, `Esc` cancel), and a `Copy` button writing `control.hexLabel()` to clipboard.

### Public Methods (`NightModal`)

| Signature | Return Type | Behavior |
| --- | --- | --- |
| `public void render(GuiGraphicsExtractor, NightScreenActions, float panelW, float panelH, float mouseX, float mouseY, float animDt, float alpha)` | `void` | Draws backdrop scrim, glass modal panel, title, close `X`, SB box, hue bar, optional alpha bar, quick swatches, preview, hex field, and Copy button. |
| `public boolean onMouseClicked(NightScreenActions, float localX, float localY, int button)` | `boolean` | Commits hex and closes on outside click or `X`; begins drag on SB/hue/alpha bars; applies quick swatches; copies hex; focuses hex field. |
| `public boolean onMouseDragged(NightScreenActions, float localX, float localY, int button)` | `boolean` | Updates active drag region (`SB_BOX`, `HUE_BAR`, `ALPHA_BAR`), pushes ARGB to `control.set(...)`, and plays `playSliderScrub(...)`. |
| `public boolean onMouseReleased(NightScreenActions, float localX, float localY, int button)` | `boolean` | Ends active drag and triggers `actions.triggerAutoSave()`. |
| `public boolean onKeyPressed(NightScreenActions, KeyEvent event)` | `boolean` | Handles `Escape` (exits hex editing or closes modal), `Enter` (commits hex & auto-saves), `Backspace` / `Ctrl+Backspace`, and `Ctrl+V` hex paste. |
| `public boolean onCharTyped(NightScreenActions, CharacterEvent event)` | `boolean` | Accepts `#` (at start) and hex digits `0-9`, `a-f`, `A-F` (uppercased) while `hexEditing` is active. |
| `public boolean isTextInputFocused()` | `boolean` | Returns `true` while the hex input field is focused. |
| `public void onClose(NightScreenActions actions)` | `void` | Resets `hexEditing = false` and clears active drag state. |

### Usage Example

```java
import dev.nightlib.model.NightControl;
import dev.nightlib.model.NightScreenActions;
import dev.nightlib.screen.NightColorPickerModal;

// Opening a color picker modal programmatically from a custom NightSection or NightControl.Custom click handler:
public void openCustomPicker(NightScreenActions actions, NightControl.ColorPicker colorControl, float localX, float localY) {
    actions.openModal(new NightColorPickerModal(colorControl, localX, localY));
}
```

---

## `NightBindSettingsModal`

```java
final class NightBindSettingsModal implements NightModal // package-private (dev.nightlib.screen)
```

Popover modal opened when right-clicking a card keybind badge or a `NightControl.Keybind` pill. Allows rebinding keys/mouse buttons, clearing binds, and picking a `BindMode`.

### Package-Private Factories

| Signature | Description |
| --- | --- |
| `static NightBindSettingsModal forCardOrTarget(NightUiConfig config, NightScreenState state, String targetId, float anchorX, float anchorY)` | Resolves card title, icon, and `allowModeSwitch = (card == null || card.isToggleable())` for a catalog/provider bind target. |
| `static NightBindSettingsModal forControl(NightUiConfig config, NightScreenState state, NightControl.Keybind control, float anchorX, float anchorY)` | Targets `control.bindTargetId()` through `config.keybinds()`, or binds directly to `control` in standalone mode when `config.keybinds() == null`. |

### Behavior & Layout

* **Dimensions**: `194.0f × 145.5f` when `allowModeSwitch` is `true`, or `194.0f × 61.5f` for action-only binds.
* **Assigned Key Row**: Shows a pulsing `"Press key..."` button while capturing, `"Click to bind"` when unbound, or the formatted bind label alongside a `"Clear"` danger button when bound. Right-clicking the key button clears the bind immediately.
* **Behaviour Radio List** (when `allowModeSwitch == true`): Displays all `BindMode.values()` (`Toggle`, `Hold`, `Auto`) with radio rings, concise descriptions, and short tags (`T`, `H`, `A`).
* **Input Handling**: Captures `MOUSE_BUTTON_MIDDLE` and `>= MOUSE_BUTTON_4` while listening; right-click while listening clears the bind; `Escape` exits listening first, then closes the modal on a second press. Clicking outside the modal or on `X` cancels listening and closes the modal.
