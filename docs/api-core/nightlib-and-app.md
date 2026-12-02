---
description: API reference for NightLib, NightApp, NightApp.Builder, NightLibClient, and NightDevShowcase.
---

# NightLib & NightApp

These four classes form NightLib's Fabric lifecycle entrypoints, global subsystem registry, and high-level application container.

---

## `NightLib`

**Package:** `dev.nightlib`  
**Declaration:** `public final class NightLib implements ModInitializer`

The main Fabric mod entrypoint (`"main": ["dev.nightlib.NightLib"]` in `fabric.mod.json`) and thread-safe global registry for `NightApp` instances and standalone subsystems (`NightKeybindManager`, `NightNotificationOverlay`, `NightHudManager`). All internal lists use `CopyOnWriteArrayList`.

### Constants

| Field | Type | Value / Description |
| :--- | :--- | :--- |
| `MOD_ID` | `public static final String` | `NightAssets.DEFAULT_NAMESPACE` (`"nightlib"`). |
| `LOGGER` | `public static final Logger` | `LoggerFactory.getLogger("NightLib")`. |

### Methods

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `onInitialize()` | `void` | Fabric `ModInitializer` entrypoint. Calls `NightSounds.init()` and logs `"NightLib initialized."`. |
| `id(String path)` | `static Identifier` | Creates `Identifier.fromNamespaceAndPath(MOD_ID, path)`. |
| `registerApp(NightApp app)` | `static void` | Registers a `NightApp` if non-null and not already registered (`addIfAbsent`). When newly added, executes all registered `onAppRegistered` hooks in order. |
| `apps()` | `static List<NightApp>` | Returns an unmodifiable view of all registered `NightApp` instances. |
| `registerKeybindManager(NightKeybindManager manager)` | `static void` | Registers a standalone `NightKeybindManager` (null-safe, deduplicated via `addIfAbsent`) so `NightLibClient` dispatches raw input and flushes queued actions for it. |
| `standaloneKeybindManagers()` | `static List<NightKeybindManager>` | Returns an unmodifiable view of registered standalone keybind managers. |
| `registerNotificationOverlay(NightNotificationOverlay overlay)` | `static void` | Registers a standalone `NightNotificationOverlay` (null-safe, deduplicated via `addIfAbsent`) so `NightLibClient.renderHudOverlays` renders it each HUD frame. |
| `standaloneNotifications()` | `static List<NightNotificationOverlay>` | Returns an unmodifiable view of registered standalone notification overlays. |
| `registerHudManager(NightHudManager hudManager)` | `static void` | Registers a standalone `NightHudManager` (null-safe, deduplicated via `addIfAbsent`) so `NightLibClient.renderHudOverlays` renders its HUD elements. |
| `standaloneHudManagers()` | `static List<NightHudManager>` | Returns an unmodifiable view of registered standalone HUD managers. |
| `onAppRegistered(Runnable callback)` | `static void` | Adds a non-null hook invoked whenever a new `NightApp` is registered via `registerApp(NightApp)`. |

### Usage Example

```java
import dev.nightlib.NightLib;
import net.minecraft.resources.Identifier;

Identifier customTexture = NightLib.id("textures/gui/banner.png");

NightLib.onAppRegistered(() ->
    NightLib.LOGGER.info("Registered apps: {}", NightLib.apps().size())
);
```

---

## `NightApp`

**Package:** `dev.nightlib`  
**Declaration:** `public final class NightApp`

Batteries-included application container that wires together a `NightCatalog`, `MutableNightTheme`, `StudioSoundSink`, `NightKeybindManager`, `NightNotificationOverlay`, `NightHudManager`, `NightConfigStore`, `NightNavigationMemory`, `NightThemeStudio` settings category, `NightClientOverview` dashboard, and `NightUiConfig`.

Construct instances through `NightApp.builder(String id, String title)`.

### Automatic Wiring Performed at Build Time

When `NightApp.Builder.build()` runs, `NightApp` performs the following initialization sequence:

1. **Theme & Layout Defaults:** Uses the supplied `MutableNightTheme` (or creates `new MutableNightTheme()`) and applies `theme.configureDefaultLayout(layoutStyle, cardStyle)`.
2. **Core Services:** Initializes `StudioSoundSink` (or creates a default instance), `NightThemeStudio.StudioBindingState`, `NightNavigationMemory`, and `new NightConfigStore(id)`.
3. **Catalog & Settings Studio:** Builds the catalog from the `catalog(Consumer<NightCatalogBuilder>)` consumer if used, otherwise uses the `NightCatalog` supplied via `catalog(NightCatalog)`, falling back to an empty `NightCatalog.builder().build()`. When `includeSettingsStudio` is `true` (default), appends a `"settings"` category produced by `NightThemeStudio.createSettingsCategory(...)`.
4. **Keybinds:** Creates `new NightKeybindManager(catalog)` and ignores `defaultOpenKeyCode` via `setIgnoredKeyPredicate(k -> k == defaultOpenKeyCode)`.
5. **HUD & Notifications:** Creates `new NightHudManager(() -> theme)`, registers every configured `NightHudElement`, and builds a `NightNotificationOverlay` whose config reads notification flags/layout/duration from `studioState` and hides HUD toasts whenever `scr instanceof NightScreen`.
6. **Persistence & Auto-Save:** Binds `configStore` to `(catalog, keybinds, hudManager, navigationMemory)`. Hooks `keybinds.setOnChanged(...)`, studio sync, `uiConfig.onAutoSave(...)`, and `catalog.setOnCardToggleListener(...)` to call `configStore.save()` whenever `studioState.autoSave` is enabled.
7. **Toggle Side Effects:** On card toggle, when `notify` is `true`, plays `sounds.playToggle(enabled)`, logs an entry to `NightSessionTracker.recordEvent(...)`, and pushes a toast to `notifications.pushToggle(...)` (appending `" • " + bind.formatLabel()` when the card is bound).
8. **Dashboard & `NightUiConfig`:** Uses the explicit `dashboard`, or `new NightClientOverview(catalog, configStore::save)` if `includeOverview` is `true`, else `null`. Builds `NightUiConfig` with `showSaveButton(true)`, `smartEscape`, toggle-close/cancel-bind matching `defaultOpenKeyCode`, optional `sidebarBrandTitle` / `sidebarSubtitle`, and finally invokes `customizeUiConfig` if supplied.
9. **Theme Context & Initial Load:** Sets `NightThemeContext.setCurrent(theme)` and immediately invokes `configStore.load()` to restore saved state from disk.

{% hint style="success" %}
Because `configStore.load()` runs inside `build()`, any `onToggleChanged` or control `onChange` callbacks attached to your catalog are invoked during construction if a saved JSON config already exists on disk.
{% endhint %}

### Static Factory

| Signature | Return Type | Description |
| :--- | :--- | :--- |
| `builder(String id, String title)` | `static NightApp.Builder` | Creates a new `NightApp.Builder`. Both `id` and `title` are required (`Objects.requireNonNull`). |

### Instance Methods

| Signature | Return Type | Description |
| :--- | :--- | :--- |
| `id()` | `String` | Unique application identifier (also used by `NightConfigStore` for `<id>.json` and `<id>-profiles/`). |
| `title()` | `String` | Display title used for the `NightScreen` window. |
| `defaultOpenKeyCode()` | `int` | GLFW key code that opens this app's screen when pressed in-game with no screen active. |
| `theme()` | `MutableNightTheme` | Live mutable theme instance bound to this app. |
| `sounds()` | `StudioSoundSink` | Sound sink used for UI clicks, toggles, and notifications. |
| `catalog()` | `NightCatalog` | Complete catalog (including the appended `"settings"` category if enabled). |
| `keybinds()` | `NightKeybindManager` | Keybind manager bound to this app's catalog. |
| `notifications()` | `NightNotificationOverlay` | Notification overlay instance for this app. |
| `hudManager()` | `NightHudManager` | HUD manager holding all registered `NightHudElement` instances. |
| `configStore()` | `NightConfigStore` | Config & profile store bound to this app's state. |
| `navigationMemory()` | `NightNavigationMemory` | Remembers selected category, tab, client pill, search filter, and window geometry. |
| `uiConfig()` | `NightUiConfig` | Immutable UI configuration passed to `NightScreen`. |
| `createScreen()` | `NightScreen` | Instantiates and returns `new NightScreen(uiConfig)`. |
| `openScreen()` | `void` | Opens `createScreen()` via `mc.gui.setScreen(createScreen())` on `Minecraft.getInstance()` if the client instance is non-null. |
| `openHudEditor()` | `void` | Opens `new NightHudEditorScreen(hudManager, mc.gui.screen(), sounds, configStore::save)` via `mc.gui.setScreen(...)` on `Minecraft.getInstance()` if non-null. |

---

## `NightApp.Builder`

**Package:** `dev.nightlib`  
**Declaration:** `public static final class Builder`

Fluent builder for `NightApp`.

### Constructor

| Signature | Behavior |
| :--- | :--- |
| `Builder(String id, String title)` | Throws `NullPointerException` if `id` or `title` is `null`. |

### Configuration Methods

