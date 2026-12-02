---
description: Complete guide to all 10 NightControl types, reactive NightBinding data binding, NightChoice, custom NightModal dialogs, NightScreenActions, and NightHitRect.
---

# Controls & Bindings

NightLib provides **10 built-in `NightControl` types**, a lightweight `NightBinding<T>` abstraction for wiring controls directly to your mod's fields, `NightChoice` mode selectors, and extensible `NightModal` dialogs backed by `NightScreenActions`.

## Common `NightControl` Features

Every `NightControl` subclass inherits these properties and fluent modifiers:

```java
NightControl.Slider fov = card.slider(
    "my_fov", "Field of View", 90f, 30f, 120f, 1f, "°", 0,
    LucideIcon.EYE, "Camera angle while active.", null
)
    .tooltip("Right-click or double-click the value to type an exact number.")
    .fullWidth(true)
    .visibleWhen(() -> catalog.getBool("enable_custom_fov", true));
```

| Modifier / Getter | Behavior |
| --- | --- |
| `tooltip(String)` | Displays a floating glass hover tooltip (when `theme.tooltipsEnabled()` is `true`). |
| `fullWidth()` / `fullWidth(boolean)` | In Classic Detail View's two-column control grid, spans across both columns. (`Separator` defaults to `fullWidth(true)`.) |
| `visibleWhen(BooleanSupplier)` | Dynamically shows or hides the control without rebuilding the catalog. |
| `id()`, `label()`, `description()`, `icon()` | Metadata used for rendering, search indexing, and JSON persistence. |

## All 10 `NightControl` Types

### 1. `NightControl.Toggle`
Boolean switch backed by `NightBinding<Boolean>`.

```java
// Builder shortcut (internal value + callback)
card.toggle("smooth_cam", "Smooth Camera", true, LucideIcon.FEATHER,
    "Dampens mouse movement.", enabled -> myConfig.smoothCamera = enabled);

// Bound directly to your own config field via NightBinding
card.toggleBound("my_flag", "Enable Feature",
    NightBinding.of(() -> myConfig.enabled, v -> myConfig.enabled = v),
    LucideIcon.CHECK, "Direct field binding.");
```
- **Runtime API:** `get()`, `set(boolean)`, `setSilent(boolean)`, `binding()`.

### 2. `NightControl.Slider`
Single-value float slider with step snapping, wheel stepping, and click-to-type exact numeric entry.

```java
NightControl.Slider speed = card.slider(
    "zoom_speed", "Zoom Speed", 1.85f, 0.10f, 5.00f, 0.05f,
    "x", 2, LucideIcon.WIND, "Animation multiplier.", null
);

// Optional custom display formatter
speed.formatter(val -> val >= 4.95f ? "Instant" : String.format("%.2fx", val));
```
- **Constructors:** Accepts either a `defaultValue` + `Consumer<Float> onChanged` or a `NightBinding<Float>`.
- **User Interactions:** Drag track, hover + mouse wheel (`stepBy(±1)`), click/double-click/right-click the value pill to type an exact number (`Enter` to commit, `Escape` to cancel, `Ctrl+Backspace` to clear).
- **Runtime API:** `get()`, `getInt()`, `normalized()`, `set(float)`, `setSilent(float)`, `setFromNormalized(float)`, `stepBy(int)`, `formattedValue()`.

### 3. `NightControl.RangeSlider`
Dual-handle min/max slider that guarantees `low <= high`.

```java
card.rangeSlider(
    "delay_range", "Delay Range", 45f, 115f, 0f, 250f, 5f,
    "ms", 0, LucideIcon.CLOCK, "Randomize delay between min and max.",
    (low, high) -> { /* updated low & high */ }
).fullWidth(true);
```
- **User Interactions:** Drag either thumb (handles can cross each other naturally—whichever stays lower becomes `low`), hover near a handle and scroll to nudge it, or click/right-click either value pill to type an exact low or high value.
- **Runtime API:** `low()`, `high()`, `lowNormalized()`, `highNormalized()`, `setRange(low, high, notify)`, `stepLowBy(int)`, `stepHighBy(int)`, `formattedLow()`, `formattedHigh()`, `formattedRange()`.

