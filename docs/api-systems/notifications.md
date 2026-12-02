---
description: Complete API reference for dev.nightlib.notify — NightNotificationKind, NightNotificationLayout, NightNotificationConfig, and NightNotificationOverlay.
---

# Notifications (`dev.nightlib.notify`)

The `dev.nightlib.notify` package renders animated, glass-styled toast notifications with icons, tag pills, optional subtitles, and a countdown progress bar. A single `NightNotificationOverlay` instance can render onto the full-screen in-game HUD (`renderHud`) and seamlessly switch to compact rendering inside a `NightScreen` window (`renderInsidePanel`) so toasts remain visible without overlapping twice.

---

## `NightNotificationKind`

```java
package dev.nightlib.notify;

public enum NightNotificationKind
```

Semantic category assigned to each notification entry. Controls the toast's icon badge tint, top glass rim blend, tag pill tint, title gradient mix, and bottom lifetime progress bar color.

### Enum Constants

| Constant | Resolved Status Color (`NightTheme`) | Typical Tag | Intended Usage |
| :--- | :--- | :--- | :--- |
| `ENABLED` | `theme.accentColor()` | `"ON"` | Module or toggle turned on (deduplicated with `DISABLED` when `dedupeToggle` is `true`). |
| `DISABLED` | `theme.dangerColor()` | `"OFF"` | Module or toggle turned off (uses a softer `0.35f` top rim tint instead of `0.55f`). |
| `ACTION` | `theme.secondaryAccentColor()` | Custom | One-shot action confirmation or command trigger. |
| `INFO` | `theme.accentColor()` | `"INFO"` | General informational notice (`pushInfo`). |
| `WARNING` | `theme.warningColor()` | `"WARN"` | Recoverable warning (`pushWarning`). |
| `ERROR` | `theme.dangerColor()` | `"ERR"` | Failure or error alert (`pushError`). |

---

## `NightNotificationLayout`

```java
package dev.nightlib.notify;

public enum NightNotificationLayout
```

Controls screen placement, stacking direction, and card density when rendering on the full-screen HUD via `NightNotificationOverlay#renderHud(GuiGraphicsExtractor)`.

### Enum Constants

| Ordinal | Constant | `displayName()` | Anchor Corner / Position | Card Size (GUI px) | Stack Direction | Subtitle Shown |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `0` | `BOTTOM_RIGHT` | `"Bottom Right"` | Bottom-right (`14px` margin) | `190.0f × 34.0f` | Bottom-up | Yes |
| `1` | `TOP_RIGHT` | `"Top Right"` | Top-right (`14px` margin) | `190.0f × 34.0f` | Top-down | Yes |
| `2` | `TOP_LEFT` | `"Top Left"` | Top-left (`14px` margin) | `190.0f × 34.0f` | Top-down | Yes |
| `3` | `BOTTOM_LEFT` | `"Bottom Left"` | Bottom-left (`14px` margin) | `190.0f × 34.0f` | Bottom-up | Yes |
| `4` | `CENTER` | `"Centre"` | Horizontally centered, `50px` above bottom | `190.0f × 34.0f` | Bottom-up | Yes |
| `5` | `COMPACT` | `"Compact"` | Bottom-right (`14px` margin) | `158.0f × 26.0f` | Bottom-up | No |

### Methods

| Method | Return Type | Description |
| :--- | :--- | :--- |
| `displayName()` | `String` | Returns the UI display label (note British spelling `"Centre"` for `CENTER`). |
| `fromIndex(int index)` | `static NightNotificationLayout` | Returns the enum constant at ordinal `index`, or `BOTTOM_RIGHT` if `index` is out of range. |

{% hint style="info" %}
When rendered inside a `NightScreen` via `renderInsidePanel(graphics, panelW, panelH, panelAlpha)`, notifications always use compact bottom-right geometry (`164.0f × 28.0f`, `12.0f` inset margins, no subtitle line) regardless of the configured HUD `NightNotificationLayout`.
{% endhint %}

---

## `NightNotificationConfig`

```java
package dev.nightlib.notify;

public record NightNotificationConfig(
    BooleanSupplier enabled,
    Supplier<NightNotificationLayout> layout,
    DoubleSupplier durationSeconds,
    Supplier<NightTheme> theme,
    NightSoundSink sounds,
    Predicate<Screen> suppressHudForScreen
)
```

Reactive configuration record evaluated dynamically by `NightNotificationOverlay` on each push and render pass.

### Record Components & Compact Constructor Validation

