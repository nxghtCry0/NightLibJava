---
description: Complete API reference for dev.nightlib.bind — BindMode, NightInputBind, NightKeybindProvider, and NightKeybindManager.
---

# Keybinds & Input (`dev.nightlib.bind`)

The `dev.nightlib.bind` package manages keyboard and mouse button bindings for `NightCatalog` cards and standalone `NightControl.Keybind` controls. It supports Shift/Ctrl/Alt modifier combinations, three activation behaviors (`TOGGLE`, `HOLD`, and hybrid `AUTO`), safe deferred execution for action-only cards, and persistence snapshots.

---

## `BindMode`

```java
package dev.nightlib.bind;

public enum BindMode
```

Defines how pressing and releasing a bound key or mouse button controls a toggleable card's enabled state.

### Enum Constants

| Constant | `label()` | `shortTag()` | `description()` |
| :--- | :--- | :--- | :--- |
| `TOGGLE` | `"Toggle"` | `"T"` | `"Press once to turn on, press again to turn off."` |
| `HOLD` | `"Hold"` | `"H"` | `"Stays on only while you hold the key or button down."` |
| `AUTO` | `"Auto"` | `"A"` | `"Tap once to toggle, or hold down to turn off when released."` |

### Methods

| Method | Return Type | Description |
| :--- | :--- | :--- |
| `label()` | `String` | Returns the full human-readable mode name (`"Toggle"`, `"Hold"`, `"Auto"`). |
| `shortTag()` | `String` | Returns the single-letter badge tag (`"T"`, `"H"`, `"A"`). |
| `description()` | `String` | Returns the tooltip/help text describing how the mode works. |
| `next()` | `BindMode` | Cycles forward: `TOGGLE` -> `HOLD` -> `AUTO` -> `TOGGLE`. |
| `previous()` | `BindMode` | Cycles backward: `TOGGLE` -> `AUTO` -> `HOLD` -> `TOGGLE`. |
| `fromName(String raw)` | `static BindMode` | Parses a persisted mode name (`Locale.ROOT`, trimmed, uppercased). `"HOLD"` returns `HOLD`; `"AUTO"`, `"AUTO_DETECT"`, `"AUTODETECT"`, and `"HYBRID"` return `AUTO`; `null`, blank, or any other value returns `TOGGLE`. |

---

## `NightInputBind`

```java
package dev.nightlib.bind;

public record NightInputBind(boolean isMouse, int code, int modifiers)
```

Immutable value record representing a keyboard key or mouse button binding with optional modifier flags.

### Record Components

| Component | Type | Description |
| :--- | :--- | :--- |
| `isMouse` | `boolean` | `true` for a GLFW mouse button code; `false` for a GLFW keyboard key code (`InputConstants.KEY_*`). |
| `code` | `int` | GLFW key or mouse button code. Negative values (such as `-1`) represent an unbound state. |
| `modifiers` | `int` | Bitmask of `MOD_SHIFT`, `MOD_CONTROL`, and/or `MOD_ALT` (`0` for no required modifiers). |

### Public Constants

| Constant | Type | Value | Description |
| :--- | :--- | :--- | :--- |
| `MOD_SHIFT` | `int` | `InputConstants.MOD_SHIFT` | Shift modifier bitmask. |
| `MOD_CONTROL` | `int` | `InputConstants.MOD_CONTROL` | Control modifier bitmask. |
| `MOD_ALT` | `int` | `InputConstants.MOD_ALT` | Alt modifier bitmask. |
| `NONE` | `NightInputBind` | `new NightInputBind(false, -1, 0)` | Sentinel instance representing an unbound item. |

### Constructors & Static Factories

