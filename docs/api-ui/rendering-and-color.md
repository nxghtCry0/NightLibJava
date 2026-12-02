---
description: Complete API reference for NightRender, NightColor, SmoothScroller, and BlockIconRenderer in dev.nightlib.render.
---

# Rendering, Color & Scrolling

Package: `dev.nightlib.render`

All 2D primitives in `dev.nightlib.render` integrate natively with Minecraft 26.3's batched `GuiGraphicsExtractor` / `GuiElementRenderState` pipeline (`net.minecraft.client.renderer.state.gui.GuiElementRenderState`, submitted via `graphics.guiRenderState.addGuiElement(...)` using `RenderPipelines.GUI`, `RenderPipelines.GUI_TEXTURED`, and `RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA` from `com.mojang.renderpearl.api.pipeline.RenderPipeline`), inheriting the current `Matrix3x2f` pose and active scissor stack automatically.

---

## `NightRender`

```java
public final class NightRender
```

Stateless utility class providing math/easing helpers, scissor wrappers, anti-aliased rounded geometry, glass card presets, cursor-reactive dynamic hover meshes, switches, icons, circular player avatars, lines, circles, arcs, triangles, and diamond markers.

### Nested Type: `NightRender.HoverPalette`

```java
public record HoverPalette(int primary, int secondary, int crest) {}
```

Three opaque ARGB colors resolved from a `NightTheme` for dynamic hover lighting (`primary` accent, hue-separated `secondary`, and bright highlight `crest`).

### Animation, Easing & Utility Methods

| Signature | Return Type | Behavior |
| --- | --- | --- |
| `public static float approachExp(float current, float target, float speed, float dt)` | `float` | Frame-rate independent exponential smoothing (`factor = 1 - exp(-speed * clamp(dt, 0, 0.1f))`). Snaps to `target` when `Math.abs(target - next) < 0.0005f`. |
| `public static float easeOutCubic(float t)` | `float` | Clamps `t` to `[0, 1]` and returns `1 - (1 - t)^3`. |
| `public static float easeOutBack(float t, float overshoot)` | `float` | Clamps `t` to `[0, 1]` and applies a cubic back-overshoot easing curve (`c = t - 1; 1 + (overshoot + 1) * c^3 + overshoot * c^2`). |
| `public static void enableScissor(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1)` | `void` | Delegates to `graphics.enableScissor(x0, y0, x1, y1)`. |
| `public static void disableScissor(GuiGraphicsExtractor graphics)` | `void` | Delegates to `graphics.disableScissor()`. |
| `public static float screenPixelSize()` | `float` | Returns `1.0f / Math.max(1, Minecraft.getInstance().getWindow().getGuiScale())` (one physical framebuffer pixel in GUI coordinates). |

### Rounded Quads, Gradients, Borders & Shadows

| Signature | Description |
| --- | --- |
| `public static void drawRoundedRect(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, int color)` | Draws a solid anti-aliased rounded rectangle (`0.45f` AA fringe, 10 segments per corner). |
| `public static void drawRoundedGradient(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, int topColor, int bottomColor)` | Draws a vertical rounded gradient (`topColor` to `bottomColor`). |
| `public static void drawRoundedHorizontalGradient(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, int leftColor, int rightColor)` | Draws a horizontal rounded gradient (`leftColor` to `rightColor`). |
| `public static void drawRoundedQuadGradient(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, int topLeft, int topRight, int bottomLeft, int bottomRight)` | Draws a bilinear 4-corner gradient rounded rectangle (skips if `w <= 0.5f`, `h <= 0.5f`, or all 4 corner alphas are `0`). |
| `public static void drawTopBottomRoundedGradient(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float topRadius, float bottomRadius, int topLeft, int topRight, int bottomLeft, int bottomRight)` | Draws a 4-corner gradient quad with independent top and bottom corner radii (e.g., flat seam between Client tile upper body and bottom strip). |
| `public static void drawRoundedBorder(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, float thickness, int color)` | Draws a uniform-color anti-aliased rounded outline (`0.55f` inner/outer AA feather). |
| `public static void drawRoundedBorder(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, float thickness, int topColor, int bottomColor)` | Draws a vertically interpolated anti-aliased rounded outline. |
| `public static void drawRoundedShadow(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, float spread, int shadowColor)` | Draws a 2-ring feathered drop shadow expanding outward by `spread` (mid-stop at `0.42f * spread` with `0.38f` alpha). |
| `public static void drawHueRainbowBar(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, float alpha)` | Draws a 6-segment horizontal HSV rainbow spectrum bar (`#FF0000` → `#FFFF00` → `#00FF00` → `#00FFFF` → `#0000FF` → `#FF00FF` → `#FF0000`). |
| `public static void drawCheckerboard(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float cellSize, float alpha)` | Draws a dark/light alpha transparency checkerboard (`(32,35,44)` / `(68,74,88)` at `140 * alpha`) clipped to `[x, x+w] × [y, y+h]`. |

