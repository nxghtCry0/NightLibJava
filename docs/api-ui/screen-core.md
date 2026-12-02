---
description: Complete API reference for NightScreen, NightUiConfig, NightNavigationMemory, NightScreenState, and NightChrome in dev.nightlib.screen.
---

# Screen Core & Configuration

Package: `dev.nightlib.screen`

This page covers the core window controller (`NightScreen`), its immutable configuration (`NightUiConfig`), persistent session geometry/navigation state (`NightNavigationMemory`), and the package-private state and chrome layer (`NightScreenState`, `NightChrome`).

---

## `NightScreen`

```java
public class NightScreen extends Screen implements NightScreenActions
```

The primary animated Minecraft GUI screen in NightLib. `NightScreen` manages:

* Scaled, centered, draggable, and resizable floating panel presentation (supporting both `NightLayoutStyle.CLASSIC` and `NightLayoutStyle.CLIENT`).
* Smooth opening/closing scale animations driven by `NightTheme.motionCurve()` and `NightTheme.animationSpeedScale()`.
* Category, tab, client filter-pill, detail view, and overview dashboard navigation with a 32-entry back/forward history stack (`Mouse Button 4` / `Mouse Button 5` and header buttons).
* Global live search (`Ctrl+F`) with `NightCatalog.SearchFilter` cycling (`ALL`, `ACTIVE` `"Enabled"`, `PINNED`, `BOUND`).
* Raw keyboard and mouse-button bind capture (`onRawKeyForBind` / `onRawMouseButtonForBind`) invoked by NightLib's input mixins.
* Inline control interaction (toggles, slider drag/wheel/typed numeric editing, dual-thumb range sliders, selects, text fields with copy/paste, color picker modal launch, keybind controls, two-step confirmation actions, and custom controls/sections).

### Constructor

| Signature | Description |
| --- | --- |
| `public NightScreen(NightUiConfig config)` | Initializes the screen with `config.title()`, clamps initial `selectedCategoryIndex` and `selectedTabIndex` from `config.navigationMemory()` against `config.catalog().visibleCategories()`, and records the initial navigation history entry. |

### Public Methods

