---
description: Complete API reference for SatoshiFont, SatoshiWeight, TextGradient, and the bundled Satoshi font atlas and metrics format in dev.nightlib.render.
---

# Typography & Satoshi Font

Package: `dev.nightlib.render`

NightLib renders UI copy using a bundled high-resolution bitmap atlas of the **Satoshi** geometric sans-serif typeface in two weights (`MEDIUM` and `SEMIBOLD`), paired with four-corner `TextGradient` shading and seamless fallback to Minecraft's vanilla `Font` for characters outside the atlas.

---

## `SatoshiFont`

```java
public final class SatoshiFont
```

Static font measurement, layout, and rendering engine backed by a lazy-loaded, thread-safe metrics cache (`cachedWeights`).

### Nested Public Type: `SatoshiFont.PlacedGlyph`

```java
public record PlacedGlyph(
    float x0, float y0, float x1, float y1,
    float u0, float v0, float u1, float v1,
    int cTopLeft, int cBotLeft, int cBotRight, int cTopRight
) {}
```

Represents a single positioned, UV-mapped, and 4-corner-colored glyph quad submitted in a batched `SatoshiTextRunState` (`net.minecraft.client.renderer.state.gui.GuiElementRenderState`, `RenderPipelines.GUI_TEXTURED` via `com.mojang.renderpearl.api.pipeline.RenderPipeline`, submitted through `graphics.guiRenderState.addGuiElement(...)`).

### Public Static Methods

| Signature | Return Type | Behavior |
| --- | --- | --- |
| `public static void reloadMetrics()` | `void` | Immediately reloads glyph metrics and kerning tables from `NightAssets.fontMetricsClasspath()` into the static cache. Call after changing paths via `NightAssets.setNamespace(...)` or `NightAssets.setFontPaths(...)`. |
| `public static float width(String text, float sizePx)` | `float` | Overload delegating to `width(text, sizePx, SatoshiWeight.MEDIUM)`. |
| `public static float width(String text, float sizePx, SatoshiWeight weight)` | `float` | Measures total advance width in local pixels including kerning pairs. Returns `0.0f` for null/empty text or `sizePx <= 0.0f`; falls back to `text.length() * sizePx * 0.55f` if metrics failed to load; falls back per missing glyph to `vanillaFont.width(ch) * (sizePx / 8.0f)` (or `0.62f * sizePx` when `Minecraft.getInstance()` is unavailable). |
| `public static String ellipsize(String text, float maxWidthPx, float sizePx, SatoshiWeight weight)` | `String` | Returns `""` for null/empty text; returns `text` unchanged if it fits within `maxWidthPx`; otherwise trims trailing characters until `substring + "..."` fits, stripping trailing whitespace before appending `"..."`. |
| `public static String trimTailToWidth(String text, float maxWidthPx, float sizePx, SatoshiWeight weight)` | `String` | Preserves the **trailing** (rightmost) characters that fit within `maxWidthPx` (used by search boxes and `NightControl.Text` inputs so the live typing caret remains visible). |
| `public static List<String> wrapLines(String text, float maxWidthPx, float sizePx, SatoshiWeight weight)` | `List<String>` | Splits `text.trim()` on whitespace (`\\s+`) and greedily wraps words onto lines that fit within `maxWidthPx`. Returns `List.of()` for null/blank text. |
| `public static void draw(GuiGraphicsExtractor graphics, String text, float x, float y, float sizePx, TextGradient gradient, SatoshiWeight weight)` | `void` | Renders left-aligned text at `(x, y)` with em-height `sizePx`. Skips drawing when `text` is null/empty, `sizePx <= 0.5f`, or the maximum alpha across all four gradient corners is `< 3`. Samples `gradient.sample(hx, vy)` per glyph corner across `[0, totalW] × [0, sizePx]` and batches all atlas glyphs into a single `GuiElementRenderState` via `graphics.guiRenderState.addGuiElement(...)`. Characters absent from the atlas automatically draw via `graphics.text(vanillaFont, ...)` scaled by `sizePx / 8.0f`. |
| `public static void drawCentered(GuiGraphicsExtractor graphics, String text, float centerX, float y, float sizePx, TextGradient gradient, SatoshiWeight weight)` | `void` | Draws text horizontally centered around `centerX` (`x = centerX - width(...) * 0.5f`). |
| `public static void drawRight(GuiGraphicsExtractor graphics, String text, float rightX, float y, float sizePx, TextGradient gradient, SatoshiWeight weight)` | `void` | Draws text right-aligned to `rightX` (`x = rightX - width(...)`). |

### Usage Example

```java
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public void drawTitle(GuiGraphicsExtractor graphics, float x, float y, float maxWidth, NightTheme theme) {
    String label = SatoshiFont.ellipsize("NightLib Typography Demo", maxWidth, 7.2f, SatoshiWeight.SEMIBOLD);
    SatoshiFont.draw(
        graphics,
        label,
        x,
        y,
        7.2f,
        TextGradient.pearl(1.0f, theme.accentColor(), 0.28f, theme),
        SatoshiWeight.SEMIBOLD
    );
}
```

---

## `SatoshiWeight`

```java
public enum SatoshiWeight
```

Defines the font weights stored inside `satoshi_metrics.json`.

### Enum Constants

| Ordinal | Constant | `key()` | Typical Usage |
| --- | --- | --- | --- |
| `0` | `MEDIUM` | `"medium"` | Body copy, subtitles, descriptions, tooltips, inactive tabs, search input. |
| `1` | `SEMIBOLD` | `"semibold"` | Window/card/modal titles, active tabs, values, badges, buttons, section headers. |

