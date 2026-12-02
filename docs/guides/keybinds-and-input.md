---
description: Bind keyboard keys, modifier chords, and mouse buttons to cards and controls with NightKeybindManager, NightInputBind, BindMode, and NightLib's input mixins.
---

# Keybinds & Input

NightLib ships with a full keybinding system that handles keyboard keys, `Ctrl`/`Alt`/`Shift` modifier chords, mouse buttons (`MB3+`), and three activation modes (**Toggle**, **Hold**, and **Auto**) without polluting Minecraft's vanilla Controls menu.

## Core Types

- **`NightInputBind`** — Immutable record `(boolean isMouse, int code, int modifiers)` representing a key, key chord, or mouse button.
- **`BindMode`** — Enum controlling press/release behavior: `TOGGLE`, `HOLD`, and `AUTO`.
- **`NightKeybindProvider`** — Minimal interface used by `NightScreen` to read/write binds and modes.
- **`NightKeybindManager`** — Thread-safe `NightKeybindProvider` implementation backed by `ConcurrentHashMap` that dispatches in-game inputs directly to a `NightCatalog`.

## Creating & Matching `NightInputBind`

```java
// Unbound sentinel
NightInputBind none = NightInputBind.NONE; // isBound() == false

// Single keyboard key (GLFW / InputConstants key code)
NightInputBind rKey = NightInputBind.key(InputConstants.KEY_R);

// Modifier chord (Ctrl + Shift + G)
NightInputBind chord = NightInputBind.key(
    InputConstants.KEY_G,
    NightInputBind.MOD_CONTROL | NightInputBind.MOD_SHIFT
);

// Mouse side button (MB4)
NightInputBind sideBtn = NightInputBind.mouse(InputConstants.MOUSE_BUTTON_4);

// Formatted UI labels
rKey.formatLabel();    // "R"
chord.formatLabel();   // "C+S+G"
sideBtn.formatLabel(); // "MB4"
none.formatLabel();    // "Bind"
```

### Modifier Matching Rules
- `NightInputBind.MOD_SHIFT`, `MOD_CONTROL`, and `MOD_ALT` map directly to `InputConstants.MOD_SHIFT`, `MOD_CONTROL`, and `MOD_ALT`.
- `NightInputBind.key(keyCode, modifiers)` masks modifiers to `MOD_SHIFT | MOD_CONTROL | MOD_ALT`.
- When `modifiers == 0`, `matches(...)` accepts the key regardless of whether Shift/Ctrl/Alt are currently held (so a Sprint or Sneak player can still trigger a plain keybind like `R`).
- When `modifiers != 0`, all required modifier bits must be active (`(relevant & this.modifiers) == this.modifiers`).

## Activation Modes (`BindMode`)

| Mode | Short Tag | Behavior on Press & Release |
| --- | --- | --- |
| `TOGGLE` | `T` | Flips `catalog.setEnabled(id, !catalog.isEnabled(id))` on press. Release does nothing. |
| `HOLD` | `H` | Turns card ON on press (`setEnabled(id, true)`) and turns it OFF on release (`setEnabled(id, false)`). |
| `AUTO` | `A` | **Smart hybrid mode** with a `220ms` (`220_000_000 ns`) hold threshold: if the card was OFF, pressing turns it ON immediately; releasing within `220ms` leaves it ON (acting as Toggle), while holding `>= 220ms` turns it OFF on release (acting as Hold). If the card was already ON before pressing, releasing turns it OFF. |

Set a card's default mode when building the catalog:

```java
tab.card("camera_zoom", "Camera Zoom", NightIcon.ofItem(Items.SPYGLASS), card -> card
    .defaultBindMode(BindMode.AUTO)
    .subtitle("Tap to toggle zoom, or hold to peek")
);
```

`NightKeybindManager` only stores explicit user overrides in its internal `modes` map—if a user resets a card's mode back to its `defaultBindMode()`, it reverts cleanly without cluttering saved configs.

## Working with `NightKeybindManager`

When you use `NightApp`, a `NightKeybindManager` is created, attached to your catalog, ignored-key configured, and bound to `NightConfigStore` automatically. Access it via `app.keybinds()`:

```java
NightKeybindManager keybinds = app.keybinds();

// Programmatically assign default binds (e.g., on first launch)
if (!keybinds.getBind("camera_zoom").isBound()) {
    keybinds.setBind("camera_zoom", NightInputBind.key(InputConstants.KEY_C));
    keybinds.setBindMode("camera_zoom", BindMode.AUTO);
}

// Inspect current state
NightInputBind bind = keybinds.getBind("camera_zoom");
BindMode mode = keybinds.getBindMode("camera_zoom");
int totalBound = keybinds.boundCount();
```

