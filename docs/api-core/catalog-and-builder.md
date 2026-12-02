---
description: API reference for NightCatalog, NightCatalogBuilder (and nested builders), NightCategory, NightTab, TabLayoutMode, and NightSection.
---

# Catalog & Builder

NightLib organizes mod settings into a four-level hierarchy: `NightCatalog` → `NightCategory` → `NightTab` → `NightCard` (containing `NightChoice` and `NightControl` items, plus optional `NightSection` custom views).

---

## `NightCatalog`

**Package:** `dev.nightlib.model`  
**Declaration:** `public final class NightCatalog`

The indexed root container for all categories, tabs, cards, and controls. Maintains insertion-ordered `LinkedHashMap` indices for O(1) lookup by string ID across cards and every typed control subtype.

### Constructor & Static Factory

| Signature | Behavior |
| :--- | :--- |
| `NightCatalog(List<NightCategory> categories, Map<String, NightControl> sharedControls)` | Copies `categories` (null-safe) into a mutable `ArrayList`. Indexes `sharedControls` first (via `putIfAbsent`), then indexes every card, `quickControl`, and control across all categories and tabs. |
| `static NightCatalogBuilder builder()` | Creates and returns a new `NightCatalogBuilder`. |

### Dynamic Category Registration

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `appendCategory(NightCategory category)` | `void` | Appends a non-null `NightCategory` to the catalog and re-indexes all cards and controls. Used by `NightApp` to append the `"settings"` category. |

### Collection Accessors

| Signature | Return Type | Notes |
| :--- | :--- | :--- |
| `categories()` | `List<NightCategory>` | Unmodifiable list of all categories in registration order. |
| `visibleCategories()` | `List<NightCategory>` | Immutable list of categories where `NightCategory::isVisible` is `true`. |
| `allCards()` | `Collection<NightCard>` | Unmodifiable collection of all indexed cards. |
| `allControls()` | `Collection<NightControl>` | Unmodifiable collection of all indexed controls (including shared controls and `quickControl` instances). |
| `allToggles()` | `Collection<NightControl.Toggle>` | Unmodifiable collection of all indexed toggle controls. |
| `allSliders()` | `Collection<NightControl.Slider>` | Unmodifiable collection of all indexed slider controls. |
| `allRanges()` | `Collection<NightControl.RangeSlider>` | Unmodifiable collection of all indexed range slider controls. |
| `allSelects()` | `Collection<NightControl.Select>` | Unmodifiable collection of all indexed select controls. |
| `allTexts()` | `Collection<NightControl.Text>` | Unmodifiable collection of all indexed text controls. |
| `allColors()` | `Collection<NightControl.ColorPicker>` | Unmodifiable collection of all indexed color picker controls. |
| `allKeybindControls()` | `Collection<NightControl.Keybind>` | Unmodifiable collection of all indexed keybind controls. |

### ID Lookup Methods

All lookup methods return `null` when no entry matches `id`.

| Signature | Return Type |
| :--- | :--- |
| `findCard(String id)` | `NightCard` |
| `findControl(String id)` | `NightControl` |
| `findToggle(String id)` | `NightControl.Toggle` |
| `findSlider(String id)` | `NightControl.Slider` |
| `findRange(String id)` | `NightControl.RangeSlider` |
| `findSelect(String id)` | `NightControl.Select` |
| `findText(String id)` | `NightControl.Text` |
| `findColor(String id)` | `NightControl.ColorPicker` |
| `findKeybindControl(String id)` | `NightControl.Keybind` |

### Listeners & Change Notification

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `setOnCardToggleListener(CardToggleListener listener)` | `void` | Sets the catalog-level listener invoked whenever `setEnabled(...)` changes a card's enabled state. |
| `setOnChoiceChangeListener(BiConsumer<NightCard, Integer> listener)` | `void` | Sets the catalog-level listener invoked whenever `setChoice(...)` runs on a card with choices. |
| `setOnControlChangeListener(Consumer<NightControl> listener)` | `void` | Sets the catalog-level listener invoked by `notifyControlChanged(NightControl)`. |
| `notifyControlChanged(NightControl control)` | `void` | Forwards `control` to the registered `onControlChangeListener`, if present. |

