---
description: Complete API reference for NightTheme, MutableNightTheme, NightThemeContext, and NightThemeStudio in dev.nightlib.theme.
---

# Theme Core & Studio

Package: `dev.nightlib.theme`

NightLib's theming layer separates read-only rendering queries (`NightTheme`) from live runtime editing (`MutableNightTheme`), provides a global fallback holder (`NightThemeContext`), and includes an embeddable multi-tab **Settings** studio (`NightThemeStudio`) that wires every theme, layout, audio, notification, and profile control out of the box.

---

## `NightTheme`

```java
public interface NightTheme
```

Read-only theme contract consumed by `NightScreen`, `NightChrome`, `NightRender`, `TextGradient`, `SmoothScroller`, and all built-in views/modals.

### Required Methods

| Signature | Return Type | Description |
| --- | --- | --- |
| `float uiSizeScale()` | `float` | Overall scale multiplier applied to the fitted `NightScreen` panel. |
| `float cornerRadiusScale()` | `float` | Multiplier applied to window, card, button, and pill corner radii. |
| `float glassOpacityScale()` | `float` | Multiplier applied to main window and sidebar surface opacity. |
| `float animationSpeedScale()` | `float` | Multiplier applied to UI transition, hover, and scroller delta times (`animDt = dt * animationSpeedScale()`). |
| `int accentColor()` | `int` | Primary ARGB accent color (`0xAARRGGBB`). |
| `int secondaryAccentColor()` | `int` | Secondary ARGB accent color used for dual-tone gradients, scrollbar thumbs, progress bars, and dynamic hover shaders. |
| `FontGradientStyle fontGradientStyle()` | `FontGradientStyle` | Controls how `TextGradient` presets (`pearl`, `silver`, `mist`) tint text. |
| `float gradientStrength()` | `float` | Intensity multiplier for text gradients and dynamic hover color separation. |
| `GlassSurfacePreset glassSurface()` | `GlassSurfacePreset` | Dark glass surface palette governing `windowTopColor`, `windowBottomColor`, `sidebarTopColor`, and `sidebarBottomColor`. |
| `float cardFrostScale()` | `float` | Multiplier controlling inner glass card fill brightness/opacity. |
| `float backdropScrimBase()` | `float` | Base alpha (in `[0, 175]`) for the full-screen dark scrim rendered behind `NightScreen`. |
| `BorderStyle borderStyle()` | `BorderStyle` | Border intensity, accent tinting, and outer glow mode. |
| `float activeGlowScale()` | `float` | Intensity multiplier for accent fill/border tint on enabled cards. |
| `MotionCurve motionCurve()` | `MotionCurve` | Easing curve used for `NightScreen` open-scale animation. |
| `boolean blurEnabled()` | `boolean` | Whether `NightScreen.extractBackground` invokes `extractBlurredBackground(graphics)`. |
| `boolean toastsEnabled()` | `boolean` | Whether `NightScreen.showToast(String)` displays bottom confirmation pills. |

### Default Methods

| Signature | Return Type | Default Value / Implementation |
| --- | --- | --- |
| `default boolean tooltipsEnabled()` | `boolean` | Returns `true`. Controls whether `NightChrome.renderTooltip` draws hover tooltips. |
| `default NightLayoutStyle layoutStyle()` | `NightLayoutStyle` | Returns `NightLayoutStyle.CLASSIC`. |
| `default NightCardStyle cardStyle()` | `NightCardStyle` | Returns `NightCardStyle.AUTO`. |
| `default NightCardStyle effectiveCardStyle()` | `NightCardStyle` | Returns `cardStyle().resolve(layoutStyle())` (`CLIENT_TILE` for `CLIENT`, `DETAILED` for `CLASSIC` when `AUTO`). |
| `default int successColor()` | `int` | Returns `0xFF2ED89A`. |
| `default int warningColor()` | `int` | Returns `0xFFF59E0B`. |
| `default int dangerColor()` | `int` | Returns `0xFFFF6470`. |
| `default int windowTopColor(int alpha)` | `int` | Maps `glassSurface()` to top window RGB with given `alpha` (see table below). |
| `default int windowBottomColor(int alpha)` | `int` | Maps `glassSurface()` to bottom window RGB with given `alpha` (see table below). |
| `default int sidebarTopColor(int alpha)` | `int` | Maps `glassSurface()` to top Client sidebar RGB with given `alpha` (see table below). |
| `default int sidebarBottomColor(int alpha)` | `int` | Maps `glassSurface()` to bottom Client sidebar RGB with given `alpha` (see table below). |
| `default int backdropScrimAlpha(float easedOpen)` | `int` | Returns `Math.clamp((int) (Math.clamp(backdropScrimBase(), 0.0f, 175.0f) * easedOpen), 0, 205)`. |