### 4. `NightControl.Select`
Cycles through a non-empty `List<String>` of options.

```java
card.select(
    "sort_order", "Sort Order",
    List.of("Nearest", "Crosshair", "Lowest Health", "Recent"),
    0, LucideIcon.FOCUS, "Target selection order.",
    idx -> { /* 0..3 */ }
);
```
- **User Interactions:** Left-click (or click right chevron in Client layout) cycles forward; right-click (or click left chevron) cycles backward. Wraps around cleanly.
- **Runtime API:** `options()`, `selectedIndex()`, `selectedOption()`, `select(int)`, `setSilent(int)`, `cycleForward()`, `cycleBackward()`.

### 5. `NightControl.Text`
Single-line text input with optional password masking, character filtering, clipboard copy/paste (`Ctrl+C`, `Ctrl+V`), clear button, and max length.

```java
card.text(
    "hud_label", "HUD Label", "NightLib", "Enter label...",
    28, false, LucideIcon.TAG, "Shown in the watermark widget.", null
).fullWidth(true);

// Masked password field with custom character filter (alphanumeric + dash only)
card.text(
    "api_token", "API Token", "", "Paste token...",
    64, true, LucideIcon.SHIELD, "Masked input (Ctrl+C disabled).", null
).filter(c -> Character.isLetterOrDigit(c) || c == '-').fullWidth(true);
```
- **Note:** Password fields render bullet glyphs (`•`) via `displayValue()` and automatically disable `Ctrl+C` copying.
- **Runtime API:** `get()`, `set(String)`, `setSilent(String)`, `displayValue()`, `placeholder()`, `maxLength()`, `isPassword()`, `acceptsChar(char)`.

### 6. `NightControl.ColorPicker`
Displays a live ARGB swatch + hex code pill that opens `NightColorPickerModal` on click.

```java
card.color(
    "outline_color", "Outline Colour", 0xDC3B82F6, true,
    LucideIcon.PALETTE, "Supports alpha channel and hex paste.",
    argb -> myRenderer.setOutlineColor(argb)
);
```
- When `allowAlpha` is `false`, `get()` and `set(int)` force opaque alpha (`0xFF000000 | rgb`) and format hex as `#RRGGBB`; when `true`, hex formats as `#AARRGGBB` and the modal includes an alpha bar over a checkerboard preview.
- **Runtime API:** `get()`, `set(int)`, `setSilent(int)`, `allowAlpha()`, `hexLabel()`.

### 7. `NightControl.Keybind`
Inline keybind setting row inside a card's Detail View.

```java
card.keybind(
    "quick_key", "Quick Override", "my_override_target", true,
    LucideIcon.MOUSE, "Right-click to choose Toggle, Hold, or Auto.",
    (bind, mode) -> { /* notified on bind or mode changes */ }
);
```
- **Two operating modes:**
  - **Connected to `NightKeybindProvider`** (the default in `NightApp`): reads and writes binds under `bindTargetId` (defaults to `id` if blank).
  - **Standalone** (when `NightUiConfig#keybinds()` is `null`): stores `standaloneBind()` and `standaloneMode()` directly on the control.
- Left-clicking the bind pill enters capture mode; right-clicking opens `NightBindSettingsModal`. Clicking the mode pill cycles `BindMode` forward (left-click) or backward (right-click).

### 8. `NightControl.Action`
Trigger button with optional two-click safety confirmation and automatic toast message.

```java
card.action(
    "clear_cache", "Clear Cache", "Clear", "Cache cleared",
    true, // requires a second click within 2.4 seconds ("Confirm?")
    LucideIcon.DANGER, "Click twice to confirm.",
    () -> myCache.clear()
).fullWidth(true);
```

