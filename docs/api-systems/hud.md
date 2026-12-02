---
description: Complete API reference for dev.nightlib.hud — NightHudAnchor, NightHudElement, NightHudManager, and NightHudEditorScreen.
---

# HUD System (`dev.nightlib.hud`)

The `dev.nightlib.hud` package provides an anchor-relative, resolution-independent HUD widget system with a built-in full-screen editor (`NightHudEditorScreen`). HUD elements measure their own logical bounds, render in local coordinates `(0, 0)` to `(width, height)` under a scaled pose matrix, and can expose per-widget settings directly inside the editor's right-click inspector popover.

---

## `NightHudAnchor`

```java
package dev.nightlib.hud;

public enum NightHudAnchor
```

A 9-point normalized anchor grid used to keep HUD elements positioned relative to the nearest corner, edge, or screen center when the Minecraft window resizes or GUI scale changes.

### Enum Constants

| Constant | `normX()` | `normY()` | Screen Region |
| :--- | :--- | :--- | :--- |
| `TOP_LEFT` | `0.0f` | `0.0f` | Top-left corner |
| `TOP_CENTER` | `0.5f` | `0.0f` | Top edge, horizontally centered |
| `TOP_RIGHT` | `1.0f` | `0.0f` | Top-right corner |
| `CENTER_LEFT` | `0.0f` | `0.5f` | Left edge, vertically centered |
| `CENTER` | `0.5f` | `0.5f` | Exact screen center |
| `CENTER_RIGHT` | `1.0f` | `0.5f` | Right edge, vertically centered |
| `BOTTOM_LEFT` | `0.0f` | `1.0f` | Bottom-left corner |
| `BOTTOM_CENTER` | `0.5f` | `1.0f` | Bottom edge, horizontally centered |
| `BOTTOM_RIGHT` | `1.0f` | `1.0f` | Bottom-right corner |

### Methods

| Method | Return Type | Description |
| :--- | :--- | :--- |
| `normX()` | `float` | Returns the normalized horizontal anchor factor (`0.0f`, `0.5f`, or `1.0f`). |
| `normY()` | `float` | Returns the normalized vertical anchor factor (`0.0f`, `0.5f`, or `1.0f`). |
| `computeScreenX(float screenW, float elemW, float offsetX)` | `float` | Computes the element's top-left X coordinate as `(screenW - elemW) * normX + offsetX`. |
| `computeScreenY(float screenH, float elemH, float offsetY)` | `float` | Computes the element's top-left Y coordinate as `(screenH - elemH) * normY + offsetY`. |
| `nearestFor(float elemX, float elemY, float elemW, float elemH, float screenW, float screenH)` | `static NightHudAnchor` | Determines the closest anchor for a widget based on its center point `(elemX + elemW * 0.5f, elemY + elemH * 0.5f)` against screen thirds (`< 0.33f` -> `0`, `> 0.67f` -> `2`, otherwise `1`), returning `values()[row * 3 + col]`. |
| `fromName(String name)` | `static NightHudAnchor` | Parses an anchor name case-insensitively (trimmed and uppercased). Returns `TOP_LEFT` if `name` is `null` or unrecognized. |

{% hint style="success" %}
Because `computeScreenX` and `computeScreenY` subtract `elemW` / `elemH` before applying `normX` / `normY`, right-anchored elements (`TOP_RIGHT`, `CENTER_RIGHT`, `BOTTOM_RIGHT`) use **negative** `offsetX` values (for example `-10.0f`) to inset from the right screen edge, and bottom-anchored elements use **negative** `offsetY` values to inset from the bottom edge.
{% endhint %}

---

## `NightHudElement`

```java
package dev.nightlib.hud;

public abstract class NightHudElement
```

Abstract base class for every on-screen HUD widget. Tracks placement (`anchor`, `offsetX`, `offsetY`), transform (`scale`), visibility (`opacity`, `enabled`), immutable default values for `resetPlacement()`, and a list of per-element `NightControl` settings.

### Nested Type: `NightHudElement.CustomRenderer`

```java
@FunctionalInterface
public interface CustomRenderer {
    void render(
        GuiGraphicsExtractor graphics,
        NightTheme theme,
        float width,
        float height,
        float alpha,
        boolean previewInEditor
    );
}
```

Functional rendering callback used by `NightHudElement.custom(...)`.

### Protected Constructors

```java
protected NightHudElement(
    String id,
    String title,
    NightIcon icon,
    NightHudAnchor defaultAnchor,
    float defaultOffsetX,
    float defaultOffsetY,
    boolean defaultEnabled
)

protected NightHudElement(
    String id,
    String title,
    NightIcon icon,
    NightHudAnchor defaultAnchor,
    float defaultOffsetX,
    float defaultOffsetY,
    boolean defaultEnabled,
    float defaultOpacity
)
```