### Glass Cards, Dynamic Hover Shaders & UI Widgets

| Signature | Description |
| --- | --- |
| `public static void drawGlassCard(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, int topFill, int bottomFill, int topBorder, int bottomBorder)` | Draws a vertical rounded gradient fill plus a `1.0f` rounded gradient border. |
| `public static void drawThemedGlassCard(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, float baseTopAlpha, float baseBotAlpha, float baseRimTopAlpha, float baseRimBotAlpha, float alpha, float activeTintAmount, float hoverAmount, NightTheme theme)` | Draws a themed frosted-glass card respecting `cardFrostScale()`, `activeGlowScale()`, `borderStyle()` (including `BorderStyle.GLOW` outer shadow), `accentColor()`, and `secondaryAccentColor()`. |
| `public static HoverPalette resolveHoverPalette(NightTheme theme)` | Resolves `primary`, hue-separated `secondary` (auto-shifted `+26°` if RGB channel distance `< 32`), and luminous `crest` modulated by `theme.gradientStrength()`. |
| `public static void drawDynamicHoverFill(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float topRadius, float bottomRadius, float focusX, float focusY, float phase, float hoverAmount, float peakAlpha, float alpha, NightTheme theme)` | Submits an 8-column subdivided aurora/spotlight mesh following normalized cursor `(focusX, focusY)` and animated `phase`. |
| `public static void drawDynamicActiveStrip(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float topRadius, float bottomRadius, int restLeft, int restRight, float focusX, float phase, float hoverAmount, float alpha, NightTheme theme)` | Draws an animated 10-column shimmering active strip (falls back to `drawTopBottomRoundedGradient` when `hoverAmount <= 0.008f`). |
| `public static void drawDynamicHoverBorder(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, float thickness, int baseTopRim, int baseBotRim, float focusX, float focusY, float phase, float hoverAmount, float alpha, NightTheme theme)` | Draws an orbiting twin-arc proximity-lit border around a subdivided rounded perimeter (falls back to `drawRoundedBorder` when `hoverAmount <= 0.008f`). |
| `public static void drawDynamicThemedGlassCard(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, float baseTopAlpha, float baseBotAlpha, float baseRimTopAlpha, float baseRimBotAlpha, float alpha, float activeTintAmount, float hoverAmount, float focusX, float focusY, float phase, NightTheme theme)` | Full themed glass card combining `drawRoundedGradient`, outer hover/glow shadow, `drawDynamicHoverFill`, and `drawDynamicHoverBorder`. |
| `public static void drawIconBadge(GuiGraphicsExtractor graphics, NightIcon icon, float bx, float by, float size, float activeBlend, float alpha, NightTheme theme)` | Draws a rounded tinted square icon frame (`size × size`) with centered item (`0.78 * size`) or monochrome texture icon (`0.54 * size`). |
| `public static void drawSwitch(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float t, float hover, float alpha, NightTheme theme)` | Draws a pill toggle switch interpolated by `t` (`0` = off, `1` = on) with a mid-travel stretching white knob and subtle drop shadow. |

### Icons, Textures, Avatars & Vector Primitives