### Surface RGB Lookup Table (`GlassSurfacePreset`)

| `GlassSurfacePreset` | `windowTopColor` (R, G, B) | `windowBottomColor` (R, G, B) | `sidebarTopColor` (R, G, B) | `sidebarBottomColor` (R, G, B) |
| --- | --- | --- | --- | --- |
| `OBSIDIAN` | `(19, 22, 30)` | `(11, 13, 19)` | `(13, 15, 22)` | `(9, 10, 15)` |
| `SLATE` | `(27, 32, 43)` | `(16, 20, 28)` | `(18, 22, 31)` | `(12, 15, 21)` |
| `MIDNIGHT` | `(22, 20, 38)` | `(12, 11, 23)` | `(15, 14, 27)` | `(9, 9, 18)` |
| `GLACIER` | `(23, 33, 46)` | `(13, 20, 30)` | `(15, 22, 32)` | `(10, 15, 22)` |
| `GRAPHITE` | `(25, 26, 30)` | `(14, 15, 18)` | `(17, 18, 21)` | `(11, 12, 14)` |
| `AMOLED` | `(10, 11, 14)` | `(5, 6, 8)` | `(6, 7, 9)` | `(3, 4, 6)` |

---

## `MutableNightTheme`

```java
public class MutableNightTheme implements NightTheme
```

Mutable, range-clamped `NightTheme` implementation suitable for live theme editing, persistence, and `NightThemeStudio` integration.

### Constructors

| Signature | Description |
| --- | --- |
| `public MutableNightTheme()` | Creates a theme initialized to default values (`NightLayoutStyle.CLASSIC`, `NightCardStyle.AUTO`). |
| `public MutableNightTheme(NightLayoutStyle initialLayoutStyle)` | Creates a theme whose `defaultLayoutStyle` and active `layoutStyle` are initialized to `initialLayoutStyle` (if non-null). |

### Properties, Defaults & Clamping Bounds