| Parameter | Type | Behavior / Default |
| :--- | :--- | :--- |
| `id` | `String` | Unique persistent identifier. Required (`Objects.requireNonNull`). |
| `title` | `String` | Human-readable label shown in `NightHudEditorScreen` tags and inspector header. Required (`Objects.requireNonNull`). |
| `icon` | `NightIcon` | Widget icon shown in the inspector popover. Defaults to `LucideIcon.LAYERS` if `null`. |
| `defaultAnchor` | `NightHudAnchor` | Initial and reset anchor. Defaults to `NightHudAnchor.TOP_LEFT` if `null`. |
| `defaultOffsetX` | `float` | Initial and reset horizontal offset in GUI pixels relative to `defaultAnchor`. |
| `defaultOffsetY` | `float` | Initial and reset vertical offset in GUI pixels relative to `defaultAnchor`. |
| `defaultEnabled` | `boolean` | Initial and reset visibility toggle state. |
| `defaultOpacity` | `float` | Initial and reset opacity, clamped to `[0.0f, 1.0f]`. Defaults to `1.0f` in the 7-argument constructor. |

Initial `scale` is always `1.0f`.

### Accessors, Mutators & Placement Methods

| Method | Return Type | Notes |
| :--- | :--- | :--- |
| `id()` | `final String` | Returns the element's unique ID. |
| `title()` | `final String` | Returns the element's display title. |
| `icon()` | `final NightIcon` | Returns the element's icon. |
| `anchor()` | `final NightHudAnchor` | Returns the current screen anchor. |
| `setAnchor(NightHudAnchor anchor)` | `final void` | Sets the anchor (`null` falls back to `NightHudAnchor.TOP_LEFT`). |
| `offsetX()` | `final float` | Returns the current horizontal anchor offset. |
| `setOffsetX(float offsetX)` | `final void` | Sets the horizontal anchor offset. |
| `offsetY()` | `final float` | Returns the current vertical anchor offset. |
| `setOffsetY(float offsetY)` | `final void` | Sets the vertical anchor offset. |
| `scale()` | `final float` | Returns the current scale multiplier (`0.5f` to `2.0f`, default `1.0f`). |
| `setScale(float scale)` | `final void` | Sets the scale multiplier, clamped to `[0.5f, 2.0f]`. |
| `opacity()` | `final float` | Returns the current opacity (`0.0f` to `1.0f`). |
| `setOpacity(float opacity)` | `final void` | Sets the opacity, clamped to `[0.0f, 1.0f]`. |
| `isEnabled()` | `final boolean` | Returns whether the element is enabled for HUD rendering. |
| `setEnabled(boolean enabled)` | `final void` | Enables or disables HUD rendering for this element. |
| `settings()` | `final List<NightControl>` | Returns an unmodifiable view of this element's registered settings. |
| `resetPlacement()` | `final void` | Restores `anchor`, `offsetX`, `offsetY`, `opacity`, and `enabled` to constructor defaults, and sets `scale` to `1.0f`. |

### Per-Element Settings Helpers