### State Accessors & Mutators

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `isEnabled(String id)` | `boolean` | Returns `true` if card `id` exists and `card.isEnabled()` is `true`; otherwise `false`. |
| `setEnabled(String id, boolean enabled)` | `boolean` | Delegates to `setEnabled(id, enabled, true)`. |
| `setEnabled(String id, boolean enabled, boolean notify)` | `boolean` | Returns `false` if card `id` does not exist or `!card.isToggleable()`. Updates internal state and returns `true` only if the state actually changed, firing `card.onToggleChanged()` and `onCardToggleListener.onToggle(card, enabled, notify)`. |
| `getBool(String id, boolean fallback)` | `boolean` | Returns `Toggle.get()` if found, else `fallback`. |
| `setBool(String id, boolean enabled)` | `void` | Calls `t.set(enabled)` and `notifyControlChanged(t)` if toggle `id` exists. |
| `getFloat(String id, float fallback)` | `float` | Returns `Slider.get()` if found, else `fallback`. |
| `getInt(String id, int fallback)` | `int` | Returns `Slider.getInt()` if found, else `fallback`. |
| `setFloat(String id, float value)` | `void` | Calls `s.set(value)` and `notifyControlChanged(s)` if slider `id` exists. |
| `getRangeLow(String id, float fallback)` | `float` | Returns `RangeSlider.low()` if found, else `fallback`. |
| `getRangeHigh(String id, float fallback)` | `float` | Returns `RangeSlider.high()` if found, else `fallback`. |
| `getSelectIndex(String id, int fallback)` | `int` | Returns `Select.selectedIndex()` if found, else `fallback`. |
| `getText(String id, String fallback)` | `String` | Returns `Text.get()` if found, else `fallback`. |
| `getColor(String id, int fallback)` | `int` | Returns `ColorPicker.get()` (ARGB) if found, else `fallback`. |
| `getChoice(String id, int fallback)` | `int` | Returns `card.selectedChoice()` if card `id` exists, else `fallback`. |
| `setChoice(String id, int choiceIdx, boolean animate)` | `void` | No-op if card is missing or has no choices. Clamps `choiceIdx` to `[0, choices.size() - 1]`. When `animate` is `false`, snaps every choice's `animSelected` immediately to `1.0f` or `0.0f`. Fires both `card.onChoiceChanged()` and `onChoiceChangeListener`. |

### Aggregates, Bulk Actions & Search

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `activeCardCount()` | `int` | Counts cards where `isToggleable() && isEnabled()`. |
| `toggleableCardCount()` | `int` | Counts cards where `isToggleable()`. |
| `itemTitle(String id)` | `String` | Returns `card.title()` if `id` is a card, `ctrl.label()` if `id` is a control, or raw `id` as fallback. |
| `disableMatching(Predicate<NightCard> predicate)` | `int` | Disables every toggleable enabled card matching `predicate`, invoking each card's `onToggleChanged().accept(false)`, and returns the number of disabled cards. Does **not** fire the catalog-level `onCardToggleListener`. |
| `search(String query, SearchFilter filter, NightKeybindProvider keybinds)` | `List<SearchHit>` | Searches all visible cards using case-insensitive substring matching (`Locale.ROOT`). Returns an empty list if trimmed `query` is empty and `filter` is `SearchFilter.ALL` (or `null`). Applies `ACTIVE`, `PINNED`, and `BOUND` filters, then matches against card `title`, `subtitle`, `summary`, `keywords`, choice `label`/`description`, and visible control `label`/`description`. If a card matches directly, `SearchHit.matchedControl()` is `null`; otherwise it holds the first matching visible control. |

### `NightCatalog.SearchFilter`

**Declaration:** `public enum SearchFilter`

