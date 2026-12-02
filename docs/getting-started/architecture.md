---
description: Architectural overview of NightLib's packages, NightApp lifecycle, mixin hooks, screen rendering pipeline, and data flow.
---

# Architecture

NightLib is structured around a clean separation between **declarative state** (`dev.nightlib.model`), **runtime services** (`bind`, `hud`, `notify`, `persist`, `theme`, `audio`), **rendering primitives** (`render`, `asset`), and **interactive UI views** (`screen`). `NightApp` acts as the high-level orchestrator that binds these layers together, while `NightLib` and `NightLibClient` bridge Fabric's lifecycle and Minecraft's input/HUD mixins.

## High-Level Component Map

```text
+------------------------------------------------------------------------------+
|                       Minecraft / Fabric Runtime                             |
|                                                                              |
|  Hud#extractRenderState        KeyboardHandler#keyPress  MouseHandler#onBtn  |
|       (HudMixin)                 (KeyboardHandlerMixin)  (MouseHandlerMixin) |
|          v                                  |                     |          |
|  NightLibClient.renderHudOverlays()         +----------+----------+          |
|  ClientTickEvents.END_CLIENT_TICK                      v                     |
|          |                                  NightLibClient.onKeyInput()      |
|          |                                  NightLibClient.onMouseInput()    |
+----------+---------------------------------------------+---------------------+
           |                                             |
           v                                             v
+------------------------------------------------------------------------------+
|                         NightLib Registry                                    |
|   apps()  |  standaloneKeybindManagers()  |  standaloneHudManagers()         |
|           |  standaloneNotifications()                                       |
+------------------------------------------------------------------------------+
                                     |
                                     v
+------------------------------------------------------------------------------+
|                            NightApp (per mod)                                |
|                                                                              |
|  +-----------------+   +--------------------+   +-------------------------+  |
|  |  NightCatalog   |<->| NightKeybindManager|   |    NightConfigStore     |  |
|  | (Categories,    |   | (TOGGLE/HOLD/AUTO) |<->|  NightStatePersistence  |  |
|  |  Tabs, Cards,   |   +--------------------+   |  NightCatalogSnapshot   |  |
|  |  Controls)      |                            +-------------------------+  |
|  +-----------------+                                         ^               |
|          |                                                   |               |
|          +-------------------+-------------------------------+               |
|                              v                                               |
|  +-----------------+   +--------------------+   +-------------------------+  |
|  |MutableNightTheme|   |  NightHudManager   |   |NightNotificationOverlay |  |
|  |NightThemeStudio |   |  NightHudElement   |   |NightNotificationConfig  |  |
|  |StudioSoundSink  |   |NightHudEditorScreen|   +-------------------------+  |
|  +-----------------+   +--------------------+                                |
|                              |                                               |
|                              v                                               |
|  +------------------------------------------------------------------------+  |
|  |             NightUiConfig  +  NightNavigationMemory                    |  |
|  |                                 |                                      |  |
|  |                            NightScreen                                 |  |
|  |  NightChrome | NightCardsView | NightDetailView | NightDashboardView   |  |
|  |  NightControlsRenderer | NightColorPickerModal | NightBindSettingsModal|  |
|  +------------------------------------------------------------------------+  |
|                              |                                               |
|                              v                                               |
|  +------------------------------------------------------------------------+  |
|  |        Rendering & Assets (NightRender, NightColor, SatoshiFont,       |  |
|  |        TextGradient, SmoothScroller, BlockIconRenderer, NightAssets,   |  |
|  |        NightIcon, LucideIcon, NightSounds)                             |  |
|  +------------------------------------------------------------------------+  |
+------------------------------------------------------------------------------+
```

## Package Breakdown

NightLib contains 74 Java source files organized into a root package and 12 focused subpackages:

| Package | Responsibility | Key Public Types |
| --- | --- | --- |
| `dev.nightlib` | Mod entrypoint, global registry, and all-in-one app builder | `NightLib`, `NightApp` |
| `dev.nightlib.model` | Declarative UI hierarchy, controls, bindings, sections, dashboard & session stats | `NightCatalog`, `NightCatalogBuilder`, `NightCategory`, `NightTab`, `TabLayoutMode`, `NightCard`, `NightChoice`, `NightControl`, `NightBinding`, `NightSection`, `NightHeaderAccessory`, `NightDashboardProvider`, `NightSessionTracker`, `NightModal`, `NightScreenActions`, `NightHitRect` |
| `dev.nightlib.screen` | Interactive `Screen` implementation, UI config, navigation memory, overview, and modals | `NightScreen`, `NightUiConfig`, `NightNavigationMemory`, `NightClientOverview`, `NightColorPickerModal` *(plus internal package-private view renderers)* |
| `dev.nightlib.theme` | Theme interface, live mutable theme, visual presets, context holder, and Theme Studio | `NightTheme`, `MutableNightTheme`, `NightThemeContext`, `NightThemeStudio`, `AccentPreset`, `GlassSurfacePreset`, `BorderStyle`, `FontGradientStyle`, `MotionCurve`, `NightCardStyle`, `NightLayoutStyle` |
| `dev.nightlib.bind` | Keyboard/mouse bindings, modifier chords, and multi-mode dispatch | `NightKeybindManager`, `NightKeybindProvider`, `NightInputBind`, `BindMode` |
| `dev.nightlib.hud` | On-screen HUD widgets, 9-point screen anchoring, manager, and drag-and-snap editor | `NightHudManager`, `NightHudElement`, `NightHudAnchor`, `NightHudEditorScreen` |
| `dev.nightlib.notify` | Animated HUD and in-panel notification stack | `NightNotificationOverlay`, `NightNotificationConfig`, `NightNotificationKind`, `NightNotificationLayout` |
| `dev.nightlib.persist` | JSON serialization of cards, controls, binds, HUD placement, window geometry, and profiles | `NightConfigStore`, `NightStatePersistence`, `NightCatalogSnapshot` |
| `dev.nightlib.render` | Anti-aliased 2D geometry, Satoshi atlas font, gradients, smooth scrolling, and Hi-Res item PiP | `NightRender`, `NightColor`, `SatoshiFont`, `SatoshiWeight`, `TextGradient`, `SmoothScroller`, `BlockIconRenderer` |
| `dev.nightlib.asset` | Resource namespace configuration, icon abstraction, and 51 bundled Lucide icons | `NightAssets`, `NightIcon`, `LucideIcon` |
| `dev.nightlib.audio` | Registered sound events, sound sink interface, and profiled UI audio playback | `NightSounds`, `NightSoundSink`, `StudioSoundSink` |
| `dev.nightlib.client` | Fabric client entrypoint, tick/input/HUD dispatcher, and dev-only showcase | `NightLibClient` *(and package-private `NightDevShowcase`)* |
| `dev.nightlib.mixin` | Minimal client mixins injecting into Minecraft's HUD, keyboard, and mouse handlers | `HudMixin`, `KeyboardHandlerMixin`, `MouseHandlerMixin` |

## Lifecycle & Runtime Flow

### 1. Initialization
1. **Common (`NightLib#onInitialize`)** — Calls `NightSounds.init()`, registering the eight `nightlib:*` `SoundEvent`s into `BuiltInRegistries.SOUND_EVENT`.
2. **Client (`NightLibClient#onInitializeClient`)** — Registers `BlockIconRenderer.NightItemPipRenderer` via Fabric's `PictureInPictureRendererRegistry`, calls `BlockIconRenderer.markPipRegistered()`, and subscribes `NightLibClient::onEndClientTick` to `ClientTickEvents.END_CLIENT_TICK`.
3. **Your Mod (`ClientModInitializer`)** — Builds a `NightCatalog` and calls `NightApp.builder(...).register()` (or registers standalone subsystems via `NightLib.registerKeybindManager`, `NightLib.registerHudManager`, and `NightLib.registerNotificationOverlay`).

### 2. Per-Tick Loop (`END_CLIENT_TICK`)
Every client tick, `NightLibClient.onEndClientTick(Minecraft)` performs three tasks:
1. On the very first tick in a development environment (`FabricLoader.getInstance().isDevelopmentEnvironment()`), if `NightLib.apps()` is still empty, registers `NightDevShowcase`.
2. Calls `NightSessionTracker.tick(client)` to track session uptime, coordinates, biomes, dimensions, distance walked/sprinted/other, jumps, swings, and the recent activity feed.
3. Flushes `queuedActions` on every registered `NightApp`'s `NightKeybindManager` and any standalone `NightKeybindManager`, ensuring non-toggleable card `onAction` callbacks triggered by hotkeys execute safely on the client tick thread.

### 3. Input Routing (`KeyboardHandlerMixin` & `MouseHandlerMixin`)
Both mixins inject at `@At("HEAD")` with `cancellable = true`:

- **When `NightScreen` is open:** Raw `PRESS` events are first offered to `nightScreen.onRawKeyForBind(keyCode, modifiers)` or `nightScreen.onRawMouseButtonForBind(button)`. If the screen is currently listening for a keybind capture, the event is consumed and cancelled before Minecraft processes it. Otherwise, standard `Screen` methods (`keyPressed`, `charTyped`, `mouseClicked`, `mouseDragged`, `mouseReleased`, `mouseScrolled`) handle interaction.
- **When no screen is open (`activeScreen == null`, read via `mc.gui.screen()`):** On keyboard `PRESS`, `NightLibClient` checks every registered `NightApp`'s `defaultOpenKeyCode()`. The first match calls `app.openScreen()` (which invokes `mc.gui.setScreen(createScreen())`) and cancels the event.
- **In-game keybinds (`mc.player != null && mc.level != null`):** Key and mouse (`MB3+`) press/release events dispatch to `handleInGameInput(...)` on every registered keybind manager. Notably, `RELEASE` events still fire even if a screen opened while a `HOLD` or `AUTO` key was held down, preventing stuck held states.

### 4. HUD & Notification Rendering (`HudMixin`)
`HudMixin` (`@Mixin(Hud.class)`) injects at `@At("RETURN")` of `Hud#extractRenderState(GuiGraphicsExtractor, DeltaTracker)` and calls `NightLibClient.renderHudOverlays(graphics)`:
1. Calls `BlockIconRenderer.beginGuiFrame()` to advance the frame counter for `GuiItemAtlas` frame rotation.
2. For each registered `NightApp`, renders `app.hudManager().renderHud(graphics)` followed by `app.notifications().renderHud(graphics)`.
3. Renders any standalone `NightHudManager` and `NightNotificationOverlay` instances.

{% hint style="info" %}
When `NightScreen` is open, `NightApp` configures `NightNotificationConfig.suppressHudForScreen` as `scr -> scr instanceof NightScreen` (evaluated against `mc.gui.screen()`). Instead of drawing behind the menu on the HUD pass, `NightScreen` calls `config.notifications().renderInsidePanel(...)` so alerts render crisply inside the glass window. Similarly, `NightHudManager.renderHud(...)` skips rendering when `mc.gui.screen() instanceof NightHudEditorScreen` because the editor renders interactive previews itself.
{% endhint %}

### 5. `NightScreen` Frame & Coordinate Model
`NightScreen` overrides `extractBackground(GuiGraphicsExtractor, int, int, float)` (calling `extractPanorama` / `extractBlurredBackground`) and `extractRenderState(GuiGraphicsExtractor, int, int, float)`, and synchronizes text-entry focus with Minecraft 26.3's `minecraft.textInputManager()` (`startTextInput(this)` / `stopTextInput(this)`) alongside `@Override public boolean isInputCaptured()`. It scales its logical panel (`panelWidth() × panelHeight()`, default `668 × 432` in `CLASSIC` or at least `748 × 448` in `CLIENT`) into the center of the Minecraft window using `uiSizeScale()`, open/close motion curve scale (`MotionCurve`), and user drag offsets stored in `NightNavigationMemory`.

Inside a single pushed 2D pose matrix:
1. Clears frame hitboxes (`NightScreenState#clearHitboxes`) and custom section hitboxes.
2. Renders the window chrome (`NightChrome`): outer glass surface, resize grip, left rail or client sidebar, and header/tabs/search bar.
3. Scissors the content viewport and renders whichever view is active (with smooth cross-fade transitions):
   - `NightDashboardView` (when Overview is open)
   - `NightDetailView` (when a card is opened for settings)
   - `NightCardsView` (search results, client category view, or classic tab view)
4. Renders any active `NightModal` (`NightColorPickerModal`, `NightBindSettingsModal`, or your custom modal) over a dimmed scrim.
5. Renders click ripples, in-panel notifications, hover tooltips, and bottom-edge toast messages on top.

## `NightApp` vs. Standalone Composition

NightLib supports two integration depths:

- **Recommended (`NightApp`):** Use `NightApp.builder(id, title)` when you want a complete mod UI with zero boilerplate. It creates and cross-wires `MutableNightTheme`, `StudioSoundSink`, `NightThemeStudio`, `NightKeybindManager`, `NightHudManager`, `NightNotificationOverlay`, `NightClientOverview`, `NightConfigStore`, `NightNavigationMemory`, and `NightUiConfig`.
- **Modular / Standalone:** Every major subsystem (`NightScreen` + `NightUiConfig`, `NightHudManager`, `NightKeybindManager`, `NightNotificationOverlay`, `NightConfigStore`) can be instantiated independently and registered individually with `NightLib.registerHudManager(...)`, `NightLib.registerKeybindManager(...)`, or `NightLib.registerNotificationOverlay(...)`.

## Next Step

Explore how NightLib itself puts these components together in the [Showcase Walkthrough](showcase-walkthrough.md).