| Signature | Description |
| --- | --- |
| `public static void drawIcon(GuiGraphicsExtractor graphics, NightIcon icon, float x, float y, float size, int color)` | Draws a `NightIcon`. Routes `icon.isItemIcon()` through `BlockIconRenderer.drawItemStackIcon(...)` (converting `NightColor.alpha(color) / 255f`); otherwise calls `drawTexturedQuad(...)` with `icon.texture()`. |
| `public static void drawTexturedQuad(GuiGraphicsExtractor graphics, Identifier textureId, float x, float y, float w, float h, float u0, float v0, float u1, float v1, int color)` | Draws a tinted textured quad via `RenderPipelines.GUI_TEXTURED`. Supports UV flipping (e.g., `u0 = 1, u1 = 0` to mirror horizontally). |
| `public static void drawCircularPlayerAvatar(GuiGraphicsExtractor graphics, Identifier skinTexture, float cx, float cy, float radius, int tintColor)` | Draws a 28-segment circular skin head (`UV [8/64..16/64, 8/64..16/64]`) followed by the outer hat/helmet overlay (`UV [40/64..48/64, 8/64..16/64]`). |
| `public static void drawLine(GuiGraphicsExtractor graphics, float x0, float y0, float x1, float y1, float thickness, int color0, int color1, float glowAlpha)` | Draws an anti-aliased gradient line whose width scales by `screenPixelSize()`, with optional soft side glow (`glowAlpha > 0.02f`). |
| `public static void drawCircleOutline(GuiGraphicsExtractor graphics, float cx, float cy, float radius, float thickness, int color)` | Draws a 28-segment anti-aliased circular ring centered at `(cx, cy)`. |
| `public static void drawCircleFilled(GuiGraphicsExtractor graphics, float cx, float cy, float radius, int color)` | Draws a 28-segment anti-aliased filled disc centered at `(cx, cy)`. |
| `public static void drawArcRing(GuiGraphicsExtractor graphics, float cx, float cy, float radius, float thickness, float startAngleRad, float sweepAngleRad, int startColor, int endColor)` | Draws an anti-aliased circular arc stroke interpolated from `startColor` to `endColor` (minimum 8 segments). |
| `public static void drawFilledTriangle(GuiGraphicsExtractor graphics, float x0, float y0, float x1, float y1, float x2, float y2, int color)` | Draws a solid filled triangle using a degenerate quad submission. |
| `public static void drawDiamondMarker(GuiGraphicsExtractor graphics, float cx, float cy, float radiusPx, int color)` | Draws a crisp pixel-scaled diamond marker (`r = radiusPx * screenPixelSize()`) with a dark drop-shadow diamond behind it. |

{% hint style="info" %}
`NightRender` also exposes package-private `static void emitQuad(VertexConsumer vc, Matrix3x2fc pose, float ax, float ay, int ac, float bx, float by, int bc, float cx, float cy, int cc, float dx, float dy, int dc)` which automatically corrects 2D winding order using a cross-product test so quads are never back-face culled under arbitrary transforms.
{% endhint %}

### Usage Example

```java
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public void drawHudWidget(GuiGraphicsExtractor graphics, float x, float y, float w, float h, NightTheme theme) {
    float r = 10.0f * theme.cornerRadiusScale();
    NightRender.drawRoundedShadow(graphics, x, y + 1.5f, w, h, r, 8.0f, NightColor.argb(110, 0, 0, 0));
    NightRender.drawThemedGlassCard(graphics, x, y, w, h, r, 36f, 20f, 54f, 22f, 1.0f, 0.35f, 0.0f, theme);
    NightRender.drawIcon(graphics, LucideIcon.COMPASS, x + 8f, y + 8f, 12f, theme.accentColor());
}
```

---

## `NightColor`

```java
public final class NightColor
```

Pure, allocation-minimal ARGB (`0xAARRGGBB`) integer color helper utilities.

### Public Static Methods

