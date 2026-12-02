---
description: Complete Java API reference for NightLib's screen, theming, 2D rendering, typography, and asset packages.
---

# UI, Theme & Render API Reference

This space documents all 33 types across the four visual, layout, and asset packages of NightLib:

* **`dev.nightlib.screen`** (12 types) — The main `NightScreen` window, immutable configuration (`NightUiConfig`), persistent navigation/window geometry memory (`NightNavigationMemory`), built-in player overview (`NightClientOverview`), color picker modal (`NightColorPickerModal`), and internal chrome, view, control, and keybind modal renderers.
* **`dev.nightlib.theme`** (11 types) — Read-only theme contract (`NightTheme`), live mutable theme implementation (`MutableNightTheme`), thread-safe global fallback holder (`NightThemeContext`), built-in Settings/Appearance studio generator (`NightThemeStudio`), and 7 visual/motion style enums.
* **`dev.nightlib.render`** (7 types) — Anti-aliased 2D vector and glass primitives (`NightRender`), ARGB/HSBA/Hex utilities (`NightColor`), custom atlas-backed `SatoshiFont` renderer (`SatoshiFont`, `SatoshiWeight`, `TextGradient`), spring-damped `SmoothScroller`, and `GuiItemAtlas`-backed high-resolution item/block renderer (`BlockIconRenderer`).
* **`dev.nightlib.asset`** (3 types) — Namespace and font/icon path registry (`NightAssets`), unified texture/item icon abstraction (`NightIcon`), and the 51 bundled monochrome Lucide icon textures (`LucideIcon`).

{% hint style="info" %}
Package-private classes (such as `NightScreenState`, `NightChrome`, `NightCardsView`, `NightDetailView`, `NightDashboardView`, `NightControlsRenderer`, and `NightBindSettingsModal`) are documented in full so you can understand layout bounds, hitboxes, keyboard shortcuts, and rendering behavior, while clearly marking their package-private visibility.
{% endhint %}

## Complete Class Index

### `dev.nightlib.screen`

