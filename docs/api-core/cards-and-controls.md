---
description: API reference for NightCard, NightChoice, NightBinding<T>, and NightControl with all ten control subtypes.
---

# Cards & Controls

Cards represent individual features, modules, or settings groups. Each card can carry mode choices (`NightChoice`), an inline `quickControl`, a full list of typed `NightControl` widgets in its detail view, and reactive value bindings via `NightBinding<T>`.

---

## `NightCard`

**Package:** `dev.nightlib.model`  
**Declaration:** `public final class NightCard`

Represents a module or option card inside a `NightTab`. Prefer constructing cards through `NightCatalogBuilder.CardBuilder` unless direct instantiation is required.

### Public Animation Fields

| Field | Type | Default | Purpose |
| :--- | :--- | :--- | :--- |
| `animToggle` | `public float` | `enabled ? 1.0f : 0.0f` | Animated toggle transition (`0..1`). |
| `animHover` | `public float` | `0.0f` | Exponentially smoothed hover intensity (`0..1`). |
| `animToggleHover` | `public float` | `0.0f` | Toggle pill hover state. |
| `animPinHover` | `public float` | `0.0f` | Pin icon hover state. |
| `animFocusX` | `public float` | `0.5f` | Normalized horizontal pointer spotlight coordinate (`0..1`). |
| `animFocusY` | `public float` | `0.5f` | Normalized vertical pointer spotlight coordinate (`0..1`). |
| `focusInitialized` | `public boolean` | `false` | Tracks whether `animFocusX`/`animFocusY` have snapped to an initial cursor position. |

### Constructors

`NightCard` provides two public constructors:

1. **23-parameter constructor** — identical to the full constructor below, omitting `defaultBindMode` (which defaults to `BindMode.TOGGLE`).
2. **24-parameter full constructor:**

```java
public NightCard(
    String id,
    String title,
    String subtitle,
    String summary,
    NightIcon icon,
    boolean enabled,
    boolean pinned,
    String keywords,
    int selectedChoice,
    List<NightChoice> choices,
    NightControl quickControl,
    List<NightControl> controls,
    boolean bindable,
    BindMode defaultBindMode,
    boolean toggleable,
    String actionLabel,
    String optionsLabel,
    String badgeText,
    Runnable onAction,
    Consumer<Boolean> onToggleChanged,
    IntConsumer onChoiceChanged,
    NightHeaderAccessory headerAccessory,
    NightSection customSection,
    BooleanSupplier visibleWhen
)
```

**Constructor normalization rules:**

* `id`, `title`, and `icon` are validated via `Objects.requireNonNull`.
* `subtitle`, `summary`, `keywords`, and `badgeText` normalize `null` to `""`.
* `enabled` is stored as `toggleable && enabled` (non-toggleable cards always report `isEnabled() == false`).
* `choices` and `controls` are defensively copied via `List.copyOf` (`List.of()` if `null`).
* `selectedChoice` is `0` if `choices` is empty, otherwise clamped to `[0, choices.size() - 1]`, and each choice's `animSelected` is initialized to `1.0f` or `0.0f`.
* `bindable` is normalized to `bindable && (toggleable || onAction != null)`.
* `defaultBindMode` is normalized to `(defaultBindMode != null && toggleable) ? defaultBindMode : BindMode.TOGGLE`.
* `actionLabel` defaults to `"Run"`, `optionsLabel` defaults to `"Options"`, and `visibleWhen` defaults to `() -> true`.

### Methods