| Constant | `label()` | Filter Rule |
| :--- | :--- | :--- |
| `ALL` | `"All"` | Includes all visible cards (requires a non-empty query to return hits). |
| `ACTIVE` | `"Enabled"` | Only cards with `card.isToggleable() && card.isEnabled()`. |
| `PINNED` | `"Pinned"` | Only cards with `card.isPinned()`. |
| `BOUND` | `"Bound"` | Only cards where `keybinds != null && keybinds.getBind(card.id()).isBound()`. |

| Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `label()` | `String` | Human-readable filter chip label. |
| `next()` | `SearchFilter` | Cycles forward through `ALL` → `ACTIVE` → `PINNED` → `BOUND` → `ALL`. |

### `NightCatalog.CardToggleListener`

**Declaration:** `@FunctionalInterface public interface CardToggleListener`

| Signature | Description |
| :--- | :--- |
| `void onToggle(NightCard card, boolean enabled, boolean notify)` | Invoked when `NightCatalog.setEnabled` changes a card's enabled state. `notify` indicates whether UI feedback (sound, toast, session log) should be emitted. |

### `NightCatalog.SearchHit`

**Declaration:** `public record SearchHit(NightCard card, NightControl matchedControl, String categoryTitle)`

| Component | Type | Description |
| :--- | :--- | :--- |
| `card` | `NightCard` | The matched card. |
| `matchedControl` | `NightControl` | First matching visible control if matched via a child control, or `null` when the card itself matched directly (or when filtering with an empty query). |
| `categoryTitle` | `String` | Title of the owning `NightCategory` (empty string if unknown). |

### Usage Example

```java
import dev.nightlib.model.NightCatalog;

import java.util.List;

boolean sprintOn = catalog.isEnabled("cmp_sprint");
float zoomFactor = catalog.getFloat("cmp_zoom_fov", 4.0f);
catalog.setEnabled("cmp_fullbright", true, false); // silent toggle

List<NightCatalog.SearchHit> activeHits =
    catalog.search("", NightCatalog.SearchFilter.ACTIVE, app.keybinds());
```

---

## `NightCatalogBuilder`

**Package:** `dev.nightlib.model`  
**Declaration:** `public final class NightCatalogBuilder`

Fluent DSL builder for assembling a `NightCatalog`, including shared controls that can be referenced across multiple cards.

### Methods

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `sharedToggle(String id, String label, boolean defaultVal, NightIcon icon, String description, Consumer<Boolean> onChanged)` | `NightControl.Toggle` | Returns an existing shared `Toggle` for `id` if already registered; otherwise creates, stores, and returns a new `NightControl.Toggle`. |
| `sharedSlider(String id, String label, float defaultVal, float min, float max, float step, String suffix, int decimals, NightIcon icon, String description, Consumer<Float> onChanged)` | `NightControl.Slider` | Returns an existing shared `Slider` for `id` if already registered; otherwise creates, stores, and returns a new `NightControl.Slider`. |
| `category(String id, String title, NightIcon icon, Consumer<CategoryBuilder> configurator)` | `NightCatalogBuilder` | Creates a `CategoryBuilder`, runs `configurator` (if non-null), builds the `NightCategory`, and appends it. |
| `addCategory(NightCategory category)` | `NightCatalogBuilder` | Appends a pre-built `NightCategory` (ignores `null`). |
| `build()` | `NightCatalog` | Constructs `new NightCatalog(categories, sharedControls)`. |

---

## `CategoryBuilder`

**Package:** `dev.nightlib.model` (nested inside `NightCatalogBuilder`)  
**Declaration:** `public static final class CategoryBuilder`

### Constructor

| Signature | Defaults |
| :--- | :--- |
| `CategoryBuilder(String id, String title, NightIcon icon)` | `group = ""`, `visibleWhen = () -> true`, empty `tabs` list. |