| Signature | Return Type | Description |
| :--- | :--- | :--- |
| `new NightInputBind(boolean isMouse, int code, int modifiers)` | `NightInputBind` | Canonical record constructor. |
| `new NightInputBind(boolean isMouse, int code)` | `NightInputBind` | Convenience constructor setting `modifiers` to `0`. |
| `NightInputBind.key(int keyCode)` | `static NightInputBind` | Creates a keyboard bind with no required modifiers. |
| `NightInputBind.key(int keyCode, int modifiers)` | `static NightInputBind` | Creates a keyboard bind, masking `modifiers` with `MOD_SHIFT \| MOD_CONTROL \| MOD_ALT`. |
| `NightInputBind.mouse(int button)` | `static NightInputBind` | Creates a mouse button bind with `modifiers = 0`. |

### Instance Methods

| Method | Return Type | Description |
| :--- | :--- | :--- |
| `isBound()` | `boolean` | Returns `true` if `code >= 0`. |
| `matches(boolean mouseEvent, int eventCode, int activeModifiers)` | `boolean` | Returns `true` if `isBound()`, `this.isMouse == mouseEvent`, `this.code == eventCode`, and either `this.modifiers == 0` or every modifier bit set in `this.modifiers` is present in `activeModifiers & (MOD_SHIFT \| MOD_CONTROL \| MOD_ALT)`. |
| `formatLabel()` | `String` | Formats a compact UI label (see formatting rules below). |

### `formatLabel()` Formatting Rules

- **Unbound** (`!isBound()`): returns `"Bind"`.
- **Modifier prefixes**: prepended in order `C+` (`MOD_CONTROL`), `A+` (`MOD_ALT`), `S+` (`MOD_SHIFT`). For example, Ctrl+Shift+R formats as `"C+S+R"`.
- **Mouse buttons**:
  - `MOUSE_BUTTON_LEFT` (0) -> `"MB1"`, `MOUSE_BUTTON_RIGHT` (1) -> `"MB2"`, `MOUSE_BUTTON_MIDDLE` (2) -> `"MB3"`
  - `MOUSE_BUTTON_4` (3) -> `"MB4"`, `MOUSE_BUTTON_5` (4) -> `"MB5"`, `MOUSE_BUTTON_6` (5) -> `"MB6"`, `MOUSE_BUTTON_7` (6) -> `"MB7"`, `MOUSE_BUTTON_8` (7) -> `"MB8"`
  - Any other code -> `"M" + code`
- **Special keyboard keys**:
  - `KEY_LSHIFT` -> `"LSHF"`, `KEY_RSHIFT` -> `"RSHF"`, `KEY_LCONTROL` -> `"LCTL"`, `KEY_RCONTROL` -> `"RCTL"`, `KEY_LALT` -> `"LALT"`, `KEY_RALT` -> `"RALT"`
  - `KEY_CAPSLOCK` -> `"CAPS"`, `KEY_TAB` -> `"TAB"`, `KEY_SPACE` -> `"SPC"`, `KEY_RETURN` -> `"ENT"`
  - `KEY_INSERT` -> `"INS"`, `KEY_HOME` -> `"HOME"`, `KEY_END` -> `"END"`, `KEY_PAGEUP` -> `"PGUP"`, `KEY_PAGEDOWN` -> `"PGDN"`
  - `KEY_UP` -> `"UP"`, `KEY_DOWN` -> `"DOWN"`, `KEY_LEFT` -> `"LEFT"`, `KEY_RIGHT` -> `"RGHT"`
- **All other keyboard keys**: queries `InputConstants.Type.KEYBOARD.getOrCreate(code).getDisplayName()`, uppercases with `Locale.ROOT`, truncates to at most 5 characters, or falls back to `"K" + code` if empty.

---

## `NightKeybindProvider`

```java
package dev.nightlib.bind;

public interface NightKeybindProvider
```

Abstraction consumed by `NightScreen` and `NightBindSettingsModal` to read and mutate binds and bind modes by item ID. Implement this interface if you want to back NightLib's bind UI with your own mod's keybind storage instead of `NightKeybindManager`.

### Methods

