---
description: Customize colors, glass surfaces, borders, text gradients, animations, layout styles, card styles, and the built-in NightThemeStudio settings UI.
---

# Theming & Theme Studio

NightLib separates theme reading (`NightTheme`), live mutation (`MutableNightTheme`), global fallback context (`NightThemeContext`), and user-facing customization (`NightThemeStudio`). Every surface, border, icon badge, text gradient, HUD widget, and notification adapts dynamically when any theme property changes.

## `NightTheme` & `MutableNightTheme`

`NightTheme` is the read-only interface consumed by `NightScreen`, `NightRender`, `TextGradient`, `SmoothScroller`, `NightHudManager`, and `NightNotificationOverlay`. `MutableNightTheme` is the standard mutable implementation with built-in clamping and `resetDefaults()`.

### Configuring a Default Theme Before Building `NightApp`

```java
MutableNightTheme theme = new MutableNightTheme(NightLayoutStyle.CLIENT);
theme.setAccentPreset(AccentPreset.AMETHYST);
theme.setDualToneShift(28.0f);
theme.setGlassSurface(GlassSurfacePreset.MIDNIGHT);
theme.setBorderStyle(BorderStyle.GLOW);
theme.setFontGradientStyle(FontGradientStyle.AURORA);
theme.setGradientStrength(1.0f);
theme.setMotionCurve(MotionCurve.SPRING);
theme.setCornerRadiusScale(1.1f);
theme.setCardStyle(NightCardStyle.AUTO);

NightApp app = NightApp.builder("my_mod", "My Mod")
    .theme(theme)
    .layoutStyle(NightLayoutStyle.CLIENT)
    .cardStyle(NightCardStyle.AUTO)
    .catalog(catalog)
    .register();
```

{% hint style="info" %}
`NightApp`'s constructor calls `theme.configureDefaultLayout(b.layoutStyle, b.cardStyle)` so **Reset Theme** inside Theme Studio restores your mod's chosen default layout and card style instead of resetting back to `CLASSIC` / `AUTO`.
{% endhint %}

### All `MutableNightTheme` Properties & Clamped Ranges

| Property | Default | Clamped Range | Effect |
| --- | --- | --- | --- |
| `uiSizeScale` | `0.96f` | `0.65f – 1.25f` | Overall scale multiplier of `NightScreen`. |
| `cornerRadiusScale` | `1.0f` | `0.35f – 1.50f` | Corner rounding multiplier for windows, cards, pills, and HUD badges. |
| `glassOpacityScale` | `1.0f` | `0.55f – 1.20f` | Opacity multiplier for window and sidebar glass gradients. |
| `animationSpeedScale` | `1.0f` | `0.35f – 2.25f` | Speed multiplier for open/close, hover, toggle, and scroll animations. |
| `accentPreset` | `OCEAN_SKY` | `AccentPreset` | Primary accent preset (or `CUSTOM`). |
| `customHue` | `217.0f` | `0.0f – 360.0f` | Hue in degrees when `accentPreset == CUSTOM`. |
| `customSaturation` | `76.0f` | `15.0f – 100.0f` | Saturation % when `accentPreset == CUSTOM`. |
| `customBrightness` | `96.0f` | `45.0f – 100.0f` | Brightness % (also dims preset colors when `< 99%`). |
| `customAccentColor` | `0xFF3B82F6` | ARGB (forced opaque) | Direct RGB custom accent set by color picker (`setCustomAccentColor(int)`). |
| `dualToneShift` | `22.0f` | `-90.0f – 90.0f` | Hue shift in degrees used to compute `secondaryAccentColor()`. |
| `fontGradientStyle` | `PEARL` | `FontGradientStyle` | Controls how `TextGradient.pearl/silver/mist` tint text. |
| `gradientStrength` | `0.85f` | `0.0f – 1.50f` | Intensity of color blends in headings and dynamic hover gradients. |
| `glassSurface` | `OBSIDIAN` | `GlassSurfacePreset` | Window and sidebar dark glass palette. |
| `cardFrostScale` | `1.0f` | `0.55f – 1.50f` | Brightness multiplier for inner card surfaces. |
| `backdropScrimBase` | `88.0f` | `0.0f – 175.0f` | Darkness alpha of the backdrop scrim behind `NightScreen`. |
| `borderStyle` | `SUBTLE` | `BorderStyle` | Controls card/window border contrast, accent tinting, and outer glow. |
| `activeGlowScale` | `0.65f` | `0.0f – 1.35f` | Strength of accent tinting on enabled cards. |
| `motionCurve` | `EASE` | `MotionCurve` | Open scale easing curve for `NightScreen`. |
| `blurEnabled` | `true` | `boolean` | Calls Minecraft's `extractBlurredBackground` behind `NightScreen`. |
| `toastsEnabled` | `true` | `boolean` | Enables/disables bottom-edge toast confirmation pills. |
| `tooltipsEnabled` | `true` | `boolean` | Enables/disables floating glass hover tooltips. |
| `layoutStyle` | `CLASSIC` | `NightLayoutStyle` | Active window shell (`CLASSIC` rail vs. `CLIENT` sidebar). |
| `cardStyle` | `AUTO` | `NightCardStyle` | Active card presentation (`AUTO`, `DETAILED`, or `CLIENT_TILE`). |

