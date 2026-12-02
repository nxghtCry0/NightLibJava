---
description: Draw custom glass UIs, Satoshi text, gradients, smooth scrollers, high-resolution block/item icons, Lucide icons, and profiled UI sounds with NightLib's render, asset, and audio APIs.
---

# Rendering, Assets & Audio

When writing custom `NightHudElement` widgets, `NightSection`s, `NightModal`s, or `NightControl.Custom` renderers, NightLib gives you the exact same GPU-backed vector renderer, typography engine, icon library, and sound system used internally by `NightScreen`.

---

## 2D Rendering (`NightRender` & `NightColor`)

All `NightRender` methods submit custom `GuiElementRenderState` (`net.minecraft.client.renderer.state.gui.GuiElementRenderState`) geometry into Minecraft's `GuiGraphicsExtractor` render queue via `guiRenderState.addGuiElement(...)`, respecting the current 2D `pose()` matrix and `scissorStack`.

### Animation & Scissor Helpers
```java
// Frame-rate independent exponential smoothing (clamps dt <= 0.1s)
hoverAnim = NightRender.approachExp(hoverAnim, isHovered ? 1.0f : 0.0f, 16.0f, animDt);

// Easing functions
float smooth = NightRender.easeOutCubic(t);
float spring = NightRender.easeOutBack(t, 0.90f);

// Scissor clipping & 1-physical-pixel size
NightRender.enableScissor(graphics, x0, y0, x1, y1);
float onePx = NightRender.screenPixelSize();
NightRender.disableScissor(graphics);
```

### Rounded Surfaces, Borders, Shadows, & Glass Cards
- `drawRoundedRect(graphics, x, y, w, h, radius, color)` — Solid anti-aliased rounded rectangle.
- `drawRoundedGradient(graphics, x, y, w, h, radius, topColor, bottomColor)` — Vertical rounded gradient.
- `drawRoundedHorizontalGradient(graphics, x, y, w, h, radius, leftColor, rightColor)` — Horizontal rounded gradient.
- `drawRoundedQuadGradient(graphics, x, y, w, h, radius, topLeft, topRight, bottomLeft, bottomRight)` — 4-corner bilinear rounded gradient.
- `drawTopBottomRoundedGradient(graphics, x, y, w, h, topRadius, bottomRadius, topLeft, topRight, bottomLeft, bottomRight)` — Selective top/bottom corner radii (used for Client tile upper/lower halves and grouped setting rows).
- `drawRoundedBorder(graphics, x, y, w, h, radius, thickness, color)` / `(..., topColor, bottomColor)` — Smooth rounded stroke.
- `drawRoundedShadow(graphics, x, y, w, h, radius, spread, shadowColor)` — Soft diffused drop shadow.
- `drawGlassCard(graphics, x, y, w, h, radius, topFill, bottomFill, topBorder, bottomBorder)` — Gradient fill + `1px` gradient rim.
- `drawThemedGlassCard(graphics, x, y, w, h, radius, baseTopAlpha, baseBotAlpha, baseRimTopAlpha, baseRimBotAlpha, alpha, activeTintAmount, hoverAmount, theme)` — Automatically respects `cardFrostScale()`, `activeGlowScale()`, and `BorderStyle` (including `GLOW` outer shadows).
- **Dynamic Pointer-Reactive Surfaces:**
  - `resolveHoverPalette(theme)` -> `NightRender.HoverPalette(primary, secondary, crest)`
  - `drawDynamicHoverFill(...)`, `drawDynamicActiveStrip(...)`, `drawDynamicHoverBorder(...)`, and `drawDynamicThemedGlassCard(...)` — Follow normalized cursor focus `(focusX, focusY)` and animated `phase`.
- **Utility Widgets & Primitives:**
  - `drawIconBadge(...)`, `drawSwitch(...)`, `drawIcon(...)`, `drawTexturedQuad(...)`, `drawCircularPlayerAvatar(graphics, skinTexture, cx, cy, radius, tintColor)`
  - `drawHueRainbowBar(...)`, `drawCheckerboard(...)`
  - `drawLine(graphics, x0, y0, x1, y1, thickness, color0, color1, glowAlpha)`
  - `drawCircleOutline(...)`, `drawCircleFilled(...)`, `drawArcRing(...)`, `drawFilledTriangle(...)`, `drawDiamondMarker(...)`