### 9. `NightControl.Separator`
Visual grouping divider (`fullWidth(true)` by default):
- In **Classic Detail View**, draws an icon, heading, optional subtitle, and fading accent divider line across both columns.
- In **Client Detail View**, splits subsequent controls into a fresh rounded settings group card with a section title above it.

```java
card.separator("sep_timing", "Timing", "Fine-tune response curves", LucideIcon.CLOCK);
```

### 10. `NightControl.Custom`
Escape hatch for embedding custom-drawn widgets directly inside a card's Detail View control list:

```java
NightControl.Custom meter = new NightControl.Custom(
    "signal_meter", "Signal", 34.0f,
    (graphics, actions, x, y, w, h, mouseX, mouseY, animDt, alpha, interactive) -> {
        NightRender.drawRoundedRect(graphics, x, y + 6f, w, h - 12f, 4f,
            NightColor.multiplyAlpha(actions.theme().accentColor(), 0.35f * alpha));
    }
)
    .onClick((actions, lx, ly, bx, by, bw, bh, button) -> {
        actions.showToast("Clicked meter at " + Math.round(lx - bx));
        return true;
    })
    .fullWidth(true);

card.control(meter);
```
- Supports fluent `.onClick(ClickHandler)`, `.onKey(BiConsumer<NightScreenActions, KeyEvent>)`, and `.onChar(BiConsumer<NightScreenActions, CharacterEvent>)`. Its `Renderer` callback receives a `GuiGraphicsExtractor`, and minimum `preferredHeight` is clamped to `24.0f`.

## Reactive Data Binding with `NightBinding<T>`

`NightBinding<T>` connects `Toggle`, `Slider`, `Select`, `Text`, and `ColorPicker` controls directly to external state without manual synchronization:

```java
// 1. Backing an external object's field
NightBinding<Float> gammaBinding = NightBinding.of(
    () -> MySettings.gamma,
    val -> MySettings.gamma = val
).onChange(val -> MyRenderer.markDirty());

NightControl.Slider gammaSlider = new NightControl.Slider(
    "gamma_slider", "Gamma", gammaBinding,
    0.5f, 3.0f, 0.1f, "x", 1,
    "Lighting multiplier.", LucideIcon.SUN
);

// 2. Self-contained boxed value with change listener
NightBinding<String> tagBinding = NightBinding.value("Default", next -> {
    System.out.println("Tag changed to: " + next);
});

// Update silently without firing listeners
gammaBinding.set(1.5f, false);
```

`NightBinding#set(T newValue, boolean notifyListeners)` compares the previous value with `Objects.equals(prev, newValue)` and only fires listeners when the value actually changed and `notifyListeners` is `true`.

## Mode Choices (`NightChoice`)

A `NightCard` can define a list of `NightChoice` modes via `card.choice(...)`:

```java
card.choice("Smooth", LucideIcon.FEATHER, "Gradually eases toward target.")
    .choice("Snappy", LucideIcon.ZAP, "Fast response curve.")
    .choice("custom_id", "Fixed", LucideIcon.SHIELD, "Locks to static value.")
    .selectedChoice(0)
    .onChoiceChanged(index -> {
        // index is 0, 1, or 2
    });
```

- In **Detailed cards**, choices render as circular icon buttons across the card body, and hovering a choice displays `"Label: Description"` in the card subtitle line.
- In **Detail View**, choices render as a segmented mode selector (with a sliding accent pill in Client style, or full-width choice pills in Classic style).

## Custom Modals (`NightModal`), `NightScreenActions`, & `NightHitRect`

To open an overlay dialog inside `NightScreen` (blocking clicks behind it over a dimmed backdrop), implement `NightModal` and pass it to `actions.openModal(modal)`:

```java
public final class ConfirmModal implements NightModal {
    private NightHitRect modalRect = NightHitRect.EMPTY;
    private NightHitRect okBtn = NightHitRect.EMPTY;
    private final Runnable onConfirm;

    public ConfirmModal(Runnable onConfirm) {
        this.onConfirm = onConfirm;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, NightScreenActions actions,
                       float panelW, float panelH, float mouseX, float mouseY,
                       float animDt, float alpha) {
        NightTheme theme = actions.theme();
        float w = 180f, h = 84f;
        float x = (panelW - w) * 0.5f;
        float y = (panelH - h) * 0.5f;
        modalRect = new NightHitRect(x, y, w, h);

        NightRender.drawRoundedRect(graphics, 0f, 0f, panelW, panelH, 12f,
            NightColor.argb(Math.round(78f * alpha), 6, 7, 10));
        NightRender.drawGlassCard(graphics, x, y, w, h, 10f * theme.cornerRadiusScale(),
            theme.windowTopColor(Math.round(248f * alpha)),
            theme.windowBottomColor(Math.round(252f * alpha)),
            NightColor.multiplyAlpha(theme.accentColor(), 0.75f * alpha),
            NightColor.argb(Math.round(36f * alpha), 220, 230, 248));

        SatoshiFont.drawCentered(graphics, "Reset all settings?", x + w * 0.5f, y + 18f,
            6.0f, TextGradient.pearl(alpha, theme.accentColor(), 0.25f, theme), SatoshiWeight.SEMIBOLD);

        okBtn = new NightHitRect(x + 40f, y + 48f, 100f, 20f);
        boolean hov = okBtn.contains(mouseX, mouseY);
        NightRender.drawThemedGlassCard(graphics, okBtn.x(), okBtn.y(), okBtn.w(), okBtn.h(), 6f,
            36f, 20f, 56f, 24f, alpha, hov ? 0.6f : 0.2f, hov ? 1f : 0f, theme);
        SatoshiFont.drawCentered(graphics, "Confirm", okBtn.centerX(), okBtn.y() + 7f,
            5.2f, TextGradient.accent(alpha, theme.accentColor(), theme), SatoshiWeight.SEMIBOLD);
    }

    @Override
    public boolean onMouseClicked(NightScreenActions actions, float localX, float localY, int button) {
        if (!modalRect.contains(localX, localY)) {
            actions.closeModal();
            return true;
        }
        if (okBtn.contains(localX, localY)) {
            onConfirm.run();
            actions.showToast("Settings reset");
            actions.sounds().playNotify();
            actions.closeModal();
            return true;
        }
        return true;
    }

    @Override
    public boolean onKeyPressed(NightScreenActions actions, KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            actions.closeModal();
            return true;
        }
        return false;
    }
}
```

### `NightScreenActions` Reference

`NightScreen` implements `NightScreenActions` and passes it into `NightSection`, `NightModal`, `NightControl.Custom`, `NightDashboardProvider.ActionHandler`, and `NightUiConfig#onUnhandledKeyPressed`:

- **Context:** `theme()`, `sounds()`, `elapsedSeconds()`, `panelWidth()`, `panelHeight()`
- **Feedback:** `showToast(String)`, `pushTooltip(title, body, anchorX, anchorY)`, `spawnRipple(x, y)` / `spawnRipple(x, y, maxRadius, color)`
- **Navigation & Overlays:** `openModal(NightModal)`, `closeModal()`, `requestClose()`, `closeOverlays()`, `openCardDetail(cardId, localX, localY)`, `openCardDetailAndHighlight(cardId, controlId, localX, localY)`, `openHudEditor()`, `refreshDashboardAnimation()`
- **Input & Saving:** `syncTextInput()`, `triggerAutoSave()`

### `NightHitRect` Utility

`NightHitRect(float x, float y, float w, float h)` is a lightweight immutable record for local panel hit-testing:
- `NightHitRect.EMPTY` — Zero-sized constant (`0, 0, 0, 0`).
- `contains(float px, float py)` — Returns `true` only when `w > 0 && h > 0` and `(px, py)` falls inside the bounds.
- `expand(float padX, float padY)` — Returns a symmetrically padded `NightHitRect`.
- `centerX()`, `centerY()` — Midpoint coordinates.