### Methods

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `group(String sectionGroup)` | `CategoryBuilder` | Assigns a sidebar group header label (null becomes `""`). |
| `visibleWhen(BooleanSupplier predicate)` | `CategoryBuilder` | Controls dynamic visibility of the category (`null` defaults to `() -> true`). |
| `tab(String id, String title, Consumer<TabBuilder> configurator)` | `CategoryBuilder` | Delegates to `tab(id, title, null, configurator)`. |
| `tab(String id, String title, NightIcon tabIcon, Consumer<TabBuilder> configurator)` | `CategoryBuilder` | Creates a `TabBuilder` with optional `tabIcon`, invokes `configurator`, and appends the built `NightTab`. |
| `build()` | `NightCategory` | Builds and returns the `NightCategory`. |

---

## `TabBuilder`

**Package:** `dev.nightlib.model` (nested inside `NightCatalogBuilder`)  
**Declaration:** `public static final class TabBuilder`

### Constructor

| Signature | Defaults |
| :--- | :--- |
| `TabBuilder(String id, String title)` | `icon = null`, `layoutMode = TabLayoutMode.AUTO_GRID`, `visibleWhen = () -> true`, `topSection = null`, `customSection = null`, `footerHint = null`. |

### Methods

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `icon(NightIcon icon)` | `TabBuilder` | Sets an optional tab icon. |
| `topSection(NightSection section)` | `TabBuilder` | Sets a custom `NightSection` rendered above the card grid. |
| `customSection(NightSection section)` | `TabBuilder` | Sets a custom `NightSection` rendered below the card grid (or as the sole tab content). |
| `footerHint(String hint)` | `TabBuilder` | Sets muted footer hint text displayed below the cards (ignored when `customSection` is non-null). |
| `layoutMode(TabLayoutMode mode)` | `TabBuilder` | Sets the card grid layout mode (`null` falls back to `TabLayoutMode.AUTO_GRID`). |
| `visibleWhen(BooleanSupplier predicate)` | `TabBuilder` | Sets dynamic visibility predicate (`null` defaults to `() -> true`). |
| `card(String id, String title, NightIcon icon, Consumer<CardBuilder> configurator)` | `TabBuilder` | Creates a `CardBuilder`, runs `configurator`, and appends the built `NightCard`. |
| `build()` | `NightTab` | Builds and returns the `NightTab`. |

---

## `CardBuilder`

**Package:** `dev.nightlib.model` (nested inside `NightCatalogBuilder`)  
**Declaration:** `public static final class CardBuilder`

### Constructor

| Signature | Defaults |
| :--- | :--- |
| `CardBuilder(String id, String title, NightIcon icon)` | `subtitle = ""`, `summary = ""`, `enabled = false`, `pinned = false`, `keywords = ""`, `selectedChoice = 0`, `bindable = null` (auto-resolved), `defaultBindMode = BindMode.TOGGLE`, `toggleable = true`, `actionLabel = "Run"`, `optionsLabel = "Options"`, `badgeText = ""`, `visibleWhen = () -> true`. |

### Card Configuration Methods (return `CardBuilder`)