| Signature | Return Type | Description |
| :--- | :--- | :--- |
| `id()` | `String` | Unique card ID. |
| `title()` | `String` | Display title. |
| `subtitle()` | `String` | Card face subtitle (never `null`). |
| `summary()` | `String` | Detail view description (never `null`). |
| `icon()` | `NightIcon` | Card icon. |
| `isEnabled()` | `boolean` | Current toggle state. |
| `setEnabledInternal(boolean enabled)` | `void` | Directly sets internal enabled flag without invoking callbacks (prefer `NightCatalog.setEnabled`). |
| `isPinned()` | `boolean` | Whether the card is pinned. |
| `setPinned(boolean pinned)` | `void` | Updates the pinned state. |
| `keywords()` | `String` | Extra search keywords (never `null`). |
| `selectedChoice()` | `int` | Active choice index. |
| `setSelectedChoiceInternal(int idx)` | `void` | Directly sets choice index without invoking callbacks (prefer `NightCatalog.setChoice`). |
| `choices()` | `List<NightChoice>` | Immutable list of mode choices. |
| `quickControl()` | `NightControl` | Optional inline quick control rendered on the card face (may be `null`). |
| `controls()` | `List<NightControl>` | Immutable list of all child controls. |
| `visibleControls()` | `List<NightControl>` | Immutable list of child controls where `NightControl::isVisible` is `true`. |
| `isBindable()` | `boolean` | Whether this card accepts a keybind. |
| `defaultBindMode()` | `BindMode` | Default bind mode (`TOGGLE`, `HOLD`, or `AUTO`). |
| `isToggleable()` | `boolean` | Whether this card can be toggled on/off. |
| `actionLabel()` | `String` | Button label for action cards (default `"Run"`). |
| `optionsLabel()` | `String` | Detail view trigger label (default `"Options"`). |
| `badgeText()` | `String` | Optional badge text (never `null`). |
| `onAction()` | `Runnable` | Action callback (may be `null`). |
| `onToggleChanged()` | `Consumer<Boolean>` | Per-card toggle listener (may be `null`). |
| `onChoiceChanged()` | `IntConsumer` | Per-card choice listener (may be `null`). |
| `headerAccessory()` | `NightHeaderAccessory` | Optional detail-header accessory (may be `null`). |
| `customSection()` | `NightSection` | Optional custom detail section (may be `null`). |
| `isVisible()` | `boolean` | Evaluates `visibleWhen.getAsBoolean()`. |
| `hoverPhaseOffset()` | `float` | Deterministic shimmer phase offset computed as `(id.hashCode() & 0xFF) * 0.0245f`. |
| `updateHoverState(boolean hovered, float normMouseX, float normMouseY, float dt)` | `void` | Advances `animHover`, `animFocusX`, and `animFocusY` using frame delta `dt` (clamped to `[0.0f, 0.1f]`). Relaxes spotlight toward `(0.5, 0.5)` when unhovered. |

---

## `NightChoice`

**Package:** `dev.nightlib.model`  
**Declaration:** `public final class NightChoice`

Represents one selectable mode pill inside a `NightCard`'s choice selector.

### Public Animation Fields

| Field | Type | Purpose |
| :--- | :--- | :--- |
| `animSelected` | `public float` | Animated active selection progress (`0..1`). |
| `animHover` | `public float` | Animated hover highlight (`0..1`). |
| `animPress` | `public float` | Click press impulse (`0..1`). |

### Constructor & Methods

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `NightChoice(String id, String label, NightIcon icon, String description)` | *(constructor)* | Requires non-null `id`, `label`, and `icon`. Normalizes null `description` to `""`. |
| `id()` | `String` | Choice identifier. |
| `label()` | `String` | Pill label text. |
| `icon()` | `NightIcon` | Pill icon. |
| `description()` | `String` | Tooltip / detail description (never `null`). |

---

## `NightBinding`

**Package:** `dev.nightlib.model`  
**Declaration:** `public final class NightBinding<T>`

Two-way observable value wrapper used by `Toggle`, `Slider`, `Select`, `Text`, and `ColorPicker` controls. Can either own a boxed value internally (`NightBinding.value(...)`) or bind directly to getters/setters on your mod's existing config object (`NightBinding.of(...)`).

