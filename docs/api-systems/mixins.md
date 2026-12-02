---
description: Complete API and lifecycle reference for dev.nightlib.mixin and nightlib.mixins.json — injection targets, cancellation rules, tick dispatch, and compatibility notes.
---

# Mixins & Lifecycle (`dev.nightlib.mixin`)

NightLib ships three minimal, client-only SpongePowered mixins in `dev.nightlib.mixin`. Together with `NightLibClient`'s Fabric API client tick listener, they drive all registered `NightApp` instances as well as standalone HUD managers, keybind managers, and notification overlays without requiring dependent mods to write their own mixins.

---

## `nightlib.mixins.json`

Declared in `src/main/resources/fabric.mod.json` under `"mixins": ["nightlib.mixins.json"]` for Minecraft `~26.3`, Fabric Loader `>=0.20.1`, and Java `>=25`.

```json
{
	"required": true,
	"package": "dev.nightlib.mixin",
	"compatibilityLevel": "JAVA_25",
	"client": [
		"HudMixin",
		"KeyboardHandlerMixin",
		"MouseHandlerMixin"
	],
	"injectors": {
		"defaultRequire": 1
	}
}
```

| Property | Value | Meaning |
| :--- | :--- | :--- |
| `required` | `true` | Mixin configuration is mandatory at launch. |
| `package` | `"dev.nightlib.mixin"` | Package containing all NightLib mixin classes. |
| `compatibilityLevel` | `"JAVA_25"` | Targets Java 25 bytecode. |
| `client` | `["HudMixin", "KeyboardHandlerMixin", "MouseHandlerMixin"]` | Loaded exclusively in the client environment (never applied on dedicated servers). |
| `injectors.defaultRequire` | `1` | Fails fast if any `@Inject` fails to match its target method. |

---

## Mixin Reference

### `HudMixin`

```java
package dev.nightlib.mixin;

@Mixin(Hud.class)
public class HudMixin
```

| Property | Value |
| :--- | :--- |
| **Target Class** | `net.minecraft.client.gui.Hud` |
| **Target Method** | `extractRenderState` (`GuiGraphicsExtractor graphics, DeltaTracker deltaTracker`) |
| **Injection Point** | `@At("RETURN")` |
| **Handler Method** | `private void nightlib$onExtractHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci)` |
| **Cancellable** | `false` |

#### Behavior

Invokes `NightLibClient.renderHudOverlays(graphics)` after vanilla HUD render-state extraction completes, which executes in strict order:

1. `BlockIconRenderer.beginGuiFrame()` — advances the per-frame item/block PIP icon frame counter.
2. For every registered `NightApp` in `NightLib.apps()`:
   - `app.hudManager().renderHud(graphics)`
   - `app.notifications().renderHud(graphics)`
3. For every standalone `NightHudManager` in `NightLib.standaloneHudManagers()`:
   - `hud.renderHud(graphics)`
4. For every standalone `NightNotificationOverlay` in `NightLib.standaloneNotifications()`:
   - `overlay.renderHud(graphics)`

Because `HudMixin` injects at `@At("RETURN")`, NightLib HUD elements and notification toasts always render above vanilla HUD layers (hotbar, boss bar, scoreboard, subtitles). Individual managers handle their own suppression (`NightHudManager` skips rendering while `NightHudEditorScreen` is open; `NightNotificationOverlay` checks `config.suppressHudForScreen()`).

---

### `KeyboardHandlerMixin`

```java
package dev.nightlib.mixin;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin
```

| Property | Value |
| :--- | :--- |
| **Target Class** | `net.minecraft.client.KeyboardHandler` |
| **Target Method** | `keyPress` (`long window, int action, KeyEvent event`) |
| **Injection Point** | `@At("HEAD")` |
| **Handler Method** | `private void nightlib$onKeyPress(long window, int action, KeyEvent event, CallbackInfo ci)` |
| **Cancellable** | `true` — calls `ci.cancel()` when `NightLibClient.onKeyInput(action, event)` returns `true`. |