| Signature | Return Type | Behavior |
| --- | --- | --- |
| `public static int argb(int a, int r, int g, int b)` | `int` | Clamps each channel to `[0, 255]` and packs `(a << 24) \| (r << 16) \| (g << 8) \| b`. |
| `public static int alpha(int color)` | `int` | Extracts alpha channel `(color >>> 24) & 0xFF`. |
| `public static int red(int color)` | `int` | Extracts red channel `(color >>> 16) & 0xFF`. |
| `public static int green(int color)` | `int` | Extracts green channel `(color >>> 8) & 0xFF`. |
| `public static int blue(int color)` | `int` | Extracts blue channel `color & 0xFF`. |
| `public static int withAlpha(int color, int alpha)` | `int` | Preserves RGB and replaces alpha with `Math.clamp(alpha, 0, 255)`. |
| `public static int multiplyAlpha(int color, float factor)` | `int` | Scales existing alpha by `Math.clamp(factor, 0.0f, 1.0f)` and rounds into `[0, 255]`. |
| `public static int lerp(int c0, int c1, float t)` | `int` | Linearly interpolates A, R, G, and B channels independently with `t` clamped to `[0.0f, 1.0f]`. |
| `public static int hsbToArgb(float hueDeg, float satNorm, float briNorm, int alpha)` | `int` | Converts HSB (`hueDeg` wraps modulo `360°`, `satNorm`/`briNorm` clamped to `[0, 1]`) and `alpha` (`0–255`) into ARGB. |
| `public static float[] argbToHsba(int color)` | `float[]` | Returns a 4-element array `{hueDegrees [0..360], saturation [0..1], brightness [0..1], alpha [0..1]}`. |
| `public static String toHexString(int argb, boolean includeAlpha)` | `String` | Formats uppercase `#AARRGGBB` when `includeAlpha == true`, or `#RRGGBB` when `false` (`Locale.ROOT`). |
| `public static Integer parseHex(String text, boolean allowAlpha)` | `Integer` | Trims optional `#`, `0x`, or `0X` prefix and parses 6-digit `#RRGGBB` (opaque `0xFF`), 8-digit `#AARRGGBB` (only if `allowAlpha == true`), or 3-digit shorthand `#RGB` (each nibble multiplied by `17`). Returns `null` on invalid input. |

### Usage Example

```java
import dev.nightlib.render.NightColor;

int accent = NightColor.hsbToArgb(210.0f, 0.80f, 0.95f, 255);
int translucent = NightColor.multiplyAlpha(accent, 0.45f);
String hex = NightColor.toHexString(accent, false);       // e.g. "#3092F2"
Integer parsed = NightColor.parseHex("#80FF5C8A", true);  // 0x80FF5C8A
```

---

## `SmoothScroller`

```java
public final class SmoothScroller
```

Exponentially smoothed vertical scroll controller with rubber-band overscroll, row accordion stretch, viewport edge fading, and a themed interactive scrollbar.

### Public Methods