### Semantic Status Colors on `NightTheme`
`NightTheme` also exposes default semantic colors you can override in custom `NightTheme` implementations:
- `successColor()` — `0xFF2ED89A`
- `warningColor()` — `0xFFF59E0B`
- `dangerColor()` — `0xFFFF6470`

And surface gradient helpers backed by `glassSurface()`:
- `windowTopColor(int alpha)` / `windowBottomColor(int alpha)`
- `sidebarTopColor(int alpha)` / `sidebarBottomColor(int alpha)`
- `backdropScrimAlpha(float easedOpen)`

## Theme Preset Enums

### `AccentPreset`
| Constant | Display Name | Base Hex |
| --- | --- | --- |
| `OCEAN_SKY` | `"Blue"` | `0xFF3B82F6` |
| `EMERALD` | `"Mint"` | `0xFF2ED89A` |
| `ROSE_PINK` | `"Rose"` | `0xFFFF5C8A` |
| `AMETHYST` | `"Violet"` | `0xFFA855F7` |
| `AMBER_GOLD` | `"Amber"` | `0xFFF59E0B` |
| `CRIMSON` | `"Red"` | `0xFFEF4444` |
| `ICE_CYAN` | `"Cyan"` | `0xFF22D3EE` |
| `CUSTOM` | `"Custom"` | `0xFF3B82F6` *(uses HSB or `customAccentColor`)* |

### `GlassSurfacePreset`
| Constant | Display Name | Window Top RGB | Window Bottom RGB |
| --- | --- | --- | --- |
| `OBSIDIAN` | `"Obsidian"` | `(19, 22, 30)` | `(11, 13, 19)` |
| `SLATE` | `"Slate"` | `(27, 32, 43)` | `(16, 20, 28)` |
| `MIDNIGHT` | `"Midnight"` | `(22, 20, 38)` | `(12, 11, 23)` |
| `GLACIER` | `"Frost"` | `(23, 33, 46)` | `(13, 20, 30)` |
| `GRAPHITE` | `"Graphite"` | `(25, 26, 30)` | `(14, 15, 18)` |
| `AMOLED` | `"Pitch Black"` | `(10, 11, 14)` | `(5, 6, 8)` |

### `BorderStyle`, `FontGradientStyle`, & `MotionCurve`
- **`BorderStyle`:** `SUBTLE` (`"Soft"`), `ACCENT` (`"Coloured"`), `CRISP` (`"Sharp"`), `MINIMAL` (`"Thin"`), `GLOW` (`"Glow"` — adds soft colored outer shadow on active/hovered cards).
- **`FontGradientStyle`:** `PEARL` (`"Soft"`), `AURORA` (`"Accent"`), `CHAMPAGNE` (`"Warm"`), `PLATINUM` (`"Cool"`), `MONOCHROME` (`"Plain"`).
- **`MotionCurve`:** `LINEAR` (`"Linear"`), `SPRING` (`"Spring"` — subtle `easeOutBack` overshoot), `EASE` (`"Smooth"` — `easeOutCubic`), `SNAPPY` (`"Fast"`).