#### Dispatch & Cancellation Flow (`NightLibClient.onKeyInput`)

1. **Invalid key guard**: If `event.key() < 0`, returns `false` (no cancellation).
2. **`NightScreen` bind capture**: If `mc.gui.screen() instanceof NightScreen nightScreen`:
   - On `action == InputConstants.PRESS`, calls `nightScreen.onRawKeyForBind(keyCode, event.modifiers())`.
   - Returns `true` (cancels vanilla `keyPress`) **only** when `NightScreen` is actively listening for a keybind assignment. Otherwise returns `false` so normal `Screen#keyPressed` handles search, text inputs, Escape, and navigation.
3. **`NightApp` open key**: If `mc.gui.screen() == null && action == InputConstants.PRESS`:
   - Iterates `NightLib.apps()` in registration order.
   - For the first app where `keyCode == app.defaultOpenKeyCode()`, calls `app.openScreen()` and returns `true` (**cancels** vanilla `keyPress` so the open key does not also trigger a vanilla keybinding).
4. **In-world guard**: If `mc.player == null || mc.level == null`, returns `false`.
5. **Open-screen press guard**: If `mc.gui.screen() != null && action != InputConstants.RELEASE`, returns `false`.
   - Presses and repeats are ignored while any screen (chat, inventory, pause menu) is open.
   - **Releases (`InputConstants.RELEASE`) intentionally pass through** even when a screen is open so `BindMode.HOLD` and `BindMode.AUTO` cards never get stuck active if the player opens a menu while holding a key.
6. **In-game keybind dispatch**: Calls `handleInGameInput(false, keyCode, action, event.modifiers())` on every `NightApp`'s keybind manager and every standalone manager in `NightLib.standaloneKeybindManagers()`, then returns `false` (does **not** cancel vanilla keyboard handling).

---

### `MouseHandlerMixin`

```java
package dev.nightlib.mixin;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin
```

| Property | Value |
| :--- | :--- |
| **Target Class** | `net.minecraft.client.MouseHandler` |
| **Target Method** | `onButton` (`long window, MouseButtonInfo buttonInfo, int action`) |
| **Injection Point** | `@At("HEAD")` |
| **Handler Method** | `private void nightlib$onMouseButton(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo ci)` |
| **Cancellable** | `true` — calls `ci.cancel()` when `NightLibClient.onMouseInput(buttonInfo.button(), action, buttonInfo.modifiers())` returns `true`. |

#### Dispatch & Cancellation Flow (`NightLibClient.onMouseInput`)

1. **`NightScreen` mouse bind capture**: If `mc.gui.screen() instanceof NightScreen nightScreen`:
   - On `action == InputConstants.PRESS`, calls `nightScreen.onRawMouseButtonForBind(button)`.
   - Returns `true` (cancels vanilla `onButton`) only if `NightScreen` is listening for a bind **and** `button` is `MOUSE_BUTTON_MIDDLE` or `>= MOUSE_BUTTON_4`. Left/right clicks always pass through to normal UI clicking.
2. **In-world guard**: If `mc.player == null || mc.level == null`, returns `false`.
3. **Open-screen press guard**: If `mc.gui.screen() != null && action != InputConstants.RELEASE`, returns `false` (allows `InputConstants.RELEASE` through to release active `HOLD`/`AUTO` mouse binds cleanly).
4. **In-game mouse bind dispatch**: Calls `handleInGameInput(true, button, action, modifiers)` on every `NightApp`'s keybind manager and every standalone `NightKeybindManager`, then returns `false` (never cancels vanilla mouse input in gameplay; left and right mouse buttons are also ignored inside `NightKeybindManager#handleInGameInput`).

---

## Lifecycle & Integration Notes for Modders

### Initialization & Tick Loop Summary