| Signature | Return Type | Description |
| --- | --- | --- |
| `public final NightUiConfig config()` | `NightUiConfig` | Returns the immutable configuration passed to the constructor. |
| `public NightTheme theme()` | `NightTheme` | Implements `NightScreenActions`. Returns `config.theme()`. |
| `public NightSoundSink sounds()` | `NightSoundSink` | Implements `NightScreenActions`. Returns `config.sounds()`. |
| `public float elapsedSeconds()` | `float` | Implements `NightScreenActions`. Returns elapsed time in seconds since the screen opened (accumulated from raw clamped `dt`). |
| `public float panelWidth()` | `float` | Implements `NightScreenActions`. Computes effective local panel width: uses `navigationMemory().customPanelWidth()` if `> 0`, else `Math.max(config.defaultPanelWidth(), 748.0f)` in `CLIENT` layout or `config.defaultPanelWidth()` in `CLASSIC`, clamped to `[minPanelWidth, maxPanelWidth]`. |
| `public float panelHeight()` | `float` | Implements `NightScreenActions`. Computes effective local panel height: uses `navigationMemory().customPanelHeight()` if `> 0`, else `Math.max(config.defaultPanelHeight(), 448.0f)` in `CLIENT` layout or `config.defaultPanelHeight()` in `CLASSIC`, clamped to `[minPanelHeight, maxPanelHeight]`. |
| `public boolean isPauseScreen()` | `boolean` | Overrides `Screen`. Returns `config.pauseGame()`. |
| `public boolean isInputCaptured()` | `boolean` | Overrides `Screen`. Returns `true` if any text input or keybind listener is active: search bar focus, focused `NightControl.Text`, inline slider/range-slider numeric typing, active modal with `isTextInputFocused()`, active `NightSection` with `isTextInputFocused()`, or listening for a card/standalone keybind. |
| `public boolean onRawKeyForBind(int keyCode, int modifiers)` | `boolean` | Handles raw GLFW key presses while listening for a keybind (called by `NightLibClient.onKeyInput`). `KEY_ESCAPE`, `KEY_BACKSPACE`, or `KEY_DELETE` clears the bind to `NightInputBind.NONE`; pure modifier keys (`Shift`, `Ctrl`, `Alt`) are consumed without binding; `config.isCancelBindKey()` cancels card-bind listening without clearing; any positive key code assigns `NightInputBind.key(keyCode, modifiers)` and records a session event + toast. |
| `public boolean onRawMouseButtonForBind(int button)` | `boolean` | Handles raw mouse clicks while listening for a keybind. Binds `MOUSE_BUTTON_MIDDLE` or buttons `>= MOUSE_BUTTON_4` (`NightInputBind.mouse(button)`). Left/right clicks return `false` so `mouseClicked` can cancel or clear the bind. |
| `public void syncTextInput()` | `void` | Implements `NightScreenActions`. Synchronizes Minecraft 26.3's IME/text-input state: calls `minecraft.textInputManager().startTextInput(this)` when search, a focused `NightControl.Text`, inline slider/range-slider numeric typing, a modal with `isTextInputFocused()`, or a custom `NightSection` with `isTextInputFocused()` is active; otherwise calls `minecraft.textInputManager().stopTextInput(this)`. |
| `public void requestAnimatedClose()` | `void` | Begins the close animation (`state.closing = true`), clears bind listeners, search focus, modals, and inline inputs, plays `config.sounds().playClose()`, and calls `triggerAutoSave()`. The screen calls `minecraft.gui.setScreen(null)` once `openProgress <= 0.01f`. |
| `public void requestClose()` | `void` | Implements `NightScreenActions`. Delegates to `requestAnimatedClose()`. |
| `public void closeOverlays()` | `void` | Implements `NightScreenActions`. Closes dashboard, detail view, active modal, and unfocuses inline inputs. |
| `public void openModal(NightModal modal)` | `void` | Implements `NightScreenActions`. Closes any previous modal via `onClose(this)`, sets `state.activeModal = modal`, resets `state.modalAnim = 0.0f`, and calls `syncTextInput()`. |
| `public void closeModal()` | `void` | Implements `NightScreenActions`. Calls `onClose(this)` on the active modal, clears it, and calls `syncTextInput()`. |
| `public void openHudEditor()` | `void` | Implements `NightScreenActions`. If `config.hudManager() != null`, calls `minecraft.gui.setScreen(new NightHudEditorScreen(config.hudManager(), this, config.sounds(), this::triggerAutoSave))`. |
| `public void refreshDashboardAnimation()` | `void` | Implements `NightScreenActions`. Resets `state.dashboardOpenTime = state.elapsedSeconds`. |
| `public void openCardDetail(String cardId, float localX, float localY)` | `void` | Implements `NightScreenActions`. Opens `NightDetailView` for `cardId` (if present in catalog), closes dashboard/search/inline inputs, resets detail scroll, syncs master toggle animation, records navigation history, spawns a 26 px accent ripple at `(localX, localY)`, and plays click sound (`1.10f`). |
| `public void openCardDetailAndHighlight(String cardId, String controlId, float localX, float localY)` | `void` | Implements `NightScreenActions`. Calls `openCardDetail(...)` and sets `state.pendingScrollToControlId = controlId` so `NightDetailView` scrolls to and pulses that control. |
| `public void showToast(String message)` | `void` | Implements `NightScreenActions`. Displays a bottom-edge confirmation toast for `2.1f` seconds when `config.theme().toastsEnabled()` is `true` and `message` is non-empty. |
| `public void pushTooltip(String title, String body, float anchorX, float anchorY)` | `void` | Implements `NightScreenActions`. Queues a hover tooltip rendered at the end of the current frame by `NightChrome.renderTooltip(...)`. |
| `public void spawnRipple(float x, float y, float maxRadius, int color)` | `void` | Implements `NightScreenActions`. Adds an expanding circular ripple (capped at 18 concurrent ripples). |
| `public void triggerAutoSave()` | `void` | Implements `NightScreenActions`. Invokes `config.onAutoSave().run()` if non-null. |
| `public void onClose()` | `void` | Overrides `Screen`. Clears listeners/modals/inputs, invokes `triggerAutoSave()`, and calls `super.onClose()`. |
| `public void removed()` | `void` | Overrides `Screen`. Stops active text input via `minecraft.textInputManager().stopTextInput(this)` and delegates to `super.removed()`. |
| `public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a)` | `void` | Overrides `Screen`. Extracts panorama via `extractPanorama(graphics, a)` when `minecraft.level == null`, optional `extractBlurredBackground(graphics)` when `theme.blurEnabled()`, and a dark scrim (`NightColor.argb(scrimAlpha, 8, 10, 15)` using `theme.backdropScrimAlpha(easeOutCubic(openProgress))`). |
| `public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a)` | `void` | Overrides `Screen`. Calls `BlockIconRenderer.beginGuiFrame()` at frame start, advances animations and scrollers (closing via `minecraft.gui.setScreen(null)` when `openProgress <= 0.01f`), computes responsive UI scale (`Math.clamp(baseFit * uiSizeScale, 0.42f, Math.max(0.42f, maxFit))` where `baseFit = Math.min(1.22f, maxFit)`), transforms `graphics.pose()` into panel-local space, and renders chrome, active view, modal, ripples, inside-panel notifications, tooltip, and toast. |
| `public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)` | `boolean` | Routes wheel input in order: active modal → left rail/sidebar scroller → hovered `Slider` (step ±1) → hovered `RangeSlider` (steps nearer thumb ±1) → active custom `NightSection`s → active view scroller (`-scrollY * 28.0`). |
| `public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick)` | `boolean` | Routes clicks in panel-local coordinates: active modal, active keybind capture (right-click clears, left-click cancels), middle-click bind badge mode cycle, right-click actions (open `NightBindSettingsModal`, cycle select backward, numeric-edit slider/range, open card detail, or step back from dashboard/detail), Mouse 4/5 history navigation, header controls, double-click header/brand to re-center window, drag/resize grips, scrollbar drag, cards, choices, inline controls, and custom sections. |
| `public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY)` | `boolean` | Handles active modal drag, window move, window resize (clamped to resize bounds), scrollbar thumb drag, slider drag, range slider drag (anchored to opposite thumb), and custom sections. |
| `public boolean mouseReleased(MouseButtonEvent event)` | `boolean` | Releases active modal, window drag/resize (with auto-save), scrollbar drag, slider/range drag (with auto-save), and custom sections. |
| `public boolean keyPressed(KeyEvent event)` | `boolean` | Handles keybind listening, active modal, numeric slider/range typing (`Enter` commits, `Esc` cancels, `Backspace`/`Ctrl+Backspace`), focused `NightControl.Text` (`Enter`/`Esc` unfocuses & saves, `Ctrl+V` filtered paste, `Ctrl+C` copy if not password), `Escape` step-back hierarchy (custom section focus → dashboard → detail → search if `smartEscape` → animated close), `Ctrl+F` search focus, arrow/PageUp/PageDown scrolling (`±44` / `±140`), `onUnhandledKeyPressed`, and `isToggleCloseKey`. |
| `public boolean charTyped(CharacterEvent event)` | `boolean` | Routes printable characters (`cp >= 32 && cp != 127`) to active modal, slider/range numeric buffers (digits, leading `-`, single `.`, max 12 chars), focused `NightControl.Text`, custom sections, or search query (max 36 chars; ignores leading `` ` ``). |

### Protected Methods

| Signature | Description |
| --- | --- |
| `protected void init()` | Calls `super.init()` and plays `config.sounds().playOpen()` once per screen instance (`state.playedOpenSound`). |

### Usage Example

```java
import dev.nightlib.model.NightCatalog;
import dev.nightlib.screen.NightClientOverview;
import dev.nightlib.screen.NightNavigationMemory;
import dev.nightlib.screen.NightScreen;
import dev.nightlib.screen.NightUiConfig;
import dev.nightlib.theme.MutableNightTheme;
import net.minecraft.client.Minecraft;

NightUiConfig config = NightUiConfig.builder(catalog)
    .title("My Mod")
    .sidebarBrandTitle("MY MOD")
    .sidebarSubtitle("Fabric 26.3")
    .theme(theme)
    .dashboard(new NightClientOverview(catalog, this::saveConfig))
    .navigationMemory(navMemory)
    .showSaveButton(true)
    .onSave(this::saveConfig)
    .onAutoSave(this::saveConfig)
    .build();

Minecraft.getInstance().gui.setScreen(new NightScreen(config));
```

---

## `NightUiConfig`

```java
public final class NightUiConfig
```

Immutable configuration object built via `NightUiConfig.builder(NightCatalog)`. Every getter returns the resolved, non-null (where applicable) value.

### Static Factory

| Signature | Return Type | Description |
| --- | --- | --- |
| `public static Builder builder(NightCatalog catalog)` | `NightUiConfig.Builder` | Creates a builder for the required non-null `catalog`. |

### Getters & Default Values

| Getter | Return Type | Default Value | Description |
| --- | --- | --- | --- |
| `catalog()` | `NightCatalog` | *(required)* | The catalog of categories, tabs, cards, and controls. |
| `title()` | `Component` | `Component.literal("NightLib")` | Screen title passed to `Screen` and fallback header text. |
| `sidebarBrandTitle()` | `String` | `title.getString().toUpperCase(Locale.ROOT)` | Brand heading drawn at the top of the Client layout sidebar. |
| `sidebarSubtitle()` | `String` | `"Fabric 26.3"` | Subtitle shown below username in the Client sidebar footer when not in a world. |
| `allowLayoutSwitch()` | `boolean` | `true` | Controls whether layout switching is permitted (also surfaced in `NightThemeStudio`). |
| `defaultPanelWidth()` | `float` | `668.0f` | Default local panel width (Client layout enforces at least `748.0f` when no custom width is set). |
| `defaultPanelHeight()` | `float` | `432.0f` | Default local panel height (Client layout enforces at least `448.0f` when no custom height is set). |
| `minPanelWidth()` | `float` | `536.0f` | Minimum allowed panel width during resize. |
| `maxPanelWidth()` | `float` | `940.0f` | Maximum allowed panel width (`Math.max(minPanelWidth, maxPanelWidth)`). |
| `minPanelHeight()` | `float` | `340.0f` | Minimum allowed panel height during resize. |
| `maxPanelHeight()` | `float` | `640.0f` | Maximum allowed panel height (`Math.max(minPanelHeight, maxPanelHeight)`). |
| `draggableWindow()` | `boolean` | `true` | Allows dragging the panel via the empty header bar (or Client sidebar brand area); double-clicking resets window geometry. |
| `resizableWindow()` | `boolean` | `true` | Renders the bottom-right resize grip and permits corner drag resizing. |
| `pauseGame()` | `boolean` | `false` | Returned from `NightScreen.isPauseScreen()`. |
| `theme()` | `NightTheme` | `NightThemeContext.current()` | Theme instance used to style the entire screen. |
| `sounds()` | `NightSoundSink` | `NightSoundSink.SILENT` | UI sound sink for open/close, click, tab, scrub, type, and notify cues. |
| `keybinds()` | `NightKeybindProvider` | `null` | Optional keybind provider; when `null`, card keybind pills are omitted and `NightControl.Keybind` operates in standalone mode. |
| `dashboard()` | `NightDashboardProvider` | `null` | Optional overview/dashboard provider; enables the avatar button in the header (Classic) or sidebar footer (Client). |
| `notifications()` | `NightNotificationOverlay` | `null` | Optional overlay whose `renderInsidePanel(...)` is drawn over the panel. |
| `hudManager()` | `NightHudManager` | `null` | Optional HUD manager; when non-null and non-empty, displays the `HUD` / `Edit HUD` button. |
| `searchEnabled()` | `boolean` | `true` | Shows the header search box, filter pill, and enables `Ctrl+F`. |
| `searchPrompts()` | `List<String>` | `List.of("Search...")` | Immutable list of search placeholder prompts (`get(0)` is shown when unfocused and empty). |
| `defaultFooterHint()` | `String` | `"Right click a card for more settings. Drag the top bar to move, or drag the bottom right corner to resize."` | Default footer text shown under cards in non-tile Classic views when a tab defines no custom `footerHint()`. |
| `smartEscape()` | `BooleanSupplier` | `() -> true` | When returning `true`, pressing `Escape` clears search focus/query before closing the screen. |
| `showSaveButton()` | `boolean` | `false` | Shows a manual Save icon button in the header (requires `onSave()` to also be non-null). |
| `saveToastMessage()` | `String` | `"Settings saved"` | Toast message shown when the manual Save button is clicked. |
| `onSave()` | `Runnable` | `null` | Callback invoked by the manual Save header button. |
| `onAutoSave()` | `Runnable` | `null` | Callback invoked by `NightScreen.triggerAutoSave()` after user edits, drag/resize release, or close. |
| `isToggleCloseKey()` | `Predicate<KeyEvent>` | `e -> false` | Predicate tested on unhandled key presses to close the menu via the mod's open hotkey. |
| `isCancelBindKey()` | `IntPredicate` | `k -> false` | Key-code predicate that cancels active card-bind capture without clearing the existing bind. |
| `onUnhandledKeyPressed()` | `BiPredicate<KeyEvent, NightScreenActions>` | `null` | Custom fallback key handler run before `isToggleCloseKey()`. |
| `onCardToggle()` | `BiConsumer<NightCard, Boolean>` | `null` | Listener invoked whenever a toggleable card is toggled through the UI. |
| `onChoiceChange()` | `BiConsumer<NightCard, Integer>` | `null` | Listener invoked whenever a card's selected choice index changes through the UI. |
| `onControlChange()` | `Consumer<NightControl>` | `null` | Listener invoked whenever a control value changes through the UI. |
| `navigationMemory()` | `NightNavigationMemory` | `new NightNavigationMemory()` | Shared navigation and window geometry memory. |

### `NightUiConfig.Builder`

```java
public static final class Builder
```

Constructor: `public Builder(NightCatalog catalog)`

| Builder Method | Return Type | Notes |
| --- | --- | --- |
| `title(Component title)` | `Builder` | Sets screen title component. |
| `title(String title)` | `Builder` | Convenience overload wrapping `Component.literal(title)`. |
| `sidebarBrandTitle(String brandTitle)` | `Builder` | Sets uppercase/custom Client sidebar brand title. |
| `sidebarSubtitle(String subtitle)` | `Builder` | Sets Client sidebar footer fallback subtitle. |
| `allowLayoutSwitch(boolean allow)` | `Builder` | Sets `allowLayoutSwitch`. |
| `panelSize(float width, float height)` | `Builder` | Sets `defaultPanelWidth` and `defaultPanelHeight`. |
| `resizeBounds(float minW, float maxW, float minH, float maxH)` | `Builder` | Sets minimum and maximum resize bounds. |
| `draggableWindow(boolean draggable)` | `Builder` | Enables or disables window dragging. |
| `resizableWindow(boolean resizable)` | `Builder` | Enables or disables corner resizing. |
| `pauseGame(boolean pauseGame)` | `Builder` | Sets whether singleplayer pauses while open. |
| `theme(NightTheme theme)` | `Builder` | Sets active `NightTheme`. |
| `sounds(NightSoundSink sounds)` | `Builder` | Sets UI sound sink. |
| `keybinds(NightKeybindProvider keybinds)` | `Builder` | Wires keybind provider. |
| `dashboard(NightDashboardProvider dashboard)` | `Builder` | Wires overview/dashboard provider. |
| `notifications(NightNotificationOverlay notifications)` | `Builder` | Wires in-panel notification overlay. |
| `hudManager(NightHudManager hudManager)` | `Builder` | Wires HUD editor button. |
| `searchEnabled(boolean enabled)` | `Builder` | Toggles header search bar and `Ctrl+F`. |
| `searchPrompts(List<String> prompts)` | `Builder` | Sets search placeholder list (copied via `List.copyOf`). |
| `defaultFooterHint(String hint)` | `Builder` | Sets default footer hint (may be `null` or empty to omit). |
| `smartEscape(BooleanSupplier smartEscape)` | `Builder` | Sets Escape-clears-search supplier. |
| `showSaveButton(boolean show)` | `Builder` | Shows manual Save header button when paired with `onSave`. |
| `saveToastMessage(String msg)` | `Builder` | Sets Save button confirmation toast text. |
| `onSave(Runnable onSave)` | `Builder` | Sets Save button action. |
| `onAutoSave(Runnable onAutoSave)` | `Builder` | Sets automatic save callback. |
| `isToggleCloseKey(Predicate<KeyEvent> predicate)` | `Builder` | Sets toggle-close key predicate. |
| `isCancelBindKey(IntPredicate predicate)` | `Builder` | Sets cancel-bind key predicate. |
| `onUnhandledKeyPressed(BiPredicate<KeyEvent, NightScreenActions> handler)` | `Builder` | Sets custom key fallback handler. |
| `onCardToggle(BiConsumer<NightCard, Boolean> cb)` | `Builder` | Sets card toggle callback. |
| `onChoiceChange(BiConsumer<NightCard, Integer> cb)` | `Builder` | Sets choice selection callback. |
| `onControlChange(Consumer<NightControl> cb)` | `Builder` | Sets control change callback. |
| `navigationMemory(NightNavigationMemory memory)` | `Builder` | Supplies a shared `NightNavigationMemory` instance across screen re-opens. |
| `build()` | `NightUiConfig` | Constructs the immutable `NightUiConfig`. |

---

## `NightNavigationMemory`

```java
public final class NightNavigationMemory
```

Stores navigation selection and user-adjusted window geometry so reopening `NightScreen` restores the user's last category, tab, client filter pill, search filter, window offset, and resized panel dimensions.

### Constants

| Constant | Type | Value | Description |
| --- | --- | --- | --- |
| `CLIENT_PILL_PINNED` | `public static final int` | `-2` | Sentinel client pill code selecting the **Pinned** filter in `CLIENT` layout. |
| `CLIENT_PILL_ALL` | `public static final int` | `-1` | Sentinel client pill code selecting the **All** category cards view in `CLIENT` layout. |

### Methods

| Signature | Return Type | Default / Behavior |
| --- | --- | --- |
| `public int selectedCategoryIndex()` | `int` | Defaults to `0`. |
| `public void setSelectedCategoryIndex(int selectedCategoryIndex)` | `void` | Clamps to `Math.max(0, selectedCategoryIndex)`. |
| `public int tabForCategory(int categoryIndex, int tabCount)` | `int` | Returns `0` if `tabCount <= 0`, otherwise clamps the saved tab index for `categoryIndex` into `[0, tabCount - 1]`. |
| `public void rememberTab(int categoryIndex, int tabIndex)` | `void` | Persists `tabIndex` for `categoryIndex`. |
| `public int clientPillForCategory(int categoryIndex, int tabCount)` | `int` | Defaults to `CLIENT_PILL_ALL` (`-1`). Preserves `CLIENT_PILL_PINNED` (`-2`) and `CLIENT_PILL_ALL` (`-1`); if `tabCount <= 1` returns `CLIENT_PILL_ALL`, otherwise clamps into `[0, tabCount - 1]`. |
| `public void rememberClientPill(int categoryIndex, int pillCode)` | `void` | Saves `pillCode` for `categoryIndex`. If `pillCode >= 0`, also updates `selectedTabByCategory` so Classic and Client layouts stay synchronized. |
| `public NightCatalog.SearchFilter searchFilter()` | `NightCatalog.SearchFilter` | Defaults to `NightCatalog.SearchFilter.ALL`. |
| `public void setSearchFilter(NightCatalog.SearchFilter searchFilter)` | `void` | Null-safe; falls back to `NightCatalog.SearchFilter.ALL`. |
| `public float windowOffsetX()` / `setWindowOffsetX(float)` | `float` / `void` | Screen-space X drag offset from center (default `0.0f`). |
| `public float windowOffsetY()` / `setWindowOffsetY(float)` | `float` / `void` | Screen-space Y drag offset from center (default `0.0f`). |
| `public float customPanelWidth()` / `setCustomPanelWidth(float)` | `float` / `void` | Resized panel width in local units (`-1.0f` means use config default). |
| `public float customPanelHeight()` / `setCustomPanelHeight(float)` | `float` / `void` | Resized panel height in local units (`-1.0f` means use config default). |
| `public void resetWindowGeometry()` | `void` | Resets `windowOffsetX = 0.0f`, `windowOffsetY = 0.0f`, `customPanelWidth = -1.0f`, and `customPanelHeight = -1.0f`. |

### Usage Example

```java
NightNavigationMemory nav = new NightNavigationMemory();
nav.setSelectedCategoryIndex(1);
nav.rememberClientPill(1, NightNavigationMemory.CLIENT_PILL_PINNED);

// Later, reset dragged/resized window back to center:
nav.resetWindowGeometry();
```

---

## `NightScreenState`

```java
final class NightScreenState // package-private (dev.nightlib.screen)
```

Internal per-screen state container owned exclusively by each `NightScreen` instance.

### Nested Types

| Nested Type | Signature | Purpose |
| --- | --- | --- |
| `Ripple` | `static final class Ripple(float x, float y, float maxRadius, int color)` with mutable `float progress` | Expanding click ripple ring rendered by `NightChrome.renderRipples`. |
| `NavEntry` | `record NavEntry(int categoryIdx, int tabIdx, int clientPill, String detailCardId, boolean dashboardOpen)` | Snapshot pushed onto the 32-entry navigation history stack. |
| `IndexedRect` | `record IndexedRect(int index, NightHitRect rect)` | Hitbox tagged with an integer index (categories, subtabs, client pills, select arrows, color swatches). |
| `IdRect` | `record IdRect(String id, NightHitRect rect)` | Hitbox tagged with a card/target ID (bind badges, detail open targets, options buttons). |
| `CardRect` | `record CardRect(NightCard card, NightHitRect rect)` | Hitbox bound to a `NightCard` (pins, toggles, instant actions, card bodies, client tile uppers, dashboard chips). |
| `CardChoiceRect` | `record CardChoiceRect(NightCard card, int choiceIdx, NightHitRect rect)` | Hitbox for an inline choice circle on a Classic card. |
| `DetailModeRect` | `record DetailModeRect(String cardId, int choiceIdx, NightHitRect rect)` | Hitbox for a choice segment inside `NightDetailView`. |
| `DetailBindModeRect` | `record DetailBindModeRect(String cardId, BindMode mode, NightHitRect rect)` | Hitbox for a `BindMode` segment in the detail keybind row. |
| `DashboardActionRect` | `record DashboardActionRect(NightDashboardProvider.DashboardAction action, NightHitRect rect)` | Hitbox for a quick action button on the Overview dashboard. |
| `SearchHitRect` | `record SearchHitRect(NightCatalog.SearchHit hit, NightHitRect rect)` | Hitbox for a search result card. |
| `ToggleHit` | `record ToggleHit(NightControl.Toggle control, NightHitRect rect)` | Hitbox for a `Toggle` control row. |
| `SliderHit` | `record SliderHit(NightControl.Slider control, NightHitRect rect, NightHitRect valueTextRect, float trackX, float trackW)` | Hitbox and track geometry for a `Slider` control. |
| `RangeSliderHit` | `record RangeSliderHit(NightControl.RangeSlider control, NightHitRect rect, NightHitRect lowValueRect, NightHitRect highValueRect, float trackX, float trackW, float lowThumbX, float highThumbX)` | Hitbox, value-edit rects, and dual-thumb positions for a `RangeSlider`. |
| `SelectHit` | `record SelectHit(NightControl.Select control, NightHitRect rowRect, List<IndexedRect> pillRects)` | Hitbox for a `Select` control (`pillRects` carries `-1` prev / `1` next zones in Client rows). |
| `TextHit` | `record TextHit(NightControl.Text control, NightHitRect boxRect, NightHitRect clearRect)` | Hitbox for a `Text` input box and its clear `X` button. |
| `ColorHit` | `record ColorHit(NightControl.ColorPicker control, NightHitRect swatchRect)` | Hitbox for a `ColorPicker` swatch pill. |
| `KeybindCtrlHit` | `record KeybindCtrlHit(NightControl.Keybind control, NightHitRect bindPillRect, NightHitRect modePillRect)` | Hitboxes for a `Keybind` control's key pill and optional mode pill. |
| `ActionHit` | `record ActionHit(NightControl.Action control, NightHitRect buttonRect)` | Hitbox for an `Action` trigger button. |
| `CustomCtrlHit` | `record CustomCtrlHit(NightControl.Custom control, NightHitRect rect)` | Hitbox for a `Custom` control row. |

### Key State Groups & Package-Private Methods

* **Animation & transition progress**: `elapsedSeconds`, `openProgress`, `closing`, `contentCascadeProgress`, `playedOpenSound`, `lastRenderedLayout`, `detailProgress`, `dashboardProgress`, `toastAnim`, `tooltipAnim`, `modalAnim`, sliding pill indicator trackers (`railIndicatorY`, `subtabUnderlineX`/`W`, `clientPillIndicator*`, `detailBindIndicator*`, `detailChoiceIndicator*`).
* **Scrollers**: `railScroller`, `subtabScroller`, `detailScroller`, `searchScroller`, `dashboardScroller`, and `activeDraggingScroller`.
* **Active input/drag targets**: window drag (`draggingWindow`, drag start/base offsets), window resize (`resizingWindow`, resize start/base size), `searchFocused`/`searchQuery`, `listeningBindId`/`listeningStandaloneControl`, `activeDraggingSlider`, `editingSlider`/`editingSliderBuffer`, `activeDraggingRange`/`rangeDragAnchorValue`, `editingRangeSlider`/`editingRangeHigh`/`editingRangeBuffer`, `focusedTextControl`, `activeModal`.
* **History & hitbox methods**:
  * `void pushHistory(NavEntry entry)` — Deduplicates consecutive identical entries, truncates forward entries on branch, and caps history at 32 entries.
  * `boolean canGoBack()` — True if `navHistoryPos > 0 || openDetailCardId != null || dashboardOpen`.
  * `boolean canGoForward()` — True if `navHistoryPos >= 0 && navHistoryPos + 1 < navHistory.size()`.
  * `void clearHitboxes()` — Resets every `NightHitRect` field to `NightHitRect.EMPTY` and clears all hitbox lists at the start of every frame before rendering.

---

## `NightChrome`

```java
final class NightChrome // package-private (dev.nightlib.screen)
```

Stateless utility class that renders the surrounding frame and global overlays for `NightScreen`.

### Constants & Layout Geometry Helpers

| Member | Signature / Value | Description |
| --- | --- | --- |
| `CLIENT_SIDEBAR_W` | `static final float = 152.0f` | Fixed local width of the left navigation sidebar in `NightLayoutStyle.CLIENT`. |
| `contentLeftX(NightTheme theme)` | `static float` | Returns `166.0f` (`CLIENT_SIDEBAR_W + 14.0f`) in `CLIENT` layout, or `56.0f` in `CLASSIC` layout. |
| `contentWidth(NightTheme theme, float panelW)` | `static float` | Returns `panelW - 180.0f` (`panelW - CLIENT_SIDEBAR_W - 28.0f`) in `CLIENT` layout, or `panelW - 72.0f` in `CLASSIC` layout. |
| `cardsTopY(NightTheme theme, boolean pillBarVisible)` | `static float` | Returns `66.0f` when `CLIENT` layout has the filter pill bar visible, else `48.0f`. |

### Rendering Entry Points (Package-Private)

| Method | Description |
| --- | --- |
| `renderWindowSurface(GuiGraphicsExtractor, NightUiConfig, NightScreenState, float panelW, float panelH, float lx, float ly, float animDt, float panelAlpha)` | Draws drop shadow, vertical glass surface gradient (`windowTopColor`/`windowBottomColor`), Client sidebar tinted panel & dividers, themed outer border (`outerR = 11.5f` Client / `17.0f` Classic, scaled by `cornerRadiusScale`), and diagonal resize grip lines when `resizableWindow()` is enabled. |
| `renderLeftRail(...)` | Renders the Classic 36 px floating glass category icon rail (`x=9`, `y=9`, `w=36`), animated selection pill, category tooltips, scrollable category icons, and bottom red-hover power/close button. |
| `renderClientSidebar(...)` | Renders the Client 152 px sidebar: accent-gradient `sidebarBrandTitle()`, optional `Edit HUD` row (when `hudManager` is non-empty), grouped & scrollable category list with accent pill slider, and bottom player avatar/username/XYZ footer (clickable when `dashboard` is configured). |
| `renderClientHeader(...)` | Renders the Client top bar: Back/Forward history arrows, dynamic title (or clickable `Category / Card` breadcrumb when viewing a card detail), search box (`148 px`), conditional filter badge, optional Save button, `X` close button, drag hitbox, and the animated sliding **All / Pinned / Tab** filter pill bar (`renderClientFilterPillBar`). |
| `renderHeader(...)` | Renders the Classic top bar: scrollable horizontal sub-tab labels with sliding dual-accent underline, search box (`132 px`), filter cycle pill, optional Save button, optional `HUD` pill, circular player avatar with active status dot, and empty-space window drag hitbox. |
| `renderRipples(GuiGraphicsExtractor, NightScreenState, float dt, float panelAlpha)` | Advances (`dt * 3.4f`) and draws expanding faded ring borders for active click ripples. |
| `renderTooltip(GuiGraphicsExtractor, NightUiConfig, NightScreenState, float panelW, float panelH, float panelAlpha)` | Draws wrapped hover tooltip cards (max width `190.0f`, clamped inside panel bounds) when `theme.tooltipsEnabled()` is `true`. |
| `renderToast(GuiGraphicsExtractor, NightUiConfig, NightScreenState, float panelW, float panelH, float panelAlpha)` | Draws the bottom-centered floating confirmation toast pill with a `LucideIcon.CHECK` accent icon and upward slide-in animation. |
| `resolveDefaultPlayerSkin(Minecraft minecraft)` | Returns the active player's skin texture (`minecraft.player.getSkin().body().texturePath()`) or `DefaultPlayerSkin.get(profileId).body().texturePath()` when in menus. |