Settings added to a `NightHudElement` are automatically captured and restored by `NightStatePersistence` (into the snapshot's control maps by control ID) and rendered in the `NightHudEditorScreen` right-click inspector popover.

| Method | Return Type | Description |
| :--- | :--- | :--- |
| `addSetting(C control)` | `final <C extends NightControl> C` | Appends a non-null `NightControl` to `settings()` and returns it. |
| `toggleSetting(String id, String label, boolean defaultVal, Consumer<Boolean> onChanged)` | `final NightControl.Toggle` | Creates and registers a `NightControl.Toggle` with empty description and `LucideIcon.SLIDERS_HORIZONTAL`. |
| `sliderSetting(String id, String label, float defaultVal, float min, float max, float step, String suffix, int decimals, Consumer<Float> onChanged)` | `final NightControl.Slider` | Creates and registers a `NightControl.Slider` with empty description and `LucideIcon.SLIDERS_HORIZONTAL`. |
| `selectSetting(String id, String label, List<String> options, int defaultIdx, Consumer<Integer> onChanged)` | `final NightControl.Select` | Creates and registers a `NightControl.Select` with empty description and `LucideIcon.LAYERS`. |

{% hint style="warning" %}
`NightHudEditorScreen`'s inspector popover interactively renders visible `NightControl.Toggle`, `NightControl.Slider`, and `NightControl.Select` controls. Other `NightControl` subtypes added via `addSetting(...)` are still persisted by `NightStatePersistence`, but are skipped in the editor popover UI. Always assign unique control IDs across your catalog and HUD elements so persistence keys never collide.
{% endhint %}

### Abstract Methods

| Method | Return Type | Description |
| :--- | :--- | :--- |
| `measureWidth(NightTheme theme, boolean previewInEditor)` | `float` | Returns the unscaled logical width of the widget in GUI pixels. Elements returning `<= 0.5f` are skipped during live HUD rendering; in `NightHudEditorScreen`, the minimum preview box width is floored at `48.0f`. |
| `measureHeight(NightTheme theme, boolean previewInEditor)` | `float` | Returns the unscaled logical height of the widget in GUI pixels. Elements returning `<= 0.5f` are skipped during live HUD rendering; in `NightHudEditorScreen`, the minimum preview box height is floored at `18.0f`. |
| `renderContent(GuiGraphicsExtractor graphics, NightTheme theme, float width, float height, float alpha, boolean previewInEditor)` | `void` | Draws the widget in local coordinates `(0, 0)` to `(width, height)`. `NightHudManager` and `NightHudEditorScreen` already push the pose matrix, translate to screen position, and apply `scale()`. Multiply all drawn alpha values by `alpha`. |

### Built-In Static Factories

| Factory Method | Defaults & Built-In Behavior |
| :--- | :--- |
| `static NightHudElement custom(String id, String title, NightIcon icon, NightHudAnchor anchor, float offsetX, float offsetY, float width, float height, CustomRenderer renderer)` | Fixed-size element (`width` × `height`, `defaultEnabled = true`, `defaultOpacity = 1.0f`) delegating rendering to `renderer`. |
| `static NightHudElement watermark(String id, Supplier<String> brandText, NightIcon brandIcon)` | Title `"Watermark"`, anchor `TOP_LEFT`, offset `(10.0f, 10.0f)`, `defaultEnabled = true`, height `20.0f`. Adds two toggle settings: `id + "_show_fps"` (`"Show FPS"`, default `true`) and `id + "_show_bg"` (`"Background"`, default `true`). Falls back to `"NightLib"` if `brandText.get()` is null or blank, and appends `"  •  <fps> FPS"` when FPS display is on. |
| `static NightHudElement activeCardsList(String id, NightCatalog catalog)` | Title `"Enabled Cards"`, icon `LucideIcon.LAYERS`, anchor `TOP_RIGHT`, offset `(-10.0f, 10.0f)`, `defaultEnabled = false`. Adds one toggle setting: `id + "_show_bg"` (`"Background"`, default `true`). Renders all toggleable, enabled cards from `catalog.allCards()` sorted descending by title width (`5.4f` semibold). When empty during `previewInEditor == true`, displays placeholder rows `"Auto Sprint"` and `"Fullbright"`. Automatically right-aligns pills when `anchor().normX() >= 0.5f` and left-aligns otherwise. |

---

## `NightHudManager`

```java
package dev.nightlib.hud;

public final class NightHudManager
```

Stores registered `NightHudElement` instances in insertion order (`LinkedHashMap`), resolves the active `NightTheme`, and renders all visible elements during the HUD pass.

### Constructors

| Constructor | Description |
| :--- | :--- |
| `public NightHudManager()` | Creates a manager using `NightThemeContext::current` as its theme supplier. |
| `public NightHudManager(Supplier<NightTheme> themeSupplier)` | Creates a manager with a custom theme supplier (`null` falls back to `NightThemeContext::current`). |

### Methods

| Method | Return Type | Description |
| :--- | :--- | :--- |
| `setThemeSupplier(Supplier<NightTheme> themeSupplier)` | `void` | Updates the theme supplier used during rendering and by `NightHudEditorScreen` (ignored if `null`). |
| `theme()` | `NightTheme` | Returns the current `NightTheme` from the theme supplier. |
| `isMasterEnabled()` | `boolean` | Returns the master HUD visibility flag (`volatile`, defaults to `true`). |
| `setMasterEnabled(boolean masterEnabled)` | `void` | Enables or disables rendering for all elements managed by this instance. |
| `register(NightHudElement element)` | `NightHudManager` | Registers `element` keyed by `element.id()` (overwriting any previous element with the same ID; ignores `null`). Returns `this` for chaining. |
| `find(String id)` | `NightHudElement` | Looks up a registered element by ID, or returns `null` if not found. |
| `elements()` | `Collection<NightHudElement>` | Returns an unmodifiable collection of all registered elements in insertion order. |
| `isEmpty()` | `boolean` | Returns `true` if no elements are registered. |
| `resetAllPlacements()` | `void` | Invokes `resetPlacement()` on every registered element. |
| `renderHud(GuiGraphicsExtractor graphics)` | `void` | Renders all active HUD elements onto the screen. Called automatically by `HudMixin` via `NightLibClient.renderHudOverlays(graphics)` for apps and standalone managers registered on `NightLib`. |

### `renderHud` Behavior Details

1. Exits immediately if `!masterEnabled`, `elements.isEmpty()`, `Minecraft.getInstance().gui.screen() instanceof NightHudEditorScreen`, or GUI scaled dimensions are `<= 0`.
2. For each element in registration order:
   - Skips if `!elem.isEnabled()` or `elem.opacity() <= 0.01f`.
   - Calls `measureWidth(theme, false)` and `measureHeight(theme, false)`; skips if either is `<= 0.5f`.
   - Computes scaled size (`baseW * scale`, `baseH * scale`) and clamps the anchored screen coordinates to `[2.0f, Math.max(2.0f, guiSize - scaledSize - 2.0f)]`.
   - Pushes `graphics.pose()`, translates to `(sx, sy)`, scales by `(scale, scale)`, invokes `elem.renderContent(graphics, theme, baseW, baseH, alpha, false)`, and pops the pose matrix in a `finally` block.

---

## `NightHudEditorScreen`

```java
package dev.nightlib.hud;

public final class NightHudEditorScreen extends Screen
```

Interactive full-screen HUD layout editor extending Minecraft's `Screen`. Displays every registered element (including currently hidden or zero-opacity widgets as translucent previews) over a configurable alignment grid with magnetic snapping, drag repositioning, scroll-to-scale, and a floating inspector popover.

### Constructor

```java
public NightHudEditorScreen(
    NightHudManager hudManager,
    Screen parentScreen,
    NightSoundSink sounds,
    Runnable onSave
)
```

| Parameter | Type | Description |
| :--- | :--- | :--- |
| `hudManager` | `NightHudManager` | The HUD manager whose elements are edited. |
| `parentScreen` | `Screen` | Screen restored when the editor closes (`minecraft.gui.setScreen(parentScreen)`). May be `null` to return directly to gameplay. |
| `sounds` | `NightSoundSink` | Sound sink for click, tab, toggle, slider scrub, and notify feedback. Defaults to `NightSoundSink.SILENT` if `null`. |
| `onSave` | `Runnable` | Optional callback invoked whenever edits commit (on mouse release, scroll resize, inspector toggle/select/center/reset, global reset, and `onClose()`). May be `null`. |

### Public Methods (Overrides of `Screen`)

| Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `isPauseScreen()` | `boolean` | Always returns `false` so live world/HUD previews keep ticking behind the editor. |
| `onClose()` | `void` | Runs `onSave` (if non-null) and switches Minecraft's active screen to `parentScreen`. |
| `extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a)` | `void` | Draws a dark translucent overlay (`NightColor.argb(108, 9, 11, 16)`) over the full screen. |
| `extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a)` | `void` | Calls `BlockIconRenderer.beginGuiFrame()`, draws the alignment grid, active snap guide lines, all HUD elements (with minimum `48f × 18f` preview bounds, borders, and status pill labels), the bottom toolbar, and the inspector popover if open. |
| `mouseClicked(MouseButtonEvent event, boolean doubleClick)` | `boolean` | Handles popover clicks, bottom toolbar buttons (`Done`, `Grid`, `Snap`, `Reset`), left-click widget drag start, and right-click inspector open/close. |
| `mouseDragged(MouseButtonEvent event, double dragX, double dragY)` | `boolean` | Updates active inspector sliders or moves the dragged widget with magnetic snapping and live anchor recalculation. |
| `mouseReleased(MouseButtonEvent event)` | `boolean` | Finishes slider or widget drag, clears snap guidelines, and invokes `onSave`. |
| `mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)` | `boolean` | Adjusts hovered inspector sliders (`±0.05f` for Opacity/Size, `stepBy(dir)` for custom sliders) or resizes the hovered widget (`±0.05f * scrollY`). |
| `keyPressed(KeyEvent event)` | `boolean` | Pressing `Escape` first closes the open inspector popover; pressing `Escape` again invokes `onClose()`. |

### Editor Controls & Snapping Rules

- **Left-click + drag widget**: Moves the element, recalculates its nearest `NightHudAnchor` via `NightHudAnchor.nearestFor(...)`, and updates `offsetX`/`offsetY`.
- **Magnetic snapping (`Snap: On`)**: Active by default (persisted statically for the game session). Hold **Shift** while dragging to temporarily disable snapping. Snaps left/center/right (and top/center/bottom) edges within `5.0f` GUI pixels to:
  - `10.0f` screen margins (`10f` and `width - 10f` / `height - 10f`)
  - Screen center (`width * 0.5f`, `height * 0.5f`)
  - Rule-of-thirds lines when Grid mode is `Thirds`
  - Edges and centers of all other HUD elements
  - In `Fine` grid mode (when no primary guide matches), snaps top-left position to an `8.0f` grid step centered on screen within `3.2f` pixels.
- **Right-click widget**: Opens the `196px`-wide floating inspector popover with:
  - `Visible` toggle (re-enabling when `opacity <= 0.02f` resets opacity to `1.0f`)
  - `Opacity` slider (`0%`–`100%` in `5%` increments; dragging above `0.01f` auto-enables the widget)
  - `Size` slider (`50%`–`200%` in `5%` increments)
  - Visible custom `NightControl.Toggle`, `NightControl.Slider`, and `NightControl.Select` settings (left-click cycles `Select` forward, right-click cycles backward)
  - Quick actions: `Centre X`, `Centre Y`, and per-element `Reset`
- **Bottom toolbar**: `Done`, `Grid: Fine | Thirds | Off` (saved statically for the session), `Snap: On | Off`, and global `Reset` (`hudManager.resetAllPlacements()`).

---

## Usage Example

```java
import dev.nightlib.NightApp;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.hud.NightHudAnchor;
import dev.nightlib.hud.NightHudElement;
import dev.nightlib.hud.NightHudEditorScreen;
import dev.nightlib.hud.NightHudManager;
import dev.nightlib.model.NightControl;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

// 1. Subclass NightHudElement for a dynamic widget with inspector settings
public final class FpsHudElement extends NightHudElement {
    private final NightControl.Toggle showBackground =
        toggleSetting("my_fps_bg", "Background", true, null);

    public FpsHudElement() {
        super("my_fps_hud", "FPS Counter", LucideIcon.GAUGE, NightHudAnchor.TOP_LEFT, 10.0f, 36.0f, true);
    }

    private String label() {
        Minecraft mc = Minecraft.getInstance();
        int fps = mc != null ? mc.getFps() : 0;
        return fps + " FPS";
    }

    @Override
    public float measureWidth(NightTheme theme, boolean previewInEditor) {
        return SatoshiFont.width(label(), 5.5f, SatoshiWeight.SEMIBOLD) + 14.0f;
    }

    @Override
    public float measureHeight(NightTheme theme, boolean previewInEditor) {
        return 18.0f;
    }

    @Override
    public void renderContent(
        GuiGraphicsExtractor graphics, NightTheme theme, float width, float height, float alpha, boolean previewInEditor
    ) {
        if (showBackground.get()) {
            float radius = Math.min(height * 0.5f, 8.0f * theme.cornerRadiusScale());
            NightRender.drawGlassCard(
                graphics, 0f, 0f, width, height, radius,
                theme.windowTopColor(Math.round(225f * alpha)),
                theme.windowBottomColor(Math.round(238f * alpha)),
                NightColor.multiplyAlpha(theme.accentColor(), 0.6f * alpha),
                NightColor.argb(Math.round(24f * alpha), 255, 255, 255)
            );
        }
        SatoshiFont.drawCentered(
            graphics, label(), width * 0.5f, (height - 5.5f) * 0.5f, 5.5f,
            TextGradient.pearl(alpha, theme.accentColor(), 0.28f, theme),
            SatoshiWeight.SEMIBOLD
        );
    }
}

// 2. Register on a NightApp (or register a standalone NightHudManager on NightLib)
NightHudElement fpsWidget = new FpsHudElement();
NightHudElement badgeWidget = NightHudElement.custom(
    "my_badge", "Status Dot", LucideIcon.SPARKLES,
    NightHudAnchor.TOP_RIGHT, -10.0f, 10.0f, 48.0f, 16.0f,
    (graphics, theme, w, h, alpha, preview) -> NightRender.drawRoundedRect(
        graphics, 0f, 0f, w, h, 6f, NightColor.multiplyAlpha(theme.accentColor(), 0.85f * alpha)
    )
);

// 3. Open the HUD editor directly from any client screen or action
void openEditor(NightApp app) {
    app.openHudEditor(); // Or manually:
    // Minecraft mc = Minecraft.getInstance();
    // mc.gui.setScreen(new NightHudEditorScreen(app.hudManager(), mc.gui.screen(), app.sounds(), app.configStore()::save));
}
```