### Static Factories

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `of(Supplier<T> getter, Consumer<T> setter)` | `static <T> NightBinding<T>` | Creates a binding delegating to external `getter` and `setter` (both non-null). |
| `value(T initialValue)` | `static <T> NightBinding<T>` | Delegates to `value(initialValue, null)`. |
| `value(T initialValue, Consumer<T> onChange)` | `static <T> NightBinding<T>` | Creates a self-contained boxed binding initialized to `initialValue` and registers `onChange` if non-null. |

### Instance Methods

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `get()` | `T` | Reads the current value from the backing `Supplier`. |
| `set(T newValue)` | `void` | Delegates to `set(newValue, true)`. |
| `set(T newValue, boolean notifyListeners)` | `void` | Reads previous value, writes `newValue`, and invokes registered listeners if `notifyListeners` is `true` and `!Objects.equals(prev, newValue)`. |
| `onChange(Consumer<T> listener)` | `NightBinding<T>` | Appends a non-null change listener and returns `this` for chaining. |

### Usage Example

```java
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.model.NightBinding;
import dev.nightlib.model.NightControl;

// Bind directly to an existing config field:
NightBinding<Float> gammaBinding = NightBinding.of(
    () -> myConfig.gamma,
    val -> myConfig.gamma = val
).onChange(val -> applyGamma(val));

NightControl.Slider gammaSlider = new NightControl.Slider(
    "gamma_slider", "Gamma", gammaBinding,
    1.0f, 16.0f, 0.5f, "x", 1, "Target lightmap gamma.", LucideIcon.SUN
);
```

---

## `NightControl`

**Package:** `dev.nightlib.model`  
**Declaration:** `public abstract class NightControl`