| Component | Type | Null Handling | Default (`defaults()`) |
| :--- | :--- | :--- | :--- |
| `enabled` | `BooleanSupplier` | Required (`Objects.requireNonNull`) | `() -> true` |
| `layout` | `Supplier<NightNotificationLayout>` | Required (`Objects.requireNonNull`) | `() -> NightNotificationLayout.BOTTOM_RIGHT` |
| `durationSeconds` | `DoubleSupplier` | Required (`Objects.requireNonNull`) | `() -> 2.2` |
| `theme` | `Supplier<NightTheme>` | Required (`Objects.requireNonNull`) | `NightThemeContext::current` |
| `sounds` | `NightSoundSink` | Nullable; defaults to `NightSoundSink.SILENT` | `NightSoundSink.SILENT` |
| `suppressHudForScreen` | `Predicate<Screen>` | Nullable; defaults to `s -> false` | `s -> false` |

### Static Factory

| Method | Return Type | Description |
| :--- | :--- | :--- |
| `defaults()` | `static NightNotificationConfig` | Returns a default config enabled at `BOTTOM_RIGHT` for `2.2` seconds using `NightThemeContext::current`, `NightSoundSink.SILENT`, and no screen suppression. |

{% hint style="success" %}
`NightApp` automatically sets `suppressHudForScreen` to `scr -> scr instanceof NightScreen` because `NightScreen#extractRenderState` calls `notifications.renderInsidePanel(...)` inside the scaled panel coordinate space. If you create a standalone `NightNotificationOverlay` and attach it to a `NightUiConfig`, mirror that predicate to prevent double rendering while your screen is open.
{% endhint %}

---

## `NightNotificationOverlay`

```java
package dev.nightlib.notify;

public final class NightNotificationOverlay
```

Manages a thread-safe (`CopyOnWriteArrayList`) queue of active toast entries and renders them with exponential slide/stack animations.

### Nested Class: `NightNotificationOverlay.Entry`

```java
public static final class Entry
```

Represents a single active notification in the stack.

#### Constructor

```java
public Entry(
    long id,
    String title,
    String tag,
    String subtitle,
    NightIcon icon,
    NightNotificationKind kind,
    long createdNanos,
    float durationSec
)
```

#### Public Fields

| Field | Type | Mutability | Description |
| :--- | :--- | :--- | :--- |
| `id` | `long` | `final` | Monotonically increasing notification ID starting at `1L`. |
| `title` | `String` | `final` | Primary notification heading (ellipsized to fit beside the tag pill). |
| `tag` | `String` | `final` | Short right-aligned pill label (e.g., `"ON"`, `"OFF"`, `"INFO"`, `"WARN"`, `"ERR"`). |
| `subtitle` | `String` | `final` | Secondary line rendered below `title` in non-compact layouts. |
| `icon` | `NightIcon` | `final` | Icon rendered inside the left rounded badge. Item icons (`icon.isItemIcon()`) render full-color at `0.76 * badgeSz`; vector `LucideIcon` textures render tinted with the status color at `0.56 * badgeSz`. |
| `kind` | `NightNotificationKind` | `final` | Semantic notification kind determining accent/rim color. |
| `createdNanos` | `long` | `final` | Creation timestamp from `System.nanoTime()`. |
| `durationSec` | `float` | `final` | Total lifetime in seconds (clamped to `[1.0f, 6.0f]` by `push`). |
| `animSlide` | `float` | mutable | Horizontal slide and opacity progress in `[0.0f, 1.0f]` (initial `0.0f`). |
| `animY` | `float` | mutable | Smoothed vertical Y coordinate in GUI pixels (initialized to `-1.0f` until first layout pass). |

### Constructors

| Constructor | Description |
| :--- | :--- |
| `public NightNotificationOverlay()` | Initializes the overlay with `NightNotificationConfig.defaults()`. |
| `public NightNotificationOverlay(NightNotificationConfig config)` | Initializes the overlay with `config` (falls back to `NightNotificationConfig.defaults()` if `null`). |

### Methods