| Signature | Description |
| :--- | :--- |
| `subtitle(String subtitle)` | Short subtitle displayed on the card face. |
| `summary(String summary)` | Longer description shown in the card detail header. |
| `enabled(boolean enabled)` | Initial enabled state (effective only when `toggleable` is `true`). |
| `pinned(boolean pinned)` | Initial pinned state. |
| `keywords(String keywords)` | Additional search keywords indexed by `NightCatalog.search(...)`. |
| `selectedChoice(int idx)` | Initial selected index into `choices` (clamped at build time). |
| `quickControl(NightControl control)` | Inline control displayed directly on the card face (when the card has no `choices`). |
| `bindable(boolean bindable)` | Explicitly enables or disables keybinding for this card. |
| `defaultBindMode(BindMode mode)` | Default `BindMode` for this card (`null` defaults to `BindMode.TOGGLE`). |
| `toggleable(boolean toggleable)` | Controls whether the card has an on/off toggle switch. |
| `actionLabel(String label)` | Button text for non-toggleable action cards (default `"Run"`). |
| `optionsLabel(String label)` | Label for the detail-view button (default `"Options"`). |
| `badgeText(String badgeText)` | Optional small badge text shown on the card. |
| `onAction(Runnable onAction)` | Callback triggered when clicking an action card or firing its keybind. |
| `onToggleChanged(Consumer<Boolean> cb)` | Callback invoked when the card's enabled state changes. |
| `onChoiceChanged(IntConsumer cb)` | Callback invoked with the new choice index when selected choice changes. |
| `headerAccessory(NightHeaderAccessory acc)` | Custom right-aligned accessory rendered in the detail view header. |
| `customSection(NightSection section)` | Custom `NightSection` rendered inside the card's detail view. |
| `visibleWhen(BooleanSupplier predicate)` | Dynamic visibility predicate (`null` defaults to `() -> true`). |
| `choice(String label, NightIcon choiceIcon, String description)` | Appends a `NightChoice` whose ID is `String.valueOf(choices.size())`. |
| `choice(String choiceId, String label, NightIcon choiceIcon, String description)` | Appends a `NightChoice` with an explicit ID. |
| `controls(NightControl... items)` | Appends multiple pre-constructed `NightControl` instances. |
| `control(NightControl item)` | Appends a single non-null `NightControl` instance. |

### Control Factory Methods (append and return the created `NightControl`)

{% hint style="success" %}
Unlike the fluent card setters above, these factory methods return the created `NightControl.*` instance rather than `CardBuilder`. This lets you chain `.fullWidth()`, `.tooltip(...)`, `.visibleWhen(...)`, or `.formatter(...)` inline on the new control.
{% endhint %}

| Signature | Return Type | Defaults / Notes |
| :--- | :--- | :--- |
| `toggle(String ctrlId, String label, boolean defaultVal)` | `NightControl.Toggle` | Uses `LucideIcon.SLIDERS_HORIZONTAL`, `""`, `null`. |
| `toggle(String ctrlId, String label, boolean defaultVal, NightIcon ctrlIcon, String description, Consumer<Boolean> onChanged)` | `NightControl.Toggle` | Creates and adds a value-backed toggle. |
| `toggleBound(String ctrlId, String label, NightBinding<Boolean> binding, NightIcon ctrlIcon, String description)` | `NightControl.Toggle` | Creates and adds a `NightBinding<Boolean>`-backed toggle. |
| `slider(String ctrlId, String label, float defaultVal, float min, float max)` | `NightControl.Slider` | Uses `step = 0f`, `suffix = ""`, `decimals = 0`, `LucideIcon.SLIDERS_HORIZONTAL`, `""`, `null`. |
| `slider(String ctrlId, String label, float defaultVal, float min, float max, float step, String suffix, int decimals, NightIcon ctrlIcon, String description, Consumer<Float> onChanged)` | `NightControl.Slider` | Creates and adds a value-backed slider. |
| `rangeSlider(String ctrlId, String label, float defaultLow, float defaultHigh, float min, float max, float step, String suffix, int decimals, NightIcon ctrlIcon, String description, BiConsumer<Float, Float> onChanged)` | `NightControl.RangeSlider` | Creates and adds a dual-handle range slider. |
| `select(String ctrlId, String label, List<String> options, int defaultIdx, NightIcon ctrlIcon, String description, Consumer<Integer> onChanged)` | `NightControl.Select` | Creates and adds an option cycler (`options` must be non-empty). |
| `text(String ctrlId, String label, String defaultValue, String placeholder, int maxLength, boolean password, NightIcon ctrlIcon, String description, Consumer<String> onChanged)` | `NightControl.Text` | Creates and adds a single-line text/password input. |
| `color(String ctrlId, String label, int defaultArgb, boolean allowAlpha, NightIcon ctrlIcon, String description, Consumer<Integer> onChanged)` | `NightControl.ColorPicker` | Creates and adds an ARGB/RGB color swatch & picker control. |
| `keybind(String ctrlId, String label, String targetId, boolean allowModeSwitch, NightIcon ctrlIcon, String description, BiConsumer<NightInputBind, BindMode> onChanged)` | `NightControl.Keybind` | Creates and adds a sub-keybind control. |
| `action(String ctrlId, String label, String buttonLabel, String toastMessage, boolean confirmRequired, NightIcon ctrlIcon, String description, Runnable onTrigger)` | `NightControl.Action` | Creates and adds an action button control. |
| `separator(String ctrlId, String label, String subtitle, NightIcon ctrlIcon)` | `NightControl.Separator` | Creates and adds a full-width section divider (`subtitle` stored as `description`). |
| `build()` | `NightCard` | Resolves `bindable` automatically: if `toggleable` is `true`, defaults to `true` unless `bindable(false)` was called; else if `onAction != null`, `true` only when `bindable(true)` was explicitly called; otherwise `false`. |