| Type | Kind | Visibility | Summary | Reference |
| --- | --- | --- | --- | --- |
| `NightScreen` | `class extends Screen implements NightScreenActions` | `public` | Main animated NightLib GUI window handling rendering, navigation history, search, drag/resize, modals, inline controls, and raw bind capture. | [Screen Core & Configuration](screen-core.md#nightscreen) |
| `NightUiConfig` | `final class` (with `Builder`) | `public` | Immutable screen configuration aggregating catalog, window bounds, theme, sounds, keybinds, dashboard, notifications, HUD manager, callbacks, and navigation memory. | [Screen Core & Configuration](screen-core.md#nightuiconfig) |
| `NightNavigationMemory` | `final class` | `public` | Session-persistent memory for selected category, per-category tab and client filter pill, search filter, and dragged/resized window geometry. | [Screen Core & Configuration](screen-core.md#nightnavigationmemory) |
| `NightScreenState` | `final class` (with `Ripple` & 18 nav/hitbox records) | package-private | Per-instance mutable animation, scroll, focus, drag, tooltip, toast, ripple, navigation history, and per-frame hitbox state for `NightScreen`. | [Screen Core & Configuration](screen-core.md#nightscreenstate) |
| `NightChrome` | `final class` | package-private | Renders window surface, resize grip, Classic left icon rail & top header, Client sidebar & header/filter pill bar, ripples, tooltips, and bottom toast banner. | [Screen Core & Configuration](screen-core.md#nightchrome) |
| `NightCardsView` | `final class` | package-private | Renders Classic cards, compact list rows, Client square tiles, keybind pills, pinned/all category views, and global search result cards. | [Screen Views, Controls & Modals](screen-views-and-modals.md#nightcardsview) |
| `NightDetailView` | `final class` | package-private | Renders full card detail pages in either Client grouped-rows style or Classic 2-column glass-cell style, including choices, built-in keybind row, and custom sections. | [Screen Views, Controls & Modals](screen-views-and-modals.md#nightdetailview) |
| `NightDashboardView` | `final class` | package-private | Renders the Overview dashboard: player hero banner, clickable coordinate badge, stat cards, Pinned & Active quick-toggle chips, recent activity log, and quick action buttons. | [Screen Views, Controls & Modals](screen-views-and-modals.md#nightdashboardview) |
| `NightClientOverview` | `final class implements NightDashboardProvider` | `public` | Default `NightDashboardProvider` backed by `NightSessionTracker` and `NightCatalog`, supplying world/coordinate info, 4 milestone stat cards, activity log, and quick actions. | [Screen Views, Controls & Modals](screen-views-and-modals.md#nightclientoverview) |
| `NightControlsRenderer` | `final class` | package-private | Measures and renders every `NightControl` variant in Classic glass cells, inline card quick-controls, and Client grouped rows. | [Screen Views, Controls & Modals](screen-views-and-modals.md#nightcontrolsrenderer) |
| `NightColorPickerModal` | `final class implements NightModal` | `public` | Interactive HSB/Alpha color picker popup modal with saturation/brightness box, rainbow hue bar, optional alpha slider, 8 quick swatches, hex input, and clipboard copy/paste. | [Screen Views, Controls & Modals](screen-views-and-modals.md#nightcolorpickermodal) |
| `NightBindSettingsModal` | `final class implements NightModal` | package-private | Keybind configuration popover modal supporting key/mouse assignment, clearing, and `BindMode` (`Toggle` / `Hold` / `Auto`) selection. | [Screen Views, Controls & Modals](screen-views-and-modals.md#nightbindsettingsmodal) |

### `dev.nightlib.theme`

| Type | Kind | Visibility | Summary | Reference |
| --- | --- | --- | --- | --- |
| `NightTheme` | `interface` | `public` | Read-only theme contract defining scale, colors, typography gradient, glass surface palette, borders, motion curve, layout/card styles, and semantic status colors. | [Theme Core & Studio](theme-core.md#nighttheme) |
| `MutableNightTheme` | `class implements NightTheme` | `public` | Live, clamped, mutable `NightTheme` supporting preset or HSB/direct custom accents, dual-tone hue shift, layout defaults, and `resetDefaults()`. | [Theme Core & Studio](theme-core.md#mutablenighttheme) |
| `NightThemeContext` | `final class` | `public` | Static `volatile` global `NightTheme` holder used as the fallback theme across `NightUiConfig`, `TextGradient`, and `SmoothScroller`. | [Theme Core & Studio](theme-core.md#nightthemecontext) |
| `NightThemeStudio` | `final class` (with `StudioBindingState`) | `public` | Factory that builds a complete multi-tab `Settings` `NightCategory` ("Appearance", "Layout", "General") wired directly to a `MutableNightTheme`. | [Theme Core & Studio](theme-core.md#nightthemestudio) |
| `AccentPreset` | `enum` | `public` | 8 accent color presets (`OCEAN_SKY`, `EMERALD`, `ROSE_PINK`, `AMETHYST`, `AMBER_GOLD`, `CRIMSON`, `ICE_CYAN`, `CUSTOM`) with ARGB base colors. | [Theme Presets & Styles](theme-presets-and-styles.md#accentpreset) |
| `GlassSurfacePreset` | `enum` | `public` | 6 dark window/sidebar surface palettes (`OBSIDIAN`, `SLATE`, `MIDNIGHT`, `GLACIER`, `GRAPHITE`, `AMOLED`). | [Theme Presets & Styles](theme-presets-and-styles.md#glasssurfacepreset) |
| `BorderStyle` | `enum` | `public` | 5 outline and outer-glow rendering styles (`SUBTLE`, `ACCENT`, `CRISP`, `MINIMAL`, `GLOW`). | [Theme Presets & Styles](theme-presets-and-styles.md#borderstyle) |
| `FontGradientStyle` | `enum` | `public` | 5 typographic color-blend styles (`PEARL`, `AURORA`, `CHAMPAGNE`, `PLATINUM`, `MONOCHROME`). | [Theme Presets & Styles](theme-presets-and-styles.md#fontgradientstyle) |
| `MotionCurve` | `enum` | `public` | 4 window open-scale easing curves (`LINEAR`, `SPRING`, `EASE`, `SNAPPY`). | [Theme Presets & Styles](theme-presets-and-styles.md#motioncurve) |
| `NightCardStyle` | `enum` | `public` | Card presentation mode (`AUTO`, `DETAILED`, `CLIENT_TILE`) with layout-aware `resolve(NightLayoutStyle)`. | [Theme Presets & Styles](theme-presets-and-styles.md#nightcardstyle) |
| `NightLayoutStyle` | `enum` | `public` | Top-level window shell layout (`CLASSIC` floating icon rail + top tabs, or `CLIENT` full sidebar + filter pills). | [Theme Presets & Styles](theme-presets-and-styles.md#nightlayoutstyle) |

### `dev.nightlib.render`

| Type | Kind | Visibility | Summary | Reference |
| --- | --- | --- | --- | --- |
| `NightRender` | `final class` (with `HoverPalette` record) | `public` | Sub-pixel anti-aliased 2D GUI rendering primitives submitted via Minecraft `GuiElementRenderState` (rounded quads, selective radii, borders, shadows, glass cards, dynamic hover shaders, switches, icons, avatars, lines, circles, arcs, triangles, diamonds, easing helpers). | [Rendering, Color & Scrolling](rendering-and-color.md#nightrender) |
| `NightColor` | `final class` | `public` | Pure ARGB integer helpers: channel packing/extraction, alpha manipulation, linear interpolation, HSB↔ARGB conversion, and hex formatting/parsing. | [Rendering, Color & Scrolling](rendering-and-color.md#nightcolor) |
| `SmoothScroller` | `final class` | `public` | Exponentially damped vertical scroll controller with rubber-band overscroll, accordion row offsets, edge fade alpha, and draggable themed scrollbar. | [Rendering, Color & Scrolling](rendering-and-color.md#smoothscroller) |
| `BlockIconRenderer` | `final class` (with `NightItemPipState`, `NightItemPipRenderer`) | `public` | High-resolution `GuiItemAtlas` Picture-in-Picture renderer for Minecraft blocks and `ItemStack`s with per-frame atlas updates and cuboid fallback badge. | [Rendering, Color & Scrolling](rendering-and-color.md#blockiconrenderer) |
| `SatoshiFont` | `final class` (with `PlacedGlyph` record) | `public` | Custom bitmap-atlas proportional font renderer supporting kerning, 4-corner gradient sampling, vanilla glyph fallback, measuring, ellipsizing, tail-trimming, and word wrapping. | [Typography & Satoshi Font](typography.md#satoshifont) |
| `SatoshiWeight` | `enum` | `public` | Supported Satoshi font weights (`MEDIUM`, `SEMIBOLD`) and their metrics JSON keys. | [Typography & Satoshi Font](typography.md#satoshiweight) |
| `TextGradient` | `record` | `public` | 4-corner ARGB gradient (`topLeft`, `topRight`, `bottomLeft`, `bottomRight`) with bilinear sampling, opacity scaling, interpolation, and theme-aware presets (`pearl`, `silver`, `mist`, `accent`). | [Typography & Satoshi Font](typography.md#textgradient) |

### `dev.nightlib.asset`

| Type | Kind | Visibility | Summary | Reference |
| --- | --- | --- | --- | --- |
| `NightAssets` | `final class` | `public` | Global resource namespace and asset path resolver for font atlas textures, font metrics JSON, and icon textures. | [Assets & Icons](assets-and-icons.md#nightassets) |
| `NightIcon` | `interface` (with `TextureIcon`, `ItemStackIcon` records) | `public` | Unified icon contract supporting both 2D PNG textures and live 3D Minecraft `Item`/`Block`/`ItemStack` icons. | [Assets & Icons](assets-and-icons.md#nighticon) |
| `LucideIcon` | `enum implements NightIcon` | `public` | 51 bundled 64×64 monochrome Lucide icon textures located under `assets/nightlib/textures/gui/icons/`. | [Assets & Icons](assets-and-icons.md#lucideicon) |

## Quick Architecture Overview

```text
NightUiConfig ──▶ NightScreen (implements NightScreenActions)
                    ├── NightScreenState (animations, hitboxes, history, scrollers)
                    ├── NightChrome (window surface, rail/sidebar, header, tooltips, toasts)
                    ├── NightCardsView / NightDetailView / NightDashboardView
                    │     └── NightControlsRenderer (renders all NightControl subtypes)
                    ├── NightColorPickerModal / NightBindSettingsModal (NightModal)
                    └── Rendering & Styling Stack:
                          ├── NightTheme / MutableNightTheme / NightThemeContext
                          ├── NightRender + NightColor + SmoothScroller + BlockIconRenderer
                          ├── SatoshiFont + SatoshiWeight + TextGradient
                          └── NightAssets + NightIcon + LucideIcon
```