### Methods

| Signature | Return Type | Description |
| --- | --- | --- |
| `public String key()` | `String` | Returns the lowercase JSON object key under `"weights"` in `satoshi_metrics.json`. |

---

## `TextGradient`

```java
public record TextGradient(int topLeft, int topRight, int bottomLeft, int bottomRight)
```

Immutable 4-corner ARGB gradient sampled bilinearly across each glyph quad in `SatoshiFont.draw(...)`.

### Instance & Static Methods

| Signature | Return Type | Behavior |
| --- | --- | --- |
| `public static TextGradient solid(int color)` | `TextGradient` | Creates a uniform-color gradient with all four corners equal to `color`. |
| `public TextGradient withOpacity(float multiplier)` | `TextGradient` | Returns a copy with all four corner alphas scaled by `Math.clamp(multiplier, 0.0f, 1.0f)`. |
| `public int sample(float hx, float vy)` | `int` | Bilinearly interpolates `top = lerp(topLeft, topRight, hx)`, `bot = lerp(bottomLeft, bottomRight, hx)`, and `lerp(top, bot, vy)` with `hx`/`vy` clamped to `[0, 1]`. |
| `public static TextGradient lerp(TextGradient a, TextGradient b, float t)` | `TextGradient` | Interpolates all four corners between `a` and `b` (`t` clamped to `[0, 1]`). |
| `public static TextGradient pearl(float alpha, int accentColor, float accentMix)` | `TextGradient` | Overload delegating to `pearl(alpha, accentColor, accentMix, NightThemeContext.current())`. |
| `public static TextGradient pearl(float alpha, int accentColor, float accentMix, NightTheme theme)` | `TextGradient` | Primary heading gradient adapted to `theme.fontGradientStyle()` (`AURORA`, `CHAMPAGNE`, `PLATINUM`, `MONOCHROME`, or `PEARL`) and `theme.gradientStrength()`, scaled by `alpha`. |
| `public static TextGradient silver(float alpha, NightTheme theme)` | `TextGradient` | Secondary crisp light text gradient (`#F8FAFC`→`#CBD5E1` default; adapts for `AURORA`, `CHAMPAGNE`, `MONOCHROME`), scaled by `alpha`. |
| `public static TextGradient mist(float alpha, NightTheme theme)` | `TextGradient` | Muted description/caption text gradient (`#DFE5EE`→`#8F9CB0` default; adapts for `AURORA`, `CHAMPAGNE`, `MONOCHROME`), scaled by `alpha`. |
| `public static TextGradient accent(float alpha, int accentColor, NightTheme theme)` | `TextGradient` | High-emphasis accent gradient blending `#FFFFFF` (top-left) through `accentColor` (top-right / bottom-left) to `theme.secondaryAccentColor()` (bottom-right), clamping effective strength to `[0.35f, 1.50f]`. |

---

## Bundled Font Atlas & Metrics Asset Specification

`SatoshiFont` loads its texture and JSON metrics via `NightAssets`:

| Asset | Default Resource Path | Details |
| --- | --- | --- |
| Atlas Texture | `assets/nightlib/textures/gui/font/satoshi_atlas.png` | `1024 × 512` PNG containing both `medium` and `semibold` glyph sheets. |
| Atlas Metadata | `assets/nightlib/textures/gui/font/satoshi_atlas.png.mcmeta` | `{"texture": {"blur": true, "clamp": true}}` — enables bilinear filtering and edge clamping for crisp sub-pixel scaling. |
| Metrics JSON | `assets/nightlib/gui_data/satoshi_metrics.json` | Loaded from classpath via `SatoshiFont.class.getResourceAsStream(NightAssets.fontMetricsClasspath())`. |

### Metrics JSON Schema (`satoshi_metrics.json`)

* Top-level fields: `"atlasWidth"` (`1024`), `"atlasHeight"` (`512`), and `"weights"`.
* Each weight key (`"medium"`, `"semibold"`) contains:
  * `"lineHeight"`: `1.7238` (em-normalized).
  * `"glyphs"`: Map of decimal Unicode codepoint strings to glyph records. Both bundled weights contain **99 glyphs**:
    * Printable ASCII `32`–`126` (95 glyphs; codepoint `32` space is marked `"empty": true` with `"adv": 0.37143`).
    * 4 non-ASCII typography symbols: `176` (`°`), `215` (`×`), `8226` (`•`), and `8230` (`…`).
    * Non-empty glyph fields: `"adv"` (advance), `"x"` (`xOff`), `"y"` (`yOff`), `"w"`, `"h"` (all em-normalized and multiplied by `sizePx`), plus normalized atlas UVs `"u0"`, `"v0"`, `"u1"`, `"v1"`.
  * `"kerning"`: Optional map of `"<leftCodepoint>:<rightCodepoint>"` string keys to em-normalized float offsets (packed internally into `long` keys; empty `{}` in the default bundled metrics, ready for custom font packs).

{% hint style="success" %}
To replace Satoshi with your own bitmap font atlas, bundle your PNG + `.png.mcmeta` + metrics JSON under your mod namespace, call `NightAssets.setFontPaths(atlasPath, metricsPath)` (or `NightAssets.setNamespace(...)`), and invoke `SatoshiFont.reloadMetrics()`.
{% endhint %}