| Method | Return Type | Default Implementation | Description |
| :--- | :--- | :--- | :--- |
| `getBind(String itemId)` | `NightInputBind` | *(abstract)* | Returns the active `NightInputBind` for `itemId`, or `NightInputBind.NONE` if unbound. |
| `setBind(String itemId, NightInputBind bind)` | `void` | *(abstract)* | Assigns or clears the bind for `itemId`. |
| `getBindMode(String itemId)` | `BindMode` | Returns `BindMode.TOGGLE` | Returns the activation mode for `itemId`. |
| `setBindMode(String itemId, BindMode mode)` | `void` | No-op | Updates the activation mode for `itemId`. |
| `boundCount()` | `int` | Returns `0` | Returns the total number of currently bound items. |

---

## `NightKeybindManager`

```java
package dev.nightlib.bind;

public final class NightKeybindManager implements NightKeybindProvider
```

Thread-safe default implementation of `NightKeybindProvider` backed by `ConcurrentHashMap` and `ConcurrentLinkedQueue`. Connects raw in-game keyboard/mouse events (dispatched by [KeyboardHandlerMixin and MouseHandlerMixin](mixins.md)) directly to a `NightCatalog`.

### Constructors

| Constructor | Description |
| :--- | :--- |
| `public NightKeybindManager()` | Creates an unattached manager; call `attachCatalog(NightCatalog)` before handling in-game inputs. |
| `public NightKeybindManager(NightCatalog catalog)` | Creates a manager immediately bound to `catalog`. |

### Configuration & Wiring Methods

| Method | Return Type | Description |
| :--- | :--- | :--- |
| `attachCatalog(NightCatalog catalog)` | `void` | Attaches or replaces the `NightCatalog` whose cards this manager drives. |
| `setOnChanged(Runnable onChanged)` | `void` | Registers a listener invoked after every `setBind(...)` or `setBindMode(...)` call (used by `NightApp` to trigger auto-save). |
| `setIgnoredKeyPredicate(IntPredicate predicate)` | `void` | Configures keyboard key codes ignored by `handleInGameInput`. Defaults to `code -> code == InputConstants.KEY_GRAVE` (`NightApp` replaces this with `k -> k == defaultOpenKeyCode`). Passing `null` sets `c -> false`. |

### `NightKeybindProvider` Methods

| Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `getBind(String itemId)` | `NightInputBind` | Returns `NightInputBind.NONE` if `itemId` is null/empty, belongs to a card with `isBindable() == false`, or is unbound; otherwise returns the stored bind. |
| `setBind(String itemId, NightInputBind bind)` | `void` | If `bind == null`, `!bind.isBound()`, or the item is not bindable, removes any existing bind and clears active `HOLD`/`AUTO` tracking for `itemId`. Otherwise stores `bind`. Invokes `onChanged` if set. |
| `getBindMode(String itemId)` | `BindMode` | Returns `BindMode.TOGGLE` if the item is not bindable. Otherwise returns the explicit mode override if stored, else the catalog card's `defaultBindMode()`, else `BindMode.TOGGLE`. |
| `setBindMode(String itemId, BindMode mode)` | `void` | Clears active `HOLD`/`AUTO` tracking for `itemId`. Removes any explicit override when `mode == null`, the item is not bindable, or `mode == defaultModeFor(itemId)`; otherwise stores `mode`. Invokes `onChanged` if set. |
| `boundCount()` | `int` | Returns the number of currently bound item IDs. |

### Persistence & Runtime Dispatch Methods