### Usage Example

```java
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightCatalogBuilder;
import dev.nightlib.model.NightControl;
import dev.nightlib.model.TabLayoutMode;

NightCatalogBuilder builder = NightCatalog.builder();
NightControl.Toggle globalDebug = builder.sharedToggle(
    "global_debug", "Debug Overlay", false, LucideIcon.EYE, "Shared across cards.", null
);

NightCatalog catalog = builder
    .category("utility", "Utility", LucideIcon.ZAP, cat -> {
        cat.group("Modules");
        cat.tab("movement", "Movement", LucideIcon.FEATHER, tab -> {
            tab.layoutMode(TabLayoutMode.AUTO_GRID)
               .footerHint("Right-click any card to configure options.")
               .card("sprint", "Auto Sprint", LucideIcon.FEATHER, card -> {
                   card.subtitle("Keeps sprinting automatically")
                       .enabled(true)
                       .control(globalDebug);
                   card.slider("sprint_fov", "FOV Scale", 1.0f, 0.5f, 1.5f, 0.05f, "x", 2,
                       LucideIcon.EYE, "Sprint FOV multiplier.", null)
                       .tooltip("Adjusts dynamic sprint FOV.");
               });
        });
    })
    .build();
```

---

## `NightCategory`

**Package:** `dev.nightlib.model`  
**Declaration:** `public final class NightCategory`

Represents a top-level sidebar category containing one or more `NightTab` pages.

### Public Animation Fields

| Field | Type | Purpose |
| :--- | :--- | :--- |
| `animHover` | `public float` | Smoothed sidebar item hover progress (`0..1`). |
| `animActive` | `public float` | Smoothed sidebar selection highlight progress (`0..1`). |

### Constructors

| Signature | Behavior |
| :--- | :--- |
| `NightCategory(String id, String title, NightIcon icon, List<NightTab> tabs, BooleanSupplier visibleWhen)` | Delegates to the 6-argument constructor with `group = ""`. |
| `NightCategory(String id, String title, String group, NightIcon icon, List<NightTab> tabs, BooleanSupplier visibleWhen)` | Requires non-null `id`, `title`, and `icon`. Copies `tabs` with `List.copyOf` (`List.of()` if null). Defaults `group` to `""` and `visibleWhen` to `() -> true`. |

### Methods

| Signature | Return Type | Description |
| :--- | :--- | :--- |
| `id()` | `String` | Unique category identifier. |
| `title()` | `String` | Display label shown in the sidebar. |
| `group()` | `String` | Optional sidebar section heading grouping adjacent categories. |
| `icon()` | `NightIcon` | Icon rendered beside the category title. |
| `tabs()` | `List<NightTab>` | Immutable list of all tabs in this category. |
| `visibleTabs()` | `List<NightTab>` | Immutable list of tabs where `NightTab::isVisible` returns `true`. |
| `isVisible()` | `boolean` | Evaluates the `visibleWhen` predicate. |

---

## `NightTab`