| Signature | Default Value | Description |
| :--- | :--- | :--- |
| `openKey(int keyCode)` | `InputConstants.KEY_RSHIFT` | Sets the default key code used to open/close the menu and cancel keybind capture. |
| `panelSize(float width, float height)` | `668.0f`, `432.0f` | Sets the default `NightScreen` panel dimensions. |
| `draggableWindow(boolean draggable)` | `true` | Allows dragging the window by its header/chrome. |
| `resizableWindow(boolean resizable)` | `true` | Allows resizing the window via its bottom-right corner grip (`14×14` hitbox at `(panelW - 14, panelH - 14)`). |
| `pauseGame(boolean pause)` | `false` | Controls whether `NightScreen.isPauseScreen()` pauses singleplayer gameplay. |
| `includeSettingsStudio(boolean include)` | `true` | Appends NightLib's built-in `"settings"` category (theme, audio, notifications, profiles). |
| `includeOverview(boolean include)` | `true` | Enables the default `NightClientOverview` dashboard when no custom `dashboard(...)` is provided. |
| `layoutStyle(NightLayoutStyle style)` | `null` | Sets the default layout style passed to `theme.configureDefaultLayout(...)`. |
| `cardStyle(NightCardStyle style)` | `null` | Sets the default card style passed to `theme.configureDefaultLayout(...)`. |
| `allowLayoutSwitch(boolean allow)` | `true` | Enables or disables user switching between layout styles in the UI and Settings Studio. |
| `sidebarBrandTitle(String brandTitle)` | `null` | Overrides the brand title displayed in the sidebar header. |
| `sidebarSubtitle(String subtitle)` | `null` | Overrides the subtitle displayed beneath the sidebar brand title (when `null`, `NightUiConfig` defaults to `"Fabric 26.3"`). |
| `theme(MutableNightTheme theme)` | `null` (`new MutableNightTheme()`) | Supplies a custom `MutableNightTheme` instance. |
| `sounds(StudioSoundSink sounds)` | `null` (`new StudioSoundSink()`) | Supplies a custom `StudioSoundSink` instance. |
| `dashboard(NightDashboardProvider dashboard)` | `null` | Supplies a custom `NightDashboardProvider` (overrides `includeOverview`). |
| `searchPrompts(List<String> prompts)` | `List.of("Search...")` | Sets placeholder prompt list for the search bar (`NightChrome` displays `prompts.get(0)`, falling back to `"Search..."` when empty). |
| `hudElement(NightHudElement element)` | *(empty list)* | Registers a `NightHudElement` (ignores `null`). May be called multiple times. |
| `customizeUiConfig(Consumer<NightUiConfig.Builder> customizer)` | `null` | Runs last on `NightUiConfig.Builder` right before `build()`, letting callers override any low-level `NightUiConfig` option. |
| `catalog(NightCatalog catalog)` | `null` | Uses a pre-built `NightCatalog`. |
| `catalog(Consumer<NightCatalogBuilder> builderConsumer)` | `null` | Lazily creates an internal `NightCatalogBuilder` and passes it to `builderConsumer`. May be called multiple times to accumulate categories. |
| `build()` | — | Builds and returns the `NightApp` without registering it with `NightLib`. |
| `register()` | — | Calls `build()`, registers the app with `NightLib.registerApp(app)`, and returns the `NightApp`. |

{% hint style="warning" %}
If both `catalog(NightCatalog)` and `catalog(Consumer<NightCatalogBuilder>)` are called on the same `NightApp.Builder`, the builder consumer takes precedence (`b.catalogBuilder != null ? b.catalogBuilder.build() : b.catalog`).
{% endhint %}

### Usage Example

```java
import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.NightApp;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.hud.NightHudElement;
import dev.nightlib.theme.NightLayoutStyle;

import java.util.List;

NightApp app = NightApp.builder("my-mod", "My Mod")
    .openKey(InputConstants.KEY_RSHIFT)
    .layoutStyle(NightLayoutStyle.CLIENT)
    .panelSize(700f, 450f)
    .searchPrompts(List.of("Search modules...", "Filter by bind..."))
    .catalog(cat -> cat.category("combat", "Combat", LucideIcon.SWORD, c ->
        c.tab("general", "General", tab ->
            tab.card("auto_sprint", "Auto Sprint", LucideIcon.FEATHER, card ->
                card.subtitle("Keeps sprinting while moving forward").enabled(true)
            )
        )
    ))
    .hudElement(NightHudElement.watermark("my_watermark", () -> "My Mod", LucideIcon.SPARKLES))
    .register();
```

---

## `NightLibClient`

**Package:** `dev.nightlib.client`  
**Declaration:** `public final class NightLibClient implements ClientModInitializer`

The Fabric client entrypoint (`"client": ["dev.nightlib.client.NightLibClient"]` in `fabric.mod.json`). Registers the custom item PiP GUI renderer, client tick handler, HUD rendering dispatch, and raw keyboard/mouse input dispatch invoked by NightLib's mixins (`HudMixin`, `KeyboardHandlerMixin`, `MouseHandlerMixin`).