| Getter | Setter | Default | Clamp / Null Fallback |
| --- | --- | --- | --- |
| `layoutStyle()` | `setLayoutStyle(NightLayoutStyle)` | `defaultLayoutStyle` (`CLASSIC`) | Falls back to `defaultLayoutStyle` if `null`. |
| `cardStyle()` | `setCardStyle(NightCardStyle)` | `defaultCardStyle` (`AUTO`) | Falls back to `defaultCardStyle` if `null`. |
| `uiSizeScale()` | `setUiSizeScale(float)` | `0.96f` | `[0.65f, 1.25f]` |
| `cornerRadiusScale()` | `setCornerRadiusScale(float)` | `1.0f` | `[0.35f, 1.50f]` |
| `glassOpacityScale()` | `setGlassOpacityScale(float)` | `1.0f` | `[0.55f, 1.20f]` |
| `animationSpeedScale()` | `setAnimationSpeedScale(float)` | `1.0f` | `[0.35f, 2.25f]` |
| `accentPreset()` | `setAccentPreset(AccentPreset)` | `AccentPreset.OCEAN_SKY` | Falls back to `AccentPreset.OCEAN_SKY` if `null`. |
| `customHue()` | `setCustomHue(float)` | `217.0f` | `[0.0f, 360.0f]`; sets `useDirectCustomColor = false`. |
| `customSaturation()` | `setCustomSaturation(float)` | `76.0f` | `[15.0f, 100.0f]`; sets `useDirectCustomColor = false`. |
| `customBrightness()` | `setCustomBrightness(float)` | `96.0f` | `[45.0f, 100.0f]`; sets `useDirectCustomColor = false`. |
| `customAccentColor()` | `setCustomAccentColor(int argb)` | `0xFF3B82F6` | Forces opaque alpha (`0xFF000000 \| (argb & 0x00FFFFFF)`), syncs `customHue`/`customSaturation`/`customBrightness`, and sets `useDirectCustomColor = true`. |
| `dualToneShift()` | `setDualToneShift(float)` | `22.0f` | `[-90.0f, 90.0f]` (degrees shifted on hue wheel). |
| `fontGradientStyle()` | `setFontGradientStyle(FontGradientStyle)` | `FontGradientStyle.PEARL` | Falls back to `FontGradientStyle.PEARL` if `null`. |
| `gradientStrength()` | `setGradientStrength(float)` | `0.85f` | `[0.0f, 1.50f]` |
| `glassSurface()` | `setGlassSurface(GlassSurfacePreset)` | `GlassSurfacePreset.OBSIDIAN` | Falls back to `GlassSurfacePreset.OBSIDIAN` if `null`. |
| `cardFrostScale()` | `setCardFrostScale(float)` | `1.0f` | `[0.55f, 1.50f]` |
| `backdropScrimBase()` | `setBackdropScrimBase(float)` | `88.0f` | `[0.0f, 175.0f]` |
| `borderStyle()` | `setBorderStyle(BorderStyle)` | `BorderStyle.SUBTLE` | Falls back to `BorderStyle.SUBTLE` if `null`. |
| `activeGlowScale()` | `setActiveGlowScale(float)` | `0.65f` | `[0.0f, 1.35f]` |
| `motionCurve()` | `setMotionCurve(MotionCurve)` | `MotionCurve.EASE` | Falls back to `MotionCurve.EASE` if `null`. |
| `blurEnabled()` | `setBlurEnabled(boolean)` | `true` | — |
| `toastsEnabled()` | `setToastsEnabled(boolean)` | `true` | — |
| `tooltipsEnabled()` | `setTooltipsEnabled(boolean)` | `true` | — |

### Additional Methods & Color Computation

| Signature | Return Type | Behavior |
| --- | --- | --- |
| `public void configureDefaultLayout(NightLayoutStyle defaultLayout, NightCardStyle defaultCards)` | `void` | Updates both `defaultLayoutStyle`/`layoutStyle` (if `defaultLayout != null`) and `defaultCardStyle`/`cardStyle` (if `defaultCards != null`) so `resetDefaults()` restores your mod's preferred layout. |
| `public int accentColor()` | `int` | If `accentPreset == AccentPreset.CUSTOM`: returns `customAccentColor` when `useDirectCustomColor` is `true`, otherwise `NightColor.hsbToArgb(customHue, clamp(customSaturation/100f, 0.20f, 1.0f), clamp(customBrightness/100f, 0.50f, 1.0f), 255)`. For named presets: scales `accentPreset.baseColor()` RGB channels by `clamp(customBrightness / 100.0f, 0.55f, 1.0f)` (returning `base` unchanged when `>= 0.99f`). |
| `public int secondaryAccentColor()` | `int` | Computes `primary = accentColor()`. If `Math.abs(dualToneShift) < 0.5f`, returns `primary`; otherwise converts `primary` to HSBA and returns `NightColor.hsbToArgb(hsba[0] + dualToneShift, hsba[1], hsba[2], 255)`. |
| `public void resetDefaults()` | `void` | Restores all properties to their initial defaults and resets `layoutStyle` and `cardStyle` back to `defaultLayoutStyle` and `defaultCardStyle`. |

### Usage Example