**Package:** `dev.nightlib.model`  
**Declaration:** `public final class NightTab`

A tab within a `NightCategory` holding a list of `NightCard` entries, optional `topSection` and `customSection` widgets, a `footerHint`, and a `TabLayoutMode`.

### Public Animation Fields

| Field | Type | Purpose |
| :--- | :--- | :--- |
| `animHover` | `public float` | Smoothed tab pill hover progress (`0..1`). |
| `animActive` | `public float` | Smoothed tab selection highlight progress (`0..1`). |

### Constructors

| Signature | Behavior |
| :--- | :--- |
| `NightTab(String id, String title, List<NightCard> cards, NightSection topSection, NightSection customSection, String footerHint, TabLayoutMode layoutMode, BooleanSupplier visibleWhen)` | Delegates to the 9-argument constructor with `icon = null`. |
| `NightTab(String id, String title, NightIcon icon, List<NightCard> cards, NightSection topSection, NightSection customSection, String footerHint, TabLayoutMode layoutMode, BooleanSupplier visibleWhen)` | Requires non-null `id` and `title`. `icon` may be `null`. Copies `cards` with `List.copyOf` (`List.of()` if null). Defaults `layoutMode` to `TabLayoutMode.AUTO_GRID` and `visibleWhen` to `() -> true`. |

### Methods

| Signature | Return Type | Description |
| :--- | :--- | :--- |
| `id()` | `String` | Unique tab identifier. |
| `title()` | `String` | Tab pill display title. |
| `icon()` | `NightIcon` | Optional icon (may be `null`). |
| `cards()` | `List<NightCard>` | Immutable list of all cards in this tab. |
| `visibleCards()` | `List<NightCard>` | Immutable list of cards where `NightCard::isVisible` returns `true`. |
| `topSection()` | `NightSection` | Optional custom section rendered above cards (may be `null`). |
| `customSection()` | `NightSection` | Optional custom section rendered below cards (may be `null`). |
| `footerHint()` | `String` | Optional footer hint text (may be `null`). |
| `layoutMode()` | `TabLayoutMode` | Non-null layout mode controlling card grid column count and row style. |
| `isVisible()` | `boolean` | Evaluates the `visibleWhen` predicate. |

---

## `TabLayoutMode`

**Package:** `dev.nightlib.model`  
**Declaration:** `public enum TabLayoutMode`

Controls how `NightCardsView` arranges cards inside a `NightTab`.

| Enum Constant | Standard Card Columns | Client Tile Columns (`NightCardStyle.CLIENT_TILE`) | Row Behavior |
| :--- | :--- | :--- | :--- |
| `AUTO_GRID` | `areaW >= 690` → 3 cols; `areaW < 420` → 1 col; else 2 cols. | `areaW >= 510` → 4 cols; `>= 365` → 3 cols; `>= 220` → 2 cols; else 1 col. | Standard cards: `96px` tall if any card in the row has `choices` or a visible `quickControl`, else `72px`. Client tiles: `68px` tall. |
| `TWO_COLUMN` | 2 columns | 2 columns | Same card height rules as `AUTO_GRID`. |
| `THREE_COLUMN` | 3 columns | 3 columns | Same card height rules as `AUTO_GRID`. |
| `SINGLE_COLUMN` | 1 column | 1 column | Full content width per card. |
| `COMPACT_LIST` | 1 column | 1 column (forces compact rows instead of client tiles) | Compact `43px` single-row cards with `6px` vertical gap. |

---

## `NightSection`

**Package:** `dev.nightlib.model`  
**Declaration:** `public interface NightSection`

Extension point for custom scrollable content blocks embedded in a `NightTab` (`topSection` / `customSection`) or inside a `NightCard` detail view (`customSection`).

### `NightSection.MeasureContext`

**Declaration:** `public record MeasureContext(float areaW, NightTheme theme)`