| Method | Return Type | Description |
| :--- | :--- | :--- |
| `config()` | `NightNotificationConfig` | Returns the active notification configuration. |
| `setConfig(NightNotificationConfig config)` | `void` | Replaces the active configuration (ignored if `null`). |
| `hasActiveNotifications()` | `boolean` | Returns `true` when `config.enabled().getAsBoolean()` is `true` and at least one entry is queued. |
| `clear()` | `void` | Immediately removes all queued notifications. |
| `pushInfo(String title, String subtitle)` | `void` | Pushes an `INFO` notification with tag `"INFO"`, icon `LucideIcon.BELL`, and `dedupeToggle = false`. |
| `pushWarning(String title, String subtitle)` | `void` | Pushes a `WARNING` notification with tag `"WARN"`, icon `LucideIcon.DANGER`, and `dedupeToggle = false`. |
| `pushError(String title, String subtitle)` | `void` | Pushes an `ERROR` notification with tag `"ERR"`, icon `LucideIcon.DANGER`, and `dedupeToggle = false`. |
| `pushToggle(String title, String subtitle, NightIcon icon, boolean enabled)` | `void` | Pushes a toggle notification with tag `"ON"` (`ENABLED`) or `"OFF"` (`DISABLED`), icon defaulting to `LucideIcon.POWER` if `null`, and `dedupeToggle = true`. |
| `push(String title, String tag, String subtitle, NightIcon icon, NightNotificationKind kind, boolean dedupeToggle)` | `synchronized void` | Enqueues a custom notification with null-safe defaults, duration clamping, toggle deduplication, and stack-size capping. |
| `renderHud(GuiGraphicsExtractor graphics)` | `void` | Renders the notification stack onto Minecraft's scaled HUD viewport unless suppressed by `config.suppressHudForScreen().test(mc.gui.screen())`. Called automatically by `HudMixin` via `NightLibClient.renderHudOverlays(graphics)`. |
| `renderInsidePanel(GuiGraphicsExtractor graphics, float panelW, float panelH, float panelAlpha)` | `void` | Renders the stack inside a `NightScreen` panel in compact bottom-right mode multiplied by `panelAlpha`. |

### Queue, Deduplication & Animation Details

- **Disabled state**: `push(...)` returns immediately without enqueueing if `config.enabled().getAsBoolean()` is `false`. Calling `renderHud(...)` while disabled also clears any previously queued entries.
- **Duration clamping**: `config.durationSeconds().getAsDouble()` is cast to `float` and clamped to `[1.0f, 6.0f]` seconds.
- **Toggle deduplication**: When `dedupeToggle` is `true` and the pushed `kind` is `ENABLED` or `DISABLED`, any existing entry with the same `title` and kind `ENABLED`/`DISABLED` is removed before appending the new entry, preventing rapid toggle spam from filling the stack.
- **Capacity cap**: At most **5** entries are retained concurrently; pushing a new entry evicts the oldest entry (`entries.remove(0)`) while `entries.size() >= 5`.
- **Null defaults in `push(...)`**: `title` -> `""`, `tag` -> `"INFO"`, `subtitle` -> `""`, `icon` -> `LucideIcon.BELL`, `kind` -> `NightNotificationKind.INFO`.
- **Animation & exit**:
  - Newest entries render closest to the anchor edge (`gap = 6.0f`), with vertical position smoothly approaching `targetY` via `NightRender.approachExp(..., 18.0f, dt)`.
  - Horizontal slide distance is `20.0f` pixels (`0.0f` for `CENTER`). During the final `0.24f` seconds of `durationSec`, `targetSlide` ramps linearly to `0.0f` to fade and slide out.
  - A `1.4f`-tall progress bar along the bottom edge shrinks proportionally to `1.0f - (ageSec / entry.durationSec)`.
- **Audio note**: `NightNotificationOverlay#push(...)` does **not** automatically invoke `config.sounds().playNotify()`; callers (such as `NightApp`'s card toggle listener or your own event hooks) trigger sound playback explicitly so silent vs. audible notifications stay under caller control.

---

## Usage Example

```java
import dev.nightlib.NightLib;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.audio.StudioSoundSink;
import dev.nightlib.notify.NightNotificationConfig;
import dev.nightlib.notify.NightNotificationKind;
import dev.nightlib.notify.NightNotificationLayout;
import dev.nightlib.notify.NightNotificationOverlay;
import dev.nightlib.screen.NightScreen;
import dev.nightlib.theme.NightThemeContext;

StudioSoundSink sounds = new StudioSoundSink();

NightNotificationConfig notifyConfig = new NightNotificationConfig(
    () -> true,
    () -> NightNotificationLayout.TOP_RIGHT,
    () -> 2.5,
    NightThemeContext::current,
    sounds,
    screen -> screen instanceof NightScreen
);

NightNotificationOverlay notifications = new NightNotificationOverlay(notifyConfig);

// Register standalone overlay so HudMixin renders it automatically (not needed with NightApp)
NightLib.registerNotificationOverlay(notifications);

// Push built-in and custom toasts
notifications.pushInfo("Config Saved", "Saved profile to disk.");
notifications.pushToggle("Auto Sprint", "Enabled • MB4", LucideIcon.FEATHER, true);
notifications.pushWarning("Low Memory", "Texture cache reached 90% capacity.");
notifications.push("Preset Loaded", "RUN", "Switched to Night Owl", LucideIcon.SPARKLES, NightNotificationKind.ACTION, false);
sounds.playNotify();
```