```java
import dev.nightlib.theme.*;

MutableNightTheme theme = new MutableNightTheme(NightLayoutStyle.CLIENT);
theme.configureDefaultLayout(NightLayoutStyle.CLIENT, NightCardStyle.AUTO);
theme.setAccentPreset(AccentPreset.ICE_CYAN);
theme.setGlassSurface(GlassSurfacePreset.MIDNIGHT);
theme.setBorderStyle(BorderStyle.GLOW);
theme.setDualToneShift(28.0f);
theme.setMotionCurve(MotionCurve.SPRING);

NightThemeContext.setCurrent(theme);
```

---

## `NightThemeContext`

```java
public final class NightThemeContext
```

Thread-safe static holder for the active default `NightTheme`. Used automatically when `NightUiConfig`, `TextGradient.pearl(alpha, accentColor, accentMix)`, or `SmoothScroller.drawScrollbar(...)` is called without an explicit `NightTheme` parameter.

| Signature | Return Type | Description |
| --- | --- | --- |
| `public static NightTheme current()` | `NightTheme` | Returns the current global theme (initialized to `new MutableNightTheme()`). |
| `public static void setCurrent(NightTheme theme)` | `void` | Replaces the global theme if `theme != null` (stored in a `volatile` field). |

---

## `NightThemeStudio`

```java
public final class NightThemeStudio
```

Factory utility that builds a complete, live-bound **Settings** `NightCategory` (grouped under `"Personalisation"`, icon `LucideIcon.SETTINGS`) for embedding directly into any `NightCatalog`.

### Nested Class: `NightThemeStudio.StudioBindingState`

```java
public static final class StudioBindingState
```

Mutable bag of non-theme preference fields exposed in the studio's **General** tab.

| Public Field | Type | Default | Description |
| --- | --- | --- | --- |
| `notificationsEnabled` | `public boolean` | `true` | Master toggle on the **Alerts** card (`nl_notifications`). |
| `notificationLayout` | `public NightNotificationLayout` | `NightNotificationLayout.BOTTOM_RIGHT` | Active alert stack anchor/style (`nl_notifications` choices & `nl_notif_pos_all` select). |
| `notificationDuration` | `public float` | `2.2f` | Alert visible duration in seconds (`1.0f–5.0f`, step `0.1f`). |
| `autoSave` | `public boolean` | `true` | Auto-save toggle (`nl_autosave`). |
| `smartEscape` | `public boolean` | `true` | Step-back on Escape toggle (`nl_smart_esc`). |
| `activeProfileName` | `public String` | `"default"` | Active profile text field (`nl_prof_name`, max 28 chars). |

### Static Factory Methods

| Signature | Return Type | Description |
| --- | --- | --- |
| `public static NightCategory createSettingsCategory(String categoryId, MutableNightTheme theme, StudioSoundSink sounds, StudioBindingState state, NightConfigStore configStore, NightNavigationMemory navMemory, Runnable onAnySync)` | `NightCategory` | Delegates to the 8-argument overload with `allowLayoutSwitch = true`. |
| `public static NightCategory createSettingsCategory(String categoryId, MutableNightTheme theme, StudioSoundSink sounds, StudioBindingState state, NightConfigStore configStore, NightNavigationMemory navMemory, Runnable onAnySync, boolean allowLayoutSwitch)` | `NightCategory` | Constructs the Settings category (`categoryId` defaults to `"nightlib_settings"` if `null`). Optional parameters (`sounds`, `state`, `configStore`, `navMemory`, `onAnySync`) may be `null` to omit their respective cards/controls. |

### Generated Tabs, Cards & Control IDs