Base class for all ten control widgets rendered in card detail views (and optionally as a card's `quickControl`).

### Protected Constructor

| Signature | Behavior |
| :--- | :--- |
| `protected NightControl(String id, String label, String description, NightIcon icon)` | Requires non-null `id` and `label`. Normalizes null `description` to `""` and null `icon` to `LucideIcon.SLIDERS_HORIZONTAL`. |

### Public Animation Fields

| Field | Type | Purpose |
| :--- | :--- | :--- |
| `animHover` | `public float` | Smoothed hover intensity (`0..1`). |
| `animHighlight` | `public float` | Search-jump highlight flash intensity (`0..1`). |

### Common Methods

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `id()` | `final String` | Unique control ID indexed by `NightCatalog`. |
| `label()` | `final String` | Display label. |
| `description()` | `final String` | Secondary description text (never `null`). |
| `icon()` | `final NightIcon` | Control icon (never `null`). |
| `tooltip()` | `final String` | Optional hover tooltip text (default `""`). |
| `isFullWidth()` | `final boolean` | Whether the control spans both columns in 2-column detail layouts (default `false`). |
| `isVisible()` | `final boolean` | Evaluates `visibleWhen.getAsBoolean()` (default `true`). |
| `<S extends NightControl> S tooltip(String tooltipText)` | `S` | Sets hover tooltip (`null` becomes `""`) and returns `this`. |
| `<S extends NightControl> S fullWidth()` | `S` | Sets `fullWidth = true` and returns `this`. |
| `<S extends NightControl> S fullWidth(boolean spanBothColumns)` | `S` | Sets `fullWidth` explicitly and returns `this`. |
| `<S extends NightControl> S visibleWhen(BooleanSupplier predicate)` | `S` | Sets dynamic visibility predicate (`null` resets to `() -> true`) and returns `this`. |

---

### `NightControl.Toggle`

**Declaration:** `public static final class Toggle extends NightControl`

Boolean on/off switch backed by `NightBinding<Boolean>`.

* **Public animation fields:** `public float animToggle`, `public float animPress`.

| Constructor / Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `Toggle(String id, String label, boolean defaultValue, String description, NightIcon icon, Consumer<Boolean> onChanged)` | *(constructor)* | Wraps `defaultValue` and `onChanged` in `NightBinding.value(...)`. |
| `Toggle(String id, String label, NightBinding<Boolean> binding, String description, NightIcon icon)` | *(constructor)* | Uses the supplied non-null binding; initializes `animToggle` to `1.0f` or `0.0f`. |
| `get()` | `boolean` | Returns `Boolean.TRUE.equals(binding.get())`. |
| `set(boolean value)` | `void` | Calls `binding.set(value)` (notifies listeners on change). |
| `setSilent(boolean value)` | `void` | Calls `binding.set(value, false)` and snaps `animToggle` immediately. |
| `binding()` | `NightBinding<Boolean>` | Returns the underlying binding. |

---

### `NightControl.Slider`

**Declaration:** `public static final class Slider extends NightControl`

Single numeric slider with clamping, optional step quantization, scroll stepping, direct text entry in the UI, and custom value formatting. Backed by `NightBinding<Float>`.

* **Public animation fields:** `public float animNorm`, `public float animFocus`.
* **Validation:** `max` is clamped to at least `min + 0.0001f`; `step` and `decimals` are clamped to `>= 0`.

| Constructor / Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `Slider(String id, String label, float defaultValue, float min, float max, float step, String suffix, int decimals, String description, NightIcon icon, Consumer<Float> onChanged)` | *(constructor)* | Wraps `defaultValue` and `onChanged` in `NightBinding.value(...)`. |
| `Slider(String id, String label, NightBinding<Float> binding, float min, float max, float step, String suffix, int decimals, String description, NightIcon icon)` | *(constructor)* | Uses the supplied non-null binding; initializes `animNorm = normalized()`. |
| `formatter(Function<Float, String> customFormatter)` | `Slider` | Installs a custom display formatter overriding `decimals`/`suffix`. |
| `min()` / `max()` / `step()` | `float` | Configured slider bounds and step increment (`0f` = continuous). |
| `suffix()` | `String` | Display unit suffix (never `null`). |
| `decimals()` | `int` | Decimal places when using default formatting. |
| `binding()` | `NightBinding<Float>` | Underlying float binding. |
| `get()` | `float` | Returns binding value, or `min` if `null`. |
| `getInt()` | `int` | Returns `Math.round(get())`. |
| `normalized()` | `float` | Current value normalized into `[0.0f, 1.0f]`. |
| `setFromNormalized(float norm)` | `void` | Maps clamped `norm` into `[min, max]`, quantizes to `step`, and calls `binding.set(...)`. |
| `set(float newValue)` | `void` | Clamps and quantizes `newValue`, then calls `binding.set(...)`. |
| `setSilent(float newValue)` | `void` | Clamps and quantizes `newValue`, calls `binding.set(q, false)`, and snaps `animNorm`. |
| `stepBy(int steps)` | `void` | Increments/decrements by `steps * unit` where `unit` is `step` if `> 0`, else `1.0f` when `decimals <= 0`, else `10^-decimals`. |
| `formattedValue()` | `String` | Uses `formatter` if set; otherwise rounds to int + `suffix` when `decimals <= 0`, or formats with `"%." + decimals + "f%s"` (`Locale.ROOT`). |

---

### `NightControl.RangeSlider`

**Declaration:** `public static final class RangeSlider extends NightControl`

Dual-handle min/max numeric range slider. Guarantees `min <= low <= high <= max`.

* **Public animation fields:** `public float animLowNorm`, `public float animHighNorm`, `public float animFocus`.

| Constructor / Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `RangeSlider(String id, String label, float defaultLow, float defaultHigh, float min, float max, float step, String suffix, int decimals, String description, NightIcon icon, BiConsumer<Float, Float> onChanged)` | *(constructor)* | Automatically orders `Math.min(defaultLow, defaultHigh)` and `Math.max(defaultLow, defaultHigh)`, clamps and quantizes both. |
| `low()` / `high()` | `float` | Current lower and upper bounds. |
| `min()` / `max()` / `step()` | `float` | Configured domain bounds and step. |
| `suffix()` | `String` | Display unit suffix (never `null`). |
| `decimals()` | `int` | Decimal precision. |
| `valueFromNormalized(float norm)` | `float` | Maps clamped `norm` in `[0, 1]` to a quantized value in `[min, max]`. |
| `lowNormalized()` / `highNormalized()` | `float` | Normalized `[0, 1]` handle positions. |
| `setLowFromNormalized(float norm)` | `void` | Sets `low` to `Math.min(valueFromNormalized(norm), high)` with notification. |
| `setHighFromNormalized(float norm)` | `void` | Sets `high` to `Math.max(valueFromNormalized(norm), low)` with notification. |
| `stepLowBy(int steps)` / `stepHighBy(int steps)` | `void` | Steps lower handle within `[min, high]` or upper handle within `[low, max]`. |
| `setRange(float newLow, float newHigh, boolean notify)` | `void` | Orders, clamps, and quantizes both ends. If `notify` is `false`, snaps `animLowNorm` and `animHighNorm`. If `notify` is `true` and either value changed by `> 1e-5f`, invokes `onChanged.accept(low, high)`. |
| `formattedLow()` | `String` | Formats `low` without `suffix`. |
| `formattedHigh()` | `String` | Formats `high` with `suffix`. |
| `formattedRange()` | `String` | Returns `formattedLow() + " - " + formattedHigh()`. |

---

### `NightControl.Select`

**Declaration:** `public static final class Select extends NightControl`

Discrete option cycler backed by `NightBinding<Integer>`.

* **Public animation fields:** `public float animPress`.

| Constructor / Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `Select(String id, String label, List<String> options, int defaultIndex, String description, NightIcon icon, Consumer<Integer> onChanged)` | *(constructor)* | Wraps `defaultIndex` and `onChanged` in `NightBinding.value(...)`. Throws `IllegalArgumentException` if `options` is null or empty. |
| `Select(String id, String label, List<String> options, NightBinding<Integer> binding, String description, NightIcon icon)` | *(constructor)* | Defensively copies non-empty `options` with `List.copyOf`. |
| `options()` | `List<String>` | Immutable list of option strings. |
| `selectedIndex()` | `int` | Current index clamped to `[0, options.size() - 1]` (`0` if binding returns `null`). |
| `selectedOption()` | `String` | Returns `options.get(selectedIndex())`. |
| `select(int index)` | `void` | Wraps `index` modulo `options.size()` (handles negative indices) and calls `binding.set(...)`. |
| `setSilent(int index)` | `void` | Clamps `index` to `[0, options.size() - 1]` and calls `binding.set(clamped, false)`. |
| `cycleForward()` | `void` | Calls `select(selectedIndex() + 1)`. |
| `cycleBackward()` | `void` | Calls `select(selectedIndex() - 1)`. |

---

### `NightControl.Text`

**Declaration:** `public static final class Text extends NightControl`

Single-line text input (with optional password masking and custom character filtering) backed by `NightBinding<String>`.

* **Public animation fields:** `public float animFocus`, `public float animCaretX = -1.0f`, `public float keyPulse`.
* **Defaults:** Null `placeholder` becomes `"Type..."`; `maxLength` is clamped to `>= 1`; default character filter allows printable ASCII/Unicode characters (`ch >= 32 && ch != 127`).

| Constructor / Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `Text(String id, String label, String defaultValue, String placeholder, int maxLength, boolean password, String description, NightIcon icon, Consumer<String> onChanged)` | *(constructor)* | Wraps `defaultValue` (null → `""`) and `onChanged` in `NightBinding.value(...)`. |
| `Text(String id, String label, NightBinding<String> binding, String placeholder, int maxLength, boolean password, String description, NightIcon icon)` | *(constructor)* | Uses the supplied non-null binding. |
| `filter(Predicate<Character> filter)` | `Text` | Replaces the character filter predicate (ignores `null`) and returns `this`. |
| `get()` | `String` | Returns binding text (or `""` if `null`). |
| `set(String value)` | `void` | Normalizes `null` to `""`, truncates to `maxLength`, and calls `binding.set(...)`. |
| `setSilent(String value)` | `void` | Normalizes, truncates to `maxLength`, and calls `binding.set(clean, false)`. |
| `placeholder()` | `String` | Placeholder shown when empty. |
| `maxLength()` | `int` | Maximum character count (`>= 1`). |
| `isPassword()` | `boolean` | Whether rendered text is masked. |
| `acceptsChar(char c)` | `boolean` | Tests `characterFilter.test(c)`. |
| `displayValue()` | `String` | Returns raw text, or `"•".repeat(raw.length())` when `password` is `true` and non-empty. |

---

### `NightControl.ColorPicker`

**Declaration:** `public static final class ColorPicker extends NightControl`

Packed 32-bit ARGB color control backed by `NightBinding<Integer>`. Opens `NightColorPickerModal` in the UI.

* **Default icon:** `LucideIcon.PALETTE` when `icon` is `null`.
* **Alpha enforcement:** When `allowAlpha` is `false`, `get()`, `set(...)`, and `setSilent(...)` force alpha to opaque (`0xFF000000 | (val & 0x00FFFFFF)`). If the binding returns `null`, `get()` falls back to `0xFF2AA8FF`.

| Constructor / Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `ColorPicker(String id, String label, int defaultArgb, boolean allowAlpha, String description, NightIcon icon, Consumer<Integer> onChanged)` | *(constructor)* | Wraps `defaultArgb` and `onChanged` in `NightBinding.value(...)`. |
| `ColorPicker(String id, String label, NightBinding<Integer> binding, boolean allowAlpha, String description, NightIcon icon)` | *(constructor)* | Uses the supplied non-null binding. |
| `get()` | `int` | Returns current ARGB color (opaque if `!allowAlpha`). |
| `set(int argb)` | `void` | Sets ARGB color with notification. |
| `setSilent(int argb)` | `void` | Sets ARGB color without notification. |
| `allowAlpha()` | `boolean` | Whether translucency editing is permitted. |
| `hexLabel()` | `String` | Formats current color via `NightColor.toHexString(get(), allowAlpha)`. |

---

### `NightControl.Keybind`

**Declaration:** `public static final class Keybind extends NightControl`

Embedded keybind selector control that can either target a `NightKeybindManager` target ID or store a standalone `NightInputBind` + `BindMode`.

* **Default icon:** `LucideIcon.MOUSE` when `icon` is `null`.
* **Target ID fallback:** If `bindTargetId` is `null` or blank, defaults to `id`.

| Constructor / Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `Keybind(String id, String label, String bindTargetId, boolean allowModeSwitch, String description, NightIcon icon, BiConsumer<NightInputBind, BindMode> onChanged)` | *(constructor)* | Initializes `standaloneBind = NightInputBind.NONE`, `standaloneMode = BindMode.TOGGLE`. |
| `bindTargetId()` | `String` | Keybind target ID used to look up/save in `NightKeybindManager`. |
| `allowModeSwitch()` | `boolean` | Whether right-clicking the bind widget allows choosing Toggle / Hold / Auto. |
| `standaloneBind()` | `NightInputBind` | Current standalone bind (defaults to `NightInputBind.NONE`). |
| `standaloneMode()` | `BindMode` | Current standalone bind mode (defaults to `BindMode.TOGGLE`). |
| `setStandalone(NightInputBind bind, BindMode mode, boolean notify)` | `void` | Updates standalone bind/mode (`null` normalized to `NONE` / `TOGGLE`); invokes `onChanged` if `notify` is `true`. |
| `notifyChanged(NightInputBind bind, BindMode mode)` | `void` | Invokes `onChanged` (if non-null) with null-safe `bind` and `mode`. |

---

### `NightControl.Action`

**Declaration:** `public static final class Action extends NightControl`

Clickable action button inside a card's detail view, with optional two-click confirmation and toast feedback.

* **Default icon:** `LucideIcon.SPARKLES` when `icon` is `null`.
* **Public animation fields:** `public float animBtnHover`, `public float animPress`, `public float confirmTimer`.

| Constructor / Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `Action(String id, String label, String buttonLabel, String toastMessage, boolean confirmRequired, String description, NightIcon icon, Runnable onTrigger)` | *(constructor)* | Defaults null `buttonLabel` to `"Run"` and null `toastMessage` to `""`. |
| `buttonLabel()` | `String` | Text rendered inside the button. |
| `toastMessage()` | `String` | Optional toast message displayed after execution (never `null`). |
| `isConfirmRequired()` | `boolean` | When `true`, first click arms confirmation (`confirmTimer`) and a second click triggers `onTrigger`. |
| `onTrigger()` | `Runnable` | Callback executed when triggered (may be `null`). |

---

### `NightControl.Separator`

**Declaration:** `public static final class Separator extends NightControl`

Non-interactive visual section header/divider inside a card's detail view.

| Constructor | Behavior |
| :--- | :--- |
| `Separator(String id, String label, String subtitle, NightIcon icon)` | Stores `subtitle` in `description()`, defaults null `icon` to `LucideIcon.LAYERS`, and automatically calls `fullWidth(true)`. |

---

### `NightControl.Custom`

**Declaration:** `public static final class Custom extends NightControl`

Escape hatch for rendering and handling arbitrary interactive widgets inline alongside standard controls.

* **Nested `@FunctionalInterface` `Renderer`:**
  `void render(GuiGraphicsExtractor graphics, NightScreenActions actions, float x, float y, float w, float h, float mouseX, float mouseY, float animDt, float alpha, boolean interactive)`
* **Nested `@FunctionalInterface` `ClickHandler`:**
  `boolean onClick(NightScreenActions actions, float localX, float localY, float boxX, float boxY, float boxW, float boxH, int button)`

| Constructor / Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `Custom(String id, String label, float preferredHeight, Renderer renderer)` | *(constructor)* | Clamps `preferredHeight` to `>= 24.0f`, requires non-null `renderer`, sets description `""` and icon `LucideIcon.CUBOID`. |
| `onClick(ClickHandler handler)` | `Custom` | Sets click handler and returns `this`. |
| `onKey(BiConsumer<NightScreenActions, KeyEvent> handler)` | `Custom` | Sets key event handler and returns `this`. |
| `onChar(BiConsumer<NightScreenActions, CharacterEvent> handler)` | `Custom` | Sets character typed handler and returns `this`. |
| `preferredHeight()` | `float` | Desired widget height (`>= 24.0f`). |
| `renderer()` | `Renderer` | Non-null render callback. |
| `clickHandler()` | `ClickHandler` | Optional click handler (may be `null`). |
| `keyHandler()` | `BiConsumer<NightScreenActions, KeyEvent>` | Optional key handler (may be `null`). |
| `charHandler()` | `BiConsumer<NightScreenActions, CharacterEvent>` | Optional character handler (may be `null`). |

### Usage Example

```java
import dev.nightlib.model.NightControl;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;

NightControl.Custom previewBox = new NightControl.Custom(
    "my_preview", "Live Preview", 56f,
    (graphics, actions, x, y, w, h, mx, my, dt, alpha, interactive) -> {
        int bg = NightColor.multiplyAlpha(actions.theme().accentColor(), 0.25f * alpha);
        NightRender.drawRoundedRect(graphics, x, y, w, h, 8f, bg);
    }
)
    .onClick((actions, lx, ly, bx, by, bw, bh, button) -> {
        if (button == 0) {
            actions.showToast("Preview tapped");
            return true;
        }
        return false;
    })
    .fullWidth(true);
```