| Lifecycle Hook | Entrypoint / Mechanism | What NightLib Executes |
| :--- | :--- | :--- |
| Common Mod Init | `NightLib#onInitialize()` (`main` entrypoint) | Calls `NightSounds.init()` to register all 8 `nightlib:*` sound events. |
| Client Mod Init | `NightLibClient#onInitializeClient()` (`client` entrypoint) | Registers `BlockIconRenderer.NightItemPipRenderer` with `PictureInPictureRendererRegistry`, calls `BlockIconRenderer.markPipRegistered()`, and subscribes `NightLibClient::onEndClientTick` to `ClientTickEvents.END_CLIENT_TICK`. |
| First Client Tick | `ClientTickEvents.END_CLIENT_TICK` | In a development environment (`FabricLoader.getInstance().isDevelopmentEnvironment()`), if no mod has registered a `NightApp` (and `-Dnightlib.showcase=false` is not set), registers the built-in dev showcase app. |
| Every Client Tick | `ClientTickEvents.END_CLIENT_TICK` | Calls `NightSessionTracker.tick(client)` and drains `flushQueuedActions()` on every `NightApp` and standalone `NightKeybindManager`. |
| Every HUD Frame | `HudMixin` (`Hud#extractRenderState` `@At("RETURN")`) | Calls `NightLibClient.renderHudOverlays(graphics)` for all apps and standalone HUD/notification instances. |
| Raw Key / Mouse Event | `KeyboardHandlerMixin` / `MouseHandlerMixin` (`@At("HEAD")`) | Captures bind assignments on `NightScreen`, opens registered `NightApp`s on their open key, and dispatches in-game press/release events to `NightKeybindManager`. |

### Practical Considerations When Integrating NightLib

{% hint style="warning" %}
**Open-key collisions between multiple `NightApp`s:** `KeyboardHandlerMixin` checks `NightLib.apps()` in registration order and cancels the key event on the first match. If multiple mods depend on NightLib in the same modpack, pick a distinct `openKey(...)` (default is `InputConstants.KEY_RSHIFT`) or allow users to open your screen via a vanilla Fabric `KeyMapping` / ModMenu integration.
{% endhint %}

- **No custom mixins needed for standard usage**: Registering a `NightApp` via `NightApp.builder(...).register()`—or registering standalone managers via `NightLib.registerHudManager(...)`, `NightLib.registerKeybindManager(...)`, and `NightLib.registerNotificationOverlay(...)`—automatically connects your mod to all three mixins and the client tick loop.
- **Action-only keybind thread/tick safety**: When a non-toggleable card with `onAction(...)` is triggered by a bound key or mouse button, `NightKeybindManager` does **not** invoke the runnable directly inside the GLFW `keyPress`/`onButton` callback; it queues the action and runs it during `ClientTickEvents.END_CLIENT_TICK` via `flushQueuedActions()`. That guarantees safe interaction with world, player, and screen APIs.
- **Mixin cancellation interplay**: If your own mod injects into `KeyboardHandler#keyPress` or `MouseHandler#onButton` at `@At("HEAD")`, keep in mind that NightLib cancels those methods while `NightScreen` is actively capturing a bind or when a `NightApp` open key opens its menu. During normal gameplay, NightLib never cancels keyboard or mouse events for bound cards.
- **Standalone subsystem wiring without `NightApp`**:

```java
import dev.nightlib.NightLib;
import dev.nightlib.bind.NightKeybindManager;
import dev.nightlib.hud.NightHudManager;
import dev.nightlib.notify.NightNotificationOverlay;
import net.fabricmc.api.ClientModInitializer;

public final class MyModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        NightHudManager hud = new NightHudManager();
        NightKeybindManager keybinds = new NightKeybindManager(myCatalog);
        NightNotificationOverlay notifications = new NightNotificationOverlay();

        // Automatically driven by HudMixin, KeyboardHandlerMixin, MouseHandlerMixin, and END_CLIENT_TICK
        NightLib.registerHudManager(hud);
        NightLib.registerKeybindManager(keybinds);
        NightLib.registerNotificationOverlay(notifications);
    }
}
```