| Component | Type | Description |
| :--- | :--- | :--- |
| `areaW` | `float` | Available inner content width in scaled GUI units. |
| `theme` | `NightTheme` | Active theme used for typography and spacing metrics. |

### `NightSection.RenderContext`

**Declaration:**

```java
public record RenderContext(
    GuiGraphicsExtractor graphics,
    SmoothScroller scroller,
    float areaX,
    float areaW,
    float startY,
    float viewTop,
    float viewBottom,
    float mouseX,
    float mouseY,
    float animDt,
    float alpha,
    boolean interactive,
    NightScreenActions actions
)
```

| Convenience Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `theme()` | `NightTheme` | Shorthand for `actions.theme()`. |
| `elapsedSeconds()` | `float` | Shorthand for `actions.elapsedSeconds()`. |

### Interface Methods

| Signature | Default | Description |
| :--- | :--- | :--- |
| `float measureHeight(MeasureContext context)` | *(required)* | Returns the total vertical height required by this section for `context.areaW()`. |
| `void render(RenderContext context)` | *(required)* | Renders the section starting at `(context.areaX(), context.startY())` and populates any interactive `NightHitRect` bounds. |
| `boolean onMouseClicked(NightScreenActions actions, float localX, float localY, int button)` | `return false;` | Handles mouse clicks in panel-local coordinates. Return `true` to consume. |
| `boolean onMouseDragged(NightScreenActions actions, float localX, float localY, int button)` | `return false;` | Handles mouse drags while held. |
| `boolean onMouseReleased(NightScreenActions actions, float localX, float localY, int button)` | `return false;` | Handles mouse button releases. |
| `boolean onMouseScrolled(NightScreenActions actions, float localX, float localY, float scrollDelta)` | `return false;` | Handles mouse wheel scrolling before the parent scroller consumes it. |
| `boolean onKeyPressed(NightScreenActions actions, KeyEvent event)` | `return false;` | Handles key presses while active. |
| `boolean onCharTyped(NightScreenActions actions, CharacterEvent event)` | `return false;` | Handles typed characters (for custom text inputs). |
| `boolean isTextInputFocused()` | `return false;` | Return `true` while a text field inside this section has keyboard focus (prevents menu close/search shortcuts and informs smart Escape). |
| `void clearFocus(NightScreenActions actions)` | *(no-op)* | Called when focus shifts away from this section or when Escape dismisses text focus. |
| `void clearHitboxes()` | *(no-op)* | Called before each frame's layout/render pass so stale hit rects are discarded. |

### Usage Example

```java
import dev.nightlib.model.NightHitRect;
import dev.nightlib.model.NightScreenActions;
import dev.nightlib.model.NightSection;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;

public final class BannerSection implements NightSection {
    private NightHitRect buttonHit = NightHitRect.EMPTY;

    @Override
    public float measureHeight(MeasureContext context) {
        return 36.0f;
    }

    @Override
    public void render(RenderContext ctx) {
        buttonHit = new NightHitRect(ctx.areaX(), ctx.startY(), ctx.areaW(), 36.0f);
        NightRender.drawRoundedRect(
            ctx.graphics(), buttonHit.x(), buttonHit.y(), buttonHit.w(), buttonHit.h(),
            8.0f, NightColor.multiplyAlpha(ctx.theme().accentColor(), 0.2f * ctx.alpha())
        );
        SatoshiFont.draw(
            ctx.graphics(), "Click Banner", buttonHit.x() + 12f, buttonHit.y() + 14f,
            5.5f, TextGradient.silver(ctx.alpha(), ctx.theme()), SatoshiWeight.SEMIBOLD
        );
    }

    @Override
    public boolean onMouseClicked(NightScreenActions actions, float localX, float localY, int button) {
        if (button == 0 && buttonHit.contains(localX, localY)) {
            actions.showToast("Banner clicked!");
            actions.spawnRipple(localX, localY);
            return true;
        }
        return false;
    }

    @Override
    public void clearHitboxes() {
        buttonHit = NightHitRect.EMPTY;
    }
}
```