| Method | Return Type | Description |
| :--- | :--- | :--- |
| `snapshotBinds()` | `Map<String, NightInputBind>` | Returns a new `LinkedHashMap` copy of all active binds. |
| `snapshotModes()` | `Map<String, BindMode>` | Returns a new `LinkedHashMap` copy of all explicit (non-default) mode overrides. |
| `loadBinds(Map<String, NightInputBind> loadedBinds, Map<String, BindMode> loadedModes)` | `void` | Clears all binds, mode overrides, and active hold/auto states, then loads valid bindable entries (storing mode overrides only when they differ from the card's default mode). Does **not** fire `onChanged`. |
| `flushQueuedActions()` | `void` | Polls and executes all pending action-card `Runnable`s queued by `handleInGameInput`. Invoked automatically on `ClientTickEvents.END_CLIENT_TICK` by `NightLibClient`. |
| `handleInGameInput(boolean isMouse, int code, int action, int modifiers)` | `void` | Processes a raw GLFW press or release event against all bound items in the attached catalog. |

### `handleInGameInput` Execution Rules

1. **Guards**:
   - Returns immediately if `catalog == null` or `code < 0`.
   - Ignores keyboard keys matching `ignoredKeyPredicate`.
   - Ignores `InputConstants.MOUSE_BUTTON_LEFT` and `InputConstants.MOUSE_BUTTON_RIGHT` so primary/secondary gameplay clicks are never treated as module keybinds.
2. **On `InputConstants.PRESS`**:
   - Iterates every `(id, bind)` whose `bind.matches(isMouse, code, modifiers)` is `true`.
   - Skips catalog cards with `card.isBindable() == false`.
   - **Action-only cards** (`card.onAction() != null && !card.isToggleable()`): enqueues `card.onAction()` into the internal `ConcurrentLinkedQueue` so it runs on the client tick thread inside `flushQueuedActions()`.
   - **Toggleable cards**:
     - `BindMode.HOLD`: records `id` as actively held and calls `catalog.setEnabled(id, true)` if not already held.
     - `BindMode.AUTO`: records `(System.nanoTime(), alreadyOn)`; if `alreadyOn` is `false`, immediately calls `catalog.setEnabled(id, true)`.
     - `BindMode.TOGGLE`: flips `catalog.setEnabled(id, !catalog.isEnabled(id))`.
3. **On `InputConstants.RELEASE`**:
   - Matches binds solely by `bind.isMouse() == isMouse && bind.code() == code` (intentionally ignoring `modifiers` so releasing Shift/Ctrl/Alt before releasing the main key never leaves a `HOLD` or `AUTO` bind stuck on).
   - `BindMode.HOLD`: if `id` was actively held, removes it and calls `catalog.setEnabled(id, false)`.
   - `BindMode.AUTO`: if `id` has an active press record, removes it and calls `catalog.setEnabled(id, false)` if the key was held for **at least 220 ms** (`220_000_000L` ns) **or** the card was already enabled before the press. A quick tap (`< 220 ms`) from the off state leaves the card toggled on.

{% hint style="info" %}
In `NightScreen`, pressing a key while listening for a bind assigns `NightInputBind.key(keyCode, modifiers)` (ignoring pure modifier keys by themselves). Pressing `Escape`, `Backspace`, or `Delete` clears the bind to `NightInputBind.NONE`. Mouse binding inside `NightScreen` accepts `MOUSE_BUTTON_MIDDLE` or extra buttons (`>= MOUSE_BUTTON_4`).
{% endhint %}

---

## Usage Example

```java
import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.NightLib;
import dev.nightlib.bind.BindMode;
import dev.nightlib.bind.NightInputBind;
import dev.nightlib.bind.NightKeybindManager;
import dev.nightlib.model.NightCatalog;

NightKeybindManager keybinds = new NightKeybindManager(catalog);

// Bind "zoom_card" to C in hybrid Auto mode (tap to toggle, hold >= 220ms to release)
keybinds.setBind("zoom_card", NightInputBind.key(InputConstants.KEY_C));
keybinds.setBindMode("zoom_card", BindMode.AUTO);

// Bind "reload_action" to Ctrl + Shift + R
keybinds.setBind(
    "reload_action",
    NightInputBind.key(InputConstants.KEY_R, NightInputBind.MOD_CONTROL | NightInputBind.MOD_SHIFT)
);

// Bind "sprint_card" to Mouse Button 4 in Hold mode
keybinds.setBind("sprint_card", NightInputBind.mouse(InputConstants.MOUSE_BUTTON_4));
keybinds.setBindMode("sprint_card", BindMode.HOLD);

// Format labels for custom HUD/UI display
String label = keybinds.getBind("reload_action").formatLabel(); // "C+S+R"

// Standalone registration (not needed when using NightApp)
NightLib.registerKeybindManager(keybinds);
```