### Standalone Usage (Without `NightApp`)

If you are assembling subsystems manually:

```java
NightKeybindManager keybinds = new NightKeybindManager(catalog);
keybinds.setIgnoredKeyPredicate(code -> code == InputConstants.KEY_RSHIFT);
keybinds.setOnChanged(configStore::save);

// Register with NightLib so KeyboardHandlerMixin, MouseHandlerMixin, and tick flush reach it
NightLib.registerKeybindManager(keybinds);
```

{% hint style="warning" %}
By default, a standalone `new NightKeybindManager()` ignores `InputConstants.KEY_GRAVE` (`\``). `NightApp` replaces that predicate with `k -> k == defaultOpenKeyCode`. Always set `setIgnoredKeyPredicate(...)` if your standalone menu uses a different toggle key so your open hotkey cannot accidentally trigger in-game binds.
{% endhint %}

## How Input Capture & Mixins Work

NightLib installs two minimal, cancellable client mixins declared in `nightlib.mixins.json` (`"compatibilityLevel": "JAVA_25"`):

1. **`KeyboardHandlerMixin`** (`@Mixin(KeyboardHandler.class)`) — Injects at `HEAD` of `keyPress(long window, int action, KeyEvent event)` and delegates to `NightLibClient.onKeyInput(action, event)`.
2. **`MouseHandlerMixin`** (`@Mixin(MouseHandler.class)`) — Injects at `HEAD` of `onButton(long window, MouseButtonInfo buttonInfo, int action)` and delegates to `NightLibClient.onMouseInput(buttonInfo.button(), action, buttonInfo.modifiers())`.

### Exact Dispatch Order

1. **Active `NightScreen` Bind Capture:**
   - If `mc.gui.screen() instanceof NightScreen nightScreen` and `action == InputConstants.PRESS`, NightLib calls `nightScreen.onRawKeyForBind(keyCode, modifiers)` (keyboard) or `nightScreen.onRawMouseButtonForBind(button)` (mouse).
   - Pure modifier keys (`LSHIFT`, `RSHIFT`, `LCONTROL`, `RCONTROL`, `LALT`, `RALT`) are absorbed without finalizing capture so you can hold a modifier and then press a chord key (such as `Ctrl+K`).
   - `ESCAPE`, `BACKSPACE`, or `DELETE` clears the bind; the configured `isCancelBindKey` (your app's `openKey`) cancels listening without unbinding.
   - If consumed, the mixin calls `ci.cancel()`.
2. **App Open Hotkey (Keyboard only):**
   - If `mc.gui.screen() == null` and `action == InputConstants.PRESS`, `NightLibClient` checks each `NightApp` in `NightLib.apps()`. The first app whose `defaultOpenKeyCode() == keyCode` opens via `app.openScreen()` and cancels the event.
3. **In-Game Keybind Execution:**
   - Requires `mc.player != null && mc.level != null`.
   - If another screen (like chat or inventory) is open, `PRESS` events are ignored, while `RELEASE` events **still pass through** so held `HOLD`/`AUTO` cards never get stuck active when a screen opens.
   - Left (`MOUSE_BUTTON_LEFT`) and right (`MOUSE_BUTTON_RIGHT`) mouse buttons are always ignored by `handleInGameInput` and bind capture so normal attack/use clicks cannot be hijacked; only `MOUSE_BUTTON_MIDDLE` (`MB3`) and `>= MOUSE_BUTTON_4` (`MB4`–`MB8`) can be bound.
   - **Action-only bindable cards** (`!card.isToggleable() && card.onAction() != null && card.isBindable()`): Pressing the bind enqueues `card.onAction()` onto `queuedActions`, which `NightLibClient.onEndClientTick` drains via `flushQueuedActions()` on the client tick thread.

## Handling `NightControl.Keybind` Sub-Binds

Because `NightKeybindManager` permits binding any `itemId` that is **not** a non-bindable `NightCard` (`card == null || card.isBindable()`), a `NightControl.Keybind` inside a card can target a custom sub-bind ID (like `"demo_hold_override"`).

If you want to trigger custom behavior when a sub-bind (an ID that isn't a card) is pressed, either:
- Implement a custom `NightKeybindProvider`, or
- Check `keybinds.getBind("my_sub_bind").matches(...)` in your own input handler, or
- Make the target a bindable `NightCard` with an `onAction` callback so `NightKeybindManager` dispatches it automatically.