| Signature | Return Type | Description |
| --- | --- | --- |
| `public void reset()` | `void` | Zeroes `target`, `current`, `maxScroll`, `overscroll`, `velocity`, `activity`, `trackHover`, and sets `dragging = false`. |
| `public float target()` | `float` | Target scroll offset in local pixels (`[0, maxScroll]`). |
| `public float current()` | `float` | Smoothed current scroll offset (without overscroll). |
| `public float maxScroll()` | `float` | Maximum scrollable distance (`Math.max(0, contentH - viewportH)`). |
| `public float overscroll()` | `float` | Current elastic rubber-band offset (negative at top, positive at bottom; decays back to `0`). |
| `public float velocity()` | `float` | Smoothed scroll velocity in local pixels per second. |
| `public float activity()` | `float` | Scrollbar activity fade level (`0.0f–1.0f`). |
| `public boolean isDragging()` | `boolean` | Whether the scrollbar thumb is currently being dragged. |
| `public void setDragging(boolean dragging)` | `void` | Sets dragging state (dragging increases approach speed from `17.5f` to `30.0f`). |
| `public float trackX()` / `trackY()` / `trackW()` / `trackH()` | `float` | Last drawn scrollbar track geometry (`trackW` is `4.2f` when visible, `0.0f` when hidden). |
| `public void scrollTo(float targetY)` | `void` | Clamps `targetY` to `[0, maxScroll]` and sets `activity = 1.0f`. |
| `public void updateBounds(float newMaxScroll, float viewportH, float contentH)` | `void` | Updates scroll bounds every frame and clamps `target`. |
| `public void onWheel(float deltaPx)` | `void` | Adds `deltaPx` to `target` and feeds excess travel into clamped rubber-band `overscroll` (`±10` when non-scrollable, `±16` at ends). |
| `public boolean hitTestScrollbar(float localX, float localY)` | `boolean` | Returns `true` if `maxScroll > 1.0f`, `trackW > 0.0f`, and `(localX, localY)` is within `±5.0f` X / `±4.0f` Y of the drawn track. |
| `public void dragToLocalY(float localY)` | `void` | Immediately snaps `target` and `current` to the scroll position corresponding to `localY`, clearing `overscroll`. |
| `public void update(float animDt, float dt)` | `void` | Advances `current`, decays `overscroll`, updates `velocity`, and updates `activity` fade. |
| `public float visualOffset()` | `float` | Returns `current + overscroll` (subtract this from item Y coordinates). |
| `public float accordionShift(int index, int totalItems)` | `float` | Returns a subtle per-row offset during overscroll (`index * -overscroll * 0.12f` at top; `-((totalItems - 1 - index) * overscroll * 0.08f)` at bottom). |
| `public float edgeFadeAlpha(float itemTop, float itemH, float viewTop, float viewBottom)` | `float` | Computes a soft cubic fade multiplier in `[0.15f, 1.0f]` across a `13.0f` band at the top and bottom viewport edges. |
| `public float computeThumbHeight()` | `float` | Computes thumb height from `viewportH / contentH` ratio clamped to `[0.14f, 1.0f]`, with a minimum thumb height of `20.0f`. |
| `public void drawScrollbar(GuiGraphicsExtractor, float x, float viewTop, float viewBottom, float lx, float ly, float animDt, float alpha, boolean interactive)` | `void` | Draws the vertical themed scrollbar using `NightThemeContext.current()`. |
| `public void drawScrollbar(GuiGraphicsExtractor, float x, float viewTop, float viewBottom, float lx, float ly, float animDt, float alpha, boolean interactive, NightTheme theme)` | `void` | Draws the `4.2 px`-wide scrollbar track and accent-to-secondary gradient thumb when `maxScroll > 1.0f && alpha > 0.02f`. |

### Usage Example

```java
SmoothScroller scroller = new SmoothScroller();

// Per frame:
scroller.update(animDt, dt);
scroller.updateBounds(Math.max(0f, contentHeight - viewportH), viewportH, contentHeight);
float scrollY = scroller.visualOffset();
// ... render items at y - scrollY inside enableScissor(...) ...
scroller.drawScrollbar(graphics, x + w + 4f, topY, bottomY, mouseX, mouseY, animDt, alpha, true, theme);
```

---

## `BlockIconRenderer`

```java
public final class BlockIconRenderer
```

Renders crisp, arbitrarily-scaled 3D Minecraft block and item icons inside scaled NightLib GUIs using Minecraft 26.3's `GuiItemAtlas` (`net.minecraft.client.gui.render.GuiItemAtlas`) inside a custom Picture-in-Picture renderer (`NightItemPipRenderer`), avoiding blurry or misaligned vanilla `graphics.item(...)` calls when `GuiGraphicsExtractor.pose()` is scaled/translated.

### Public Static Methods