| Tab ID & Title | Card ID & Title | Controls / Choices Included |
| --- | --- | --- |
| `nl_theme` — **Appearance** | `nl_accent_palette` — **Colours** | Choices: Blue (`OCEAN_SKY`), Mint (`EMERALD`), Rose (`ROSE_PINK`), Custom (`CUSTOM`); dual swatch header accessory; conditional `nl_custom_color` (`ColorPicker`, full-width), `nl_theme_hue` (`0–360°`), `nl_theme_sat` (`20–100%`) visible only when `CUSTOM`; always-visible `nl_theme_bri` (`50–100%`) and `nl_theme_shift` (`-75° to 75°`). |
| `nl_theme` — **Appearance** | `nl_glass_surface` — **Background** | Choices: Obsidian, Slate, Midnight, Frost; `nl_surface_extended` (`Select` with all 6 presets), `nl_glass_alpha` (`60–118%`), `nl_card_frost` (`60–145%`), `nl_scrim` (`0–160`), `nl_blur_bg` (`Toggle`). |
| `nl_theme` — **Appearance** | `nl_typography` — **Text Style** | Choices: Soft (`PEARL`), Accent (`AURORA`), Warm (`CHAMPAGNE`), Cool (`PLATINUM`); dual swatch header accessory; `nl_grad_strength` (`0–150%`), `nl_theme_shift` (shared slider). |
| `nl_theme` — **Appearance** | `nl_borders` — **Borders** | Choices: Soft (`SUBTLE`), Coloured (`ACCENT`), Sharp (`CRISP`), Thin (`MINIMAL`); `nl_border_ext` (`Select` including `Glow`), `nl_corner_scale` (`40–145%`), `nl_active_glow` (`0–130%`). |
| `nl_layout` — **Layout** | `nl_layout_style` — **Layout Style** *(if `allowLayoutSwitch`)* | Choices: Compact (`CLASSIC`), Sidebar (`CLIENT`); full-width `nl_card_style` (`Select`: Match Layout, Detailed, Tiles). |
| `nl_layout` — **Layout** | `nl_scale_card` — **Window Size** | Quick control `nl_ui_scale` (`68–120%`), `nl_corner_scale` (shared slider), and conditional `nl_reset_win` (`Action` `"Centre"`, if `navMemory != null`). |
| `nl_layout` — **Layout** | `nl_motion_card` — **Animations** | Choices: Linear, Spring, Smooth (`EASE`), Fast (`SNAPPY`); `nl_anim_speed` (`50–190%`, step 5), `nl_tooltips` (`Toggle`). |
| `nl_system` — **General** | `nl_notifications` — **Alerts** *(if `state != null`)* | Toggleable card; Choices: Bottom Right, Top Right, Centre, Compact; `nl_notif_pos_all` (`Select` with all 6 positions), `nl_notif_dur` (`1.0–5.0s`). |
| `nl_system` — **General** | `nl_audio` — **Sounds** *(if `sounds != null`)* | Choices: Glass, Keys, Quiet, Vanilla; `nl_sound_on` (`Toggle`), `nl_sound_vol` (`0–150%`, step 5), `nl_sound_chimes` (`Toggle`), `nl_sound_test` (`Action` calling `sounds::playNotify`). |
| `nl_system` — **General** | `nl_profiles_prefs` — **Profiles** | `nl_autosave` & `nl_smart_esc` (if `state != null`), `nl_toasts_on` (`Toggle`); if `configStore != null && state != null`: `nl_prof_sep` (`Separator`), `nl_prof_name` (`Text`), `nl_prof_save` & `nl_prof_load` (`Action`s); full-width confirm-required `nl_reset_theme` (`Action` calling `theme.resetDefaults()` and syncing layout/card-style widgets). |

### Usage Example

```java
import dev.nightlib.audio.StudioSoundSink;
import dev.nightlib.model.NightCatalogBuilder;
import dev.nightlib.model.NightCategory;
import dev.nightlib.screen.NightNavigationMemory;
import dev.nightlib.theme.MutableNightTheme;
import dev.nightlib.theme.NightThemeStudio;

MutableNightTheme theme = new MutableNightTheme();
StudioSoundSink sounds = new StudioSoundSink();
NightThemeStudio.StudioBindingState studioState = new NightThemeStudio.StudioBindingState();
NightNavigationMemory navMemory = new NightNavigationMemory();

NightCategory settings = NightThemeStudio.createSettingsCategory(
    "nightlib_settings",
    theme,
    sounds,
    studioState,
    configStore,
    navMemory,
    this::syncAndAutoSave,
    true
);

NightCatalogBuilder builder = new NightCatalogBuilder();
// ... add your mod's categories ...
builder.addCategory(settings);
```