### `NightLayoutStyle` & `NightCardStyle`
- **`NightLayoutStyle`:**
  - `CLASSIC` (`"Compact"`) — Slim `36px` floating icon rail on the left, top text tab strip, and header tools (search, filter, save, HUD button, avatar).
  - `CLIENT` (`"Sidebar"`) — Full `152px` left sidebar with brand header, Edit HUD row, grouped categories, and player avatar footer; top bar with Back/Forward arrows, breadcrumb title, search, and filter pill strip (`All`, `Pinned`, tab pills).
- **`NightCardStyle`:**
  - `AUTO` (`"Match Layout"`) — `resolve(layout)` returns `CLIENT_TILE` for `CLIENT` layout and `DETAILED` for `CLASSIC` layout.
  - `DETAILED` (`"Detailed"`) — Rich cards with inline subtitle/summary, switches, choices, or `quickControl`, plus Classic two-column Detail View.
  - `CLIENT_TILE` (`"Tiles"`) — Compact `68px` centered icon tiles with bottom accent toggle strips and Client grouped-card Detail View.

Lock your mod to a specific layout by passing `.allowLayoutSwitch(false)` on `NightApp.builder(...)` — this hides the **Layout Style** card from Theme Studio.

## Global Theme Context (`NightThemeContext`)

`NightThemeContext` stores a volatile fallback `NightTheme` (`NightThemeContext.current()` / `NightThemeContext.setCurrent(theme)`). `NightApp` updates `NightThemeContext` automatically on startup and whenever any Theme Studio setting changes, so utilities like `TextGradient.pearl(alpha, accent, mix)` and `SmoothScroller#drawScrollbar(...)` stay synchronized with the active app theme.

## Built-in `NightThemeStudio`

`NightThemeStudio.createSettingsCategory(...)` constructs a complete, self-contained **Settings** `NightCategory` (group `"Personalisation"`) with three tabs:

1. **`nl_theme` ("Appearance")** — **Colours** (preset choices + conditional custom color picker/HSB sliders + `dualColorSwatch` header accessory), **Background** (glass surface presets, window opacity, card brightness, screen dimming, blur toggle), **Text Style** (font gradient style + tint amount + dual-tone shift), and **Borders** (border style, corner rounding, active highlight).
2. **`nl_layout` ("Layout")** — **Layout Style** (layout & card style selectors, shown when `allowLayoutSwitch` is `true`), **Window Size** (menu scale, corner rounding, and **Reset Window** action), and **Animations** (motion curve, animation speed, hover tips toggle).
3. **`nl_system` ("General")** — **Alerts** (toggle, layout presets, position select, duration slider), **Sounds** (audio profile choices, enable toggle, volume slider, toggle chimes, **Test Sound** action), and **Profiles** (auto-save, step-back-on-Escape, confirmation toasts, profile name text input, **Save Profile**, **Load Profile**, and two-click **Reset Theme**).

### Using `NightThemeStudio` Manually (Without `NightApp`)

```java
NightThemeStudio.StudioBindingState studioState = new NightThemeStudio.StudioBindingState();
NightCategory settingsCategory = NightThemeStudio.createSettingsCategory(
    "settings",
    myTheme,
    myStudioSounds,
    studioState,
    myConfigStore,
    myNavMemory,
    () -> {
        NightThemeContext.setCurrent(myTheme);
        if (studioState.autoSave) myConfigStore.save();
    },
    true // allowLayoutSwitch
);
catalog.appendCategory(settingsCategory);
```

To omit the built-in Settings category in `NightApp`, simply call `.includeSettingsStudio(false)` on `NightApp.Builder`.