| Signature | Return Type | Description |
| --- | --- | --- |
| `public static void markPipRegistered()` | `void` | Marks `NightItemPipRenderer` as registered with Fabric's `PictureInPictureRendererRegistry` (called automatically by `NightLibClient.onInitializeClient()`). |
| `public static void beginGuiFrame()` | `void` | Increments the internal frame counter (`currentFrameId`) so the shared `GuiItemAtlas` calls `endFrame()` once per GUI frame when the frame ID advances (`lastAtlasFrameId != currentFrameId`). Called at the start of `NightScreen.extractRenderState` and `NightLibClient.renderHudOverlays`. |
| `public static void invalidateAtlas()` | `void` | Closes and releases the shared `GuiItemAtlas` (`sharedAtlas.close()`) and resets `sharedSlotSize = 0` so it rebuilds lazily on the next draw. |
| `public static void drawBlockIcon(GuiGraphicsExtractor graphics, String blockId, int fallbackColor, float x, float y, float size, float alpha)` | `void` | Parses `blockId` (prefixing `"minecraft:"` if no namespace is present; defaults to `minecraft:stone` on parse failure), resolves `BuiltInRegistries.BLOCK`, and delegates to `drawBlockIcon(graphics, block, id, ...)`. |
| `public static void drawBlockIcon(GuiGraphicsExtractor graphics, Block block, Identifier blockId, int fallbackColor, float x, float y, float size, float alpha)` | `void` | Converts `block` to `new ItemStack(block.asItem())` (or `ItemStack.EMPTY` if `Blocks.AIR`/`Items.AIR`) and delegates to `drawItemStackIcon(...)`. |
| `public static void drawItemStackIcon(GuiGraphicsExtractor graphics, ItemStack stack, Identifier resourceId, int fallbackColor, float x, float y, float size, float alpha)` | `void` | Renders `stack` at `(x, y)` with pixel size `size` and opacity `alpha`: submits a `NightItemPipState` via `graphics.guiRenderState.addPicturesInPictureState(...)` when `pipRegistered` is `true`; falls back to scaled `graphics.item(stack, 0, 0)` when PiP is unregistered and `alpha > 0.15f`; or draws a `fallbackColor`-tinted rounded badge with `LucideIcon.CUBOID` when `stack` is null/empty. |

### Nested Public Types

#### `BlockIconRenderer.NightItemPipState`

```java
public record NightItemPipState(
    Matrix3x2fc pose,
    TrackingItemStackRenderState itemState,
    float drawX,
    float drawY,
    float size,
    float alpha,
    int x0,
    int y0,
    int x1,
    int y1,
    ScreenRectangle scissorArea,
    ScreenRectangle bounds
) implements PictureInPictureRenderState
```

* Implements `net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState`.
* `public float scale()` returns `16.0f`.

#### `BlockIconRenderer.NightItemPipRenderer`

```java
public static final class NightItemPipRenderer extends PictureInPictureRenderer<NightItemPipState>
```

| Signature | Return Type | Description |
| --- | --- | --- |
| `public NightItemPipRenderer()` *(default constructor)* | constructor | Registered via `PictureInPictureRendererRegistry.register(ctx -> new BlockIconRenderer.NightItemPipRenderer())`. |
| `public Class<NightItemPipState> getRenderStateClass()` | `Class<NightItemPipState>` | Returns `NightItemPipState.class`. |
| `protected String getTextureLabel()` | `String` | Returns `"nightlib_hires_item"`. |
| `protected void renderToTexture(NightItemPipState state, PoseStack poseStack, SubmitNodeCollector collector)` | `void` | No-op; offscreen rendering is performed in `prepare(...)` through the shared `GuiItemAtlas`. |
| `public void prepare(NightItemPipState state, GuiRenderState guiRenderState, FeatureRenderDispatcher dispatcher, int guiScale)` | `void` | Ensures the shared `GuiItemAtlas` matches `desiredSlot = Math.clamp(Math.max(1, guiScale) * 32, 64, 160)` (sized with `GuiItemAtlas.computeTextureSizeFor(desiredSlot, 96)`) and the current `ResourceManager`, advances the atlas with `sharedAtlas.endFrame()` once per GUI frame, retrieves or lazily prepares a `GuiItemAtlas.SlotView` (`atlas.getOrUpdate(...)` with fallback `atlas.tryPrepareFor(Set.of(id))`), and submits a linear-filtered (`com.mojang.renderpearl.api.textures.FilterMode.LINEAR`) `BlitRenderState` via `guiRenderState.addBlitToCurrentLayer(...)` using `RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA`. |

{% hint style="success" %}
`NightLibClient.onInitializeClient()` registers `NightItemPipRenderer` with `PictureInPictureRendererRegistry` and calls `BlockIconRenderer.markPipRegistered()` automatically. Modders using `NightIcon.ofItem(...)`, `NightIcon.ofBlock(...)`, or `BlockIconRenderer.drawItemStackIcon(...)` get crisp high-resolution 3D item rendering out of the box.
{% endhint %}