### Color Math (`NightColor`)
```java
int c = NightColor.argb(220, 59, 130, 246);
int faded = NightColor.multiplyAlpha(c, 0.5f);
int opaque = NightColor.withAlpha(c, 255);
int blended = NightColor.lerp(0xFF3B82F6, 0xFF2ED89A, 0.4f);

// HSB <-> ARGB conversion
int fromHsb = NightColor.hsbToArgb(217f, 0.76f, 0.96f, 255);
float[] hsba = NightColor.argbToHsba(fromHsb); // [hueDeg, sat0..1, bri0..1, alpha0..1]

// Hex formatting & parsing (#RGB, #RRGGBB, #AARRGGBB, optional # or 0x prefix)
String hex = NightColor.toHexString(c, true);           // "#DC3B82F6"
Integer parsed = NightColor.parseHex("#3B82F6", false); // 0xFF3B82F6 (or null if invalid)
```

---

## Satoshi Typography (`SatoshiFont`, `SatoshiWeight`, `TextGradient`)

NightLib bundles a high-resolution **Satoshi** bitmap atlas (`assets/nightlib/textures/gui/font/satoshi_atlas.png`) with kerning and glyph metrics (`assets/nightlib/gui_data/satoshi_metrics.json`) in two weights: `SatoshiWeight.MEDIUM` and `SatoshiWeight.SEMIBOLD`. Characters outside the atlas fall back transparently to Minecraft's vanilla `Font` scaled proportionally.

```java
// Measurement & truncation helpers
float w = SatoshiFont.width("Hello NightLib", 6.0f, SatoshiWeight.SEMIBOLD);
String clipped = SatoshiFont.ellipsize("Very long module description", 110f, 5.0f, SatoshiWeight.MEDIUM);
String tail = SatoshiFont.trimTailToWidth("typed_input_text", 90f, 5.0f, SatoshiWeight.MEDIUM);
List<String> lines = SatoshiFont.wrapLines("Word wrapped paragraph text", 140f, 4.8f, SatoshiWeight.MEDIUM);

// Drawing (left, centered, or right aligned)
SatoshiFont.draw(graphics, "Title", x, y, 7.0f, TextGradient.pearl(alpha, theme.accentColor(), 0.30f, theme), SatoshiWeight.SEMIBOLD);
SatoshiFont.drawCentered(graphics, "Centered", cx, y, 5.5f, TextGradient.accent(alpha, theme.accentColor(), theme), SatoshiWeight.SEMIBOLD);
SatoshiFont.drawRight(graphics, "100%", rightX, y, 5.0f, TextGradient.silver(alpha, theme), SatoshiWeight.MEDIUM);
```

### `TextGradient` Factories
`TextGradient(int topLeft, int topRight, int bottomLeft, int bottomRight)` provides bilinear 4-corner color interpolation per glyph:
- `TextGradient.solid(int color)` — Uniform solid color.
- `TextGradient.pearl(alpha, accentColor, accentMix, theme)` — Primary heading gradient adapted to `theme.fontGradientStyle()`.
- `TextGradient.silver(alpha, theme)` — Crisp body / label gradient.
- `TextGradient.mist(alpha, theme)` — Muted secondary / description gradient.
- `TextGradient.accent(alpha, accentColor, theme)` — Accent-highlighted value/pill gradient.
- `gradient.withOpacity(float multiplier)`, `TextGradient.lerp(a, b, t)`, `gradient.sample(hx, vy)`.

---

## Smooth Scrolling (`SmoothScroller`)

Use `SmoothScroller` in custom `NightSection`s or `NightModal`s for momentum scrolling, soft elastic overscroll, accordion shift, edge alpha fade, and a draggable themed scrollbar:

```java
// Each frame:
scroller.updateBounds(Math.max(0f, contentHeight - viewportHeight), viewportHeight, contentHeight);
scroller.update(animDt, dt);
float yOffset = scroller.visualOffset(); // current + overscroll

// For each item in a list:
float itemY = startY + relY - yOffset + scroller.accordionShift(index, totalItems);
float fade = scroller.edgeFadeAlpha(itemY, itemH, viewTop, viewBottom);

// Draw interactive scrollbar:
scroller.drawScrollbar(graphics, areaX + areaW + 4f, viewTop, viewBottom, mouseX, mouseY, animDt, alpha, interactive, theme);

// Wire input events:
// onMouseScrolled: scroller.onWheel(-scrollDelta * 28.0f);
// onMouseClicked:  if (scroller.hitTestScrollbar(lx, ly)) { scroller.setDragging(true); scroller.dragToLocalY(ly); }
// onMouseDragged:  if (scroller.isDragging()) scroller.dragToLocalY(ly);
// onMouseReleased: scroller.setDragging(false);
```

---

## High-Resolution Block & Item Rendering (`BlockIconRenderer`)

Minecraft's standard `GuiGraphicsExtractor#item` renders at a fixed `16×16` base resolution and cannot easily apply smooth arbitrary alpha fades inside glass cards. `BlockIconRenderer` solves this with a GPU-backed offscreen **Picture-in-Picture (PiP)** renderer (`NightItemPipRenderer`) registered automatically by `NightLibClient` via `PictureInPictureRendererRegistry` and backed by Minecraft's `GuiItemAtlas`:

- Allocates a shared `GuiItemAtlas` with dynamic slot sizes `Math.clamp(Math.max(1, guiScale) * 32, 64, 160)` px (sized via `GuiItemAtlas.computeTextureSizeFor(desiredSlot, 96)`), blitting slots with linear filtering (`com.mojang.renderpearl.api.textures.FilterMode.LINEAR`) and premultiplied alpha (`RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA`).
- Advances atlas frames via `BlockIconRenderer.beginGuiFrame()` (invoking `sharedAtlas.endFrame()` once per frame) and prepares uncached models on demand via `atlas.tryPrepareFor(Set.of(id))`.
- Rebuilds cleanly when `guiScale` changes or Minecraft reloads resource packs (or manually via `BlockIconRenderer.invalidateAtlas()`).
- If PiP is not registered and `alpha > 0.15f`, falls back to scaled `graphics.item(stack, 0, 0)`; otherwise (or if an item stack is empty or a block has no item form), draws a themed rounded `LucideIcon.CUBOID` badge using `fallbackColor`.

```java
// Easiest: use NightIcon + NightRender.drawIcon (automatically dispatches to BlockIconRenderer)
NightRender.drawIcon(graphics, NightIcon.ofItem(Items.END_CRYSTAL), x, y, 16f, 0xFFFFFFFF);

// Direct calls:
BlockIconRenderer.drawBlockIcon(graphics, "minecraft:crying_obsidian", 0xFFA855F7, x, y, 16f, alpha);
BlockIconRenderer.drawBlockIcon(graphics, Blocks.BEACON, NightLib.id("beacon"), 0xFF22D3EE, x, y, 16f, alpha);
BlockIconRenderer.drawItemStackIcon(graphics, stack, itemId, 0xFF3B82F6, x, y, 16f, alpha);
```

---

## Assets & Icons (`NightAssets`, `NightIcon`, `LucideIcon`)

### `NightIcon` Factories
Every card, category, tab, choice, control, HUD element, and notification accepts a `NightIcon`:

```java
NightIcon lucide = LucideIcon.SPARKLES;
NightIcon item   = NightIcon.ofItem(Items.DIAMOND_CHESTPLATE);
NightIcon block  = NightIcon.ofBlock(Blocks.CRYING_OBSIDIAN, 0xFFA855F7);
NightIcon stack  = NightIcon.ofStack(() -> playerHeldStack, customId, 0xFF3B82F6);
NightIcon custom = NightIcon.of("my_mod", "textures/gui/my_icon.png");
NightIcon texId  = NightIcon.of(Identifier.fromNamespaceAndPath("my_mod", "textures/gui/logo.png"));
```

### Bundled `LucideIcon` Catalog (51 Icons)
All 51 icons live under `assets/nightlib/textures/gui/icons/<fileName>.png`:

| Group | `LucideIcon` Constants |
| --- | --- |
| **Navigation & Window** | `ARROW_LEFT`, `X_CLOSE`, `PLUS`, `CHECK`, `LOG_IN`, `PORTAL_ARROW`, `NAVIGATION`, `MOVE_DIAGONAL`, `SEARCH`, `REPEAT`, `POWER` |
| **UI, Settings & Files** | `SETTINGS`, `SLIDERS_HORIZONTAL`, `LAYERS`, `PALETTE`, `SAVE`, `TAG`, `PIN`, `PIN_FILLED`, `STAR`, `STAR_FILLED`, `BELL`, `DANGER` |
| **Combat & Gameplay** | `CROSSHAIR`, `FOCUS`, `SCAN`, `SWORD`, `SWORDS`, `GAVEL`, `SHIELD`, `HEART_PULSE`, `HAND`, `USER`, `MOUSE` |
| **World, Movement & Visuals** | `EYE`, `SUN`, `FLAME`, `SPARKLES`, `ZAP`, `WIND`, `FEATHER`, `FOOTPRINTS`, `COMPASS`, `GLOBE`, `CLOCK`, `DROPLET`, `BOX`, `CUBOID`, `PACKAGE`, `CPU`, `GAUGE` |

### Remapping Asset Paths (`NightAssets`)
By default `NightAssets.DEFAULT_NAMESPACE` is `"nightlib"`. If a fork or shaded resource pack moves NightLib's font or icon textures into a custom namespace, configure `NightAssets` early in initialization and call `SatoshiFont.reloadMetrics()`:

```java
NightAssets.setNamespace("my_custom_ns");
NightAssets.setFontPaths("textures/gui/font/satoshi_atlas.png", "gui_data/satoshi_metrics.json");
SatoshiFont.reloadMetrics();
```

---

## Audio (`NightSounds`, `NightSoundSink`, `StudioSoundSink`)

### Registered `SoundEvent`s (`NightSounds`)
`NightLib#onInitialize()` calls `NightSounds.init()`, registering 8 variable-range sound events backed by `.ogg` files in `assets/nightlib/sounds/` and `sounds.json`:

| Constant | Sound ID (`nightlib:*`) | Typical Use |
| --- | --- | --- |
| `NightSounds.UI_CLICK` | `nightlib:ui_click` | Glass button clicks |
| `NightSounds.UI_TICK` | `nightlib:ui_tick` | Tab switches, minimal ticks, slider scrubbing |
| `NightSounds.UI_TYPE` | `nightlib:ui_type` | Typing clicks and `THOCK` profile clicks |
| `NightSounds.MODULE_ON` | `nightlib:module_on` | Card/module enabled chime |
| `NightSounds.MODULE_OFF` | `nightlib:module_off` | Card/module disabled chime & error tone |
| `NightSounds.NOTIFY_POP` | `nightlib:notify_pop` | Notifications, binds, saves |
| `NightSounds.GUI_OPEN` | `nightlib:gui_open` | `NightScreen` open |
| `NightSounds.GUI_CLOSE` | `nightlib:gui_close` | `NightScreen` close |

### `NightSoundSink` & `StudioSoundSink`
`NightSoundSink` defines all UI audio hooks (`playOpen`, `playClose`, `playClick`, `playTab`, `playSliderScrub`, `playTypeKey`, `playToggle`, `playNotify`, `playError`), plus a no-op `NightSoundSink.SILENT` constant.

`StudioSoundSink` is NightLib's default implementation with rate-limiting (`40ms` debounce on slider scrubbing, `24ms` debounce with pitch jitter on typing) and 5 sound profiles (`StudioSoundSink.Profile`):

| Profile | Description |
| --- | --- |
| `GLASS` *(default)* | Soft custom NightLib clicks, chimes, and open/close tones |
| `THOCK` | Deeper mechanical-key feel using `UI_TYPE` and lower-pitched module chimes |
| `MINIMAL` | Subtle high/low `UI_TICK` clicks across all interactions |
| `VANILLA` | Standard Minecraft `SoundEvents.UI_BUTTON_CLICK` |
| `MUTED` | Silences all UI audio |

Configure `StudioSoundSink` programmatically or let users control it via **Settings -> General -> Sounds**:

```java
StudioSoundSink sounds = app.sounds();
sounds.setProfile(StudioSoundSink.Profile.THOCK);
sounds.setVolume(0.85f);       // clamped 0.0f .. 1.5f
sounds.setToggleChimes(true);
sounds.setEnabled(true);
```