### Methods

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `onInitializeClient()` | `void` | Registers `BlockIconRenderer.NightItemPipRenderer` via `PictureInPictureRendererRegistry.register(ctx -> new BlockIconRenderer.NightItemPipRenderer())`, calls `BlockIconRenderer.markPipRegistered()`, and registers `ClientTickEvents.END_CLIENT_TICK`. |
| `renderHudOverlays(GuiGraphicsExtractor graphics)` | `static void` | Invoked each HUD frame by `HudMixin` (`Hud.extractRenderState`). Calls `BlockIconRenderer.beginGuiFrame()`, renders `hudManager().renderHud(graphics)` and `notifications().renderHud(graphics)` for every registered `NightApp`, then renders all standalone `NightHudManager`s and `NightNotificationOverlay`s. |
| `onKeyInput(int action, KeyEvent event)` | `static boolean` | Invoked by `KeyboardHandlerMixin`. Returns `false` if `event.key() < 0`. Inspects `mc.gui.screen()`: when a `NightScreen` is active, forwards `InputConstants.PRESS` to `nightScreen.onRawKeyForBind(keyCode, event.modifiers())`. When no screen is open and `action == InputConstants.PRESS`, opens the first `NightApp` whose `defaultOpenKeyCode() == keyCode` and returns `true`. Otherwise, when in a world (`player != null && level != null`) and either no screen is open or `action == InputConstants.RELEASE`, dispatches `handleInGameInput(false, keyCode, action, event.modifiers())` to all app and standalone keybind managers and returns `false`. |
| `onMouseInput(int button, int action, int modifiers)` | `static boolean` | Invoked by `MouseHandlerMixin`. Inspects `mc.gui.screen()`: when a `NightScreen` is active, forwards `InputConstants.PRESS` to `nightScreen.onRawMouseButtonForBind(button)`. Otherwise, when in a world (`player != null && level != null`) and either no screen is open or `action == InputConstants.RELEASE`, dispatches `handleInGameInput(true, button, action, modifiers)` to all app and standalone keybind managers and returns `false`. |

### End-of-Client-Tick Behavior

On every `ClientTickEvents.END_CLIENT_TICK`:

1. Once per session (on the very first tick), checks `FabricLoader.getInstance().isDevelopmentEnvironment() && NightLib.apps().isEmpty()`; if both are true, calls `NightDevShowcase.registerIfNoAppsPresent()`.
2. Calls `NightSessionTracker.tick(client)`.
3. Calls `flushQueuedActions()` on every registered `NightApp`'s `NightKeybindManager` and every standalone `NightKeybindManager`.

---

## `NightDevShowcase`

**Package:** `dev.nightlib.client`  
**Declaration:** `final class NightDevShowcase` *(package-private)*

Built-in interactive demo application automatically registered in Fabric development environments when no other mod has registered a `NightApp` by the first client tick.

### Visibility & Entrypoint

| Signature | Visibility | Behavior |
| :--- | :--- | :--- |
| `registerIfNoAppsPresent()` | package-private `static void` | Exits immediately if `!NightLib.apps().isEmpty()`, if the showcase was already registered, or if JVM system property `nightlib.showcase` is `"false"` (case-insensitive; defaults to `"true"`). Otherwise builds and registers the `"nightlib-showcase"` `NightApp`. |

### Disabling the Dev Showcase

Pass the following JVM flag in your run configuration to suppress the automatic demo app during development when testing without a registered `NightApp`:

```text
-Dnightlib.showcase=false
```

### What the Showcase Registers

* **App ID & Title:** `"nightlib-showcase"` / `"NightLib"` (Right Shift, `NightLayoutStyle.CLIENT`).
* **Categories:** `"showcase_controls"` (`"Mods"` — with tabs `"Controls"`, `"Utility"`, and `"Compact Rows"` using `TabLayoutMode.COMPACT_LIST`) and `"showcase_overlays"` (`"Overlays"` — with tab `"Widgets"`).
* **Demonstrated Features:** `RangeSlider`, `Slider`, `Keybind`, `Select`, `ColorPicker`, `Toggle`, `Text` (normal and password), `Action` (with confirmation), `Separator`, `NightChoice`, `NightIcon.ofItem(...)`, `NightIcon.ofBlock(...)`, `quickControl(...)`, `BindMode.AUTO`, and `openHudEditor()`.
* **HUD Elements:** `nl_watermark` (`NightHudElement.watermark`), `nl_active_list` (`NightHudElement.activeCardsList`), and a custom `nl_coords_pill` subclass (`renderContent(GuiGraphicsExtractor, ...)`) displaying live player coordinates and cardinal direction.
