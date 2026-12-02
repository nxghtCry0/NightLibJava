---
description: Complete API reference for dev.nightlib.audio — NightSounds, NightSoundSink, StudioSoundSink, and bundled sounds.json event definitions.
---

# Audio & Sound System (`dev.nightlib.audio`)

The `dev.nightlib.audio` package defines NightLib's bundled UI sound events, a lightweight sound sink interface (`NightSoundSink`) for decoupling UI components from playback logic, and `StudioSoundSink` — a five-profile audio engine with volume scaling, toggle-chime switching, and automatic rate limiting for typing and slider scrubbing.

---

## `NightSounds`

```java
package dev.nightlib.audio;

public final class NightSounds
```

Static registry holder that registers all eight NightLib `SoundEvent`s into `BuiltInRegistries.SOUND_EVENT` as variable-range events under the `NightAssets.DEFAULT_NAMESPACE` (`"nightlib"`) namespace.

### Public Static Constants & `sounds.json` Event Table

Every constant below is `public static final SoundEvent`, registered via `SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(NightAssets.DEFAULT_NAMESPACE, name))` and backed by `src/main/resources/assets/nightlib/sounds.json` and the bundled `.ogg` files in `src/main/resources/assets/nightlib/sounds/`.

| Java Constant | Registry `Identifier` | `sounds.json` Key | Bundled Sound Asset | Typical Usage |
| :--- | :--- | :--- | :--- | :--- |
| `NightSounds.UI_CLICK` | `nightlib:ui_click` | `ui_click` | `assets/nightlib/sounds/ui_click.ogg` | Standard button and card click (`GLASS` profile). |
| `NightSounds.UI_TICK` | `nightlib:ui_tick` | `ui_tick` | `assets/nightlib/sounds/ui_tick.ogg` | Tab switches, slider scrub ticks, and `MINIMAL` profile cues. |
| `NightSounds.UI_TYPE` | `nightlib:ui_type` | `ui_type` | `assets/nightlib/sounds/ui_type.ogg` | Text-box keystroke feedback and `THOCK` profile clicks. |
| `NightSounds.MODULE_ON` | `nightlib:module_on` | `module_on` | `assets/nightlib/sounds/module_on.ogg` | Rising chime when a toggleable card or feature turns on. |
| `NightSounds.MODULE_OFF` | `nightlib:module_off` | `module_off` | `assets/nightlib/sounds/module_off.ogg` | Falling chime when a feature turns off or on error. |
| `NightSounds.NOTIFY_POP` | `nightlib:notify_pop` | `notify_pop` | `assets/nightlib/sounds/notify_pop.ogg` | Notification toast arrival and bind confirmation cue. |
| `NightSounds.GUI_OPEN` | `nightlib:gui_open` | `gui_open` | `assets/nightlib/sounds/gui_open.ogg` | `NightScreen` open whoosh/chime. |
| `NightSounds.GUI_CLOSE` | `nightlib:gui_close` | `gui_close` | `assets/nightlib/sounds/gui_close.ogg` | `NightScreen` animated close cue. |

### Methods

| Method | Return Type | Description |
| :--- | :--- | :--- |
| `init()` | `static void` | Ensures the `NightSounds` class static initializer has run (registering all 8 `SoundEvent`s into `BuiltInRegistries.SOUND_EVENT`) and marks an internal `AtomicBoolean` initialized flag. Called automatically during `NightLib#onInitialize()`. |

### `src/main/resources/assets/nightlib/sounds.json`

```json
{
  "ui_click": {
    "sounds": [
      { "name": "nightlib:ui_click" }
    ]
  },
  "ui_tick": {
    "sounds": [
      { "name": "nightlib:ui_tick" }
    ]
  },
  "ui_type": {
    "sounds": [
      { "name": "nightlib:ui_type" }
    ]
  },
  "module_on": {
    "sounds": [
      { "name": "nightlib:module_on" }
    ]
  },
  "module_off": {
    "sounds": [
      { "name": "nightlib:module_off" }
    ]
  },
  "notify_pop": {
    "sounds": [
      { "name": "nightlib:notify_pop" }
    ]
  },
  "gui_open": {
    "sounds": [
      { "name": "nightlib:gui_open" }
    ]
  },
  "gui_close": {
    "sounds": [
      { "name": "nightlib:gui_close" }
    ]
  }
}
```

{% hint style="info" %}
`NightSounds` always registers under `NightAssets.DEFAULT_NAMESPACE` (`"nightlib"`), even if you call `NightAssets.setNamespace(...)` to redirect textures or fonts.
{% endhint %}

---

## `NightSoundSink`

```java
package dev.nightlib.audio;

public interface NightSoundSink
```

Semantic audio feedback interface consumed by `NightScreen`, `NightHudEditorScreen`, `NightNotificationConfig`, and custom controls. Every method has a safe default implementation so custom implementations only need to override the cues they care about.

### Public Constant

| Constant | Type | Description |
| :--- | :--- | :--- |
| `SILENT` | `NightSoundSink` | Shared no-op instance (`new NightSoundSink() {}`) used as the fallback wherever a nullable `NightSoundSink` parameter is passed. |

### Methods

| Method | Return Type | Default Implementation | Semantic Event |
| :--- | :--- | :--- | :--- |
| `playOpen()` | `default void` | No-op | Screen opened. |
| `playClose()` | `default void` | No-op | Screen closed. |
| `playClick()` | `default void` | Calls `playClick(1.0f)` | Primary UI click at default pitch. |
| `playClick(float pitchScale)` | `default void` | No-op | UI click with custom pitch multiplier. |
| `playTab()` | `default void` | Calls `playTab(1.0f)` | Tab, category, or pill switch at default pitch. |
| `playTab(float pitchScale)` | `default void` | No-op | Tab or navigation cue with custom pitch multiplier. |
| `playSliderScrub(float normalized)` | `default void` | No-op | Continuous slider drag/scroll feedback (`normalized` in `[0.0f, 1.0f]`). |
| `playTypeKey()` | `default void` | No-op | Text input keystroke feedback. |
| `playToggle(boolean enabled)` | `default void` | No-op | Module/switch turned on (`true`) or off (`false`). |
| `playNotify()` | `default void` | No-op | Notification toast, bind assigned, or reset confirmation. |
| `playError()` | `default void` | Calls `playClick(0.75f)` | Invalid action or error feedback. |

---

## `StudioSoundSink`

```java
package dev.nightlib.audio;

public final class StudioSoundSink implements NightSoundSink
```

NightLib's built-in `NightSoundSink` implementation, wired by default into `NightApp` and configurable live from `NightThemeStudio`. Plays non-positional UI sound instances via `Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume))`.

### Nested Enum: `StudioSoundSink.Profile`

```java
public enum Profile {
    GLASS,
    THOCK,
    MINIMAL,
    VANILLA,
    MUTED;

    public static Profile fromIndex(int index)
}
```

| Ordinal | Constant | Character |
| :--- | :--- | :--- |
| `0` | `GLASS` | Default NightLib glass soundset (`UI_CLICK`, `UI_TICK`, `UI_TYPE`, `MODULE_ON/OFF`, `NOTIFY_POP`, `GUI_OPEN/CLOSE`). |
| `1` | `THOCK` | Uses deeper `UI_TYPE` clicks (`0.96f`) and lower-pitched toggle chimes (`0.88f` / `0.86f`). |
| `2` | `MINIMAL` | Subtle, restrained `UI_TICK` cues across all interactions. |
| `3` | `VANILLA` | Uses Minecraft's `SoundEvents.UI_BUTTON_CLICK` exclusively (silent on `playOpen()`). |
| `4` | `MUTED` | Silences all cues regardless of `isEnabled()` and `getVolume()`. |

`Profile.fromIndex(int index)` returns the matching enum value or `Profile.GLASS` if `index` is out of bounds.

### Constructor & Configuration Methods

All configuration fields are `volatile` for safe visibility across threads.

| Member | Return Type | Default | Constraints / Notes |
| :--- | :--- | :--- | :--- |
| `public StudioSoundSink()` | `StudioSoundSink` | — | Creates a sink with `enabled = true`, `volume = 1.0f`, `toggleChimes = true`, `profile = Profile.GLASS`. |
| `isEnabled()` / `setEnabled(boolean enabled)` | `boolean` / `void` | `true` | Master audio enable toggle. |
| `getVolume()` / `setVolume(float volume)` | `float` / `void` | `1.0f` | Master volume gain multiplier, clamped to `[0.0f, 1.5f]`. Playback is skipped when effective gain `<= 0.01f`. |
| `isToggleChimes()` / `setToggleChimes(boolean toggleChimes)` | `boolean` / `void` | `true` | When `false`, `playToggle(on)` delegates to `playClick(on ? 1.12f : 0.92f)` instead of playing profile toggle chimes. |
| `getProfile()` / `setProfile(Profile profile)` | `Profile` / `void` | `Profile.GLASS` | Selects the active audio profile (`null` falls back to `Profile.GLASS`). |

### Playback Mechanics & Rate Limiting

- **Gain & clamping**: Every emitted sound computes `vol = Math.clamp(baseVolume * gain, 0.02f, 2.0f)` and clamps `pitch` to `[0.5f, 2.0f]`. Playback is safely skipped if `gain <= 0.01f`, `Minecraft.getInstance() == null`, or `getSoundManager() == null`.
- **Slider scrub throttling**: `playSliderScrub(float normalized)` enforces a **40 ms** minimum interval (`System.currentTimeMillis() - lastSliderTickMs < 40L`). When triggered, it always emits `NightSounds.UI_TICK` (unless `MUTED` or disabled via `masterGain()`) at pitch `0.86f + clamp(normalized, 0.0f, 1.0f) * 0.36f` and base volume `0.38f`.
- **Keystroke throttling & jitter**: `playTypeKey()` enforces a **24 ms** minimum interval and adds random pitch jitter in `[-0.06f, +0.06f]` (`(ThreadLocalRandom.current().nextFloat() - 0.5f) * 0.12f`).

### Profile Dispatch Matrix

Every entry below lists `SoundEvent (pitch, baseVolume)` per `Profile` (`MUTED` is always silent):

| Method | `GLASS` | `THOCK` | `MINIMAL` | `VANILLA` |
| :--- | :--- | :--- | :--- | :--- |
| `playOpen()` | `GUI_OPEN` (`1.0f`, `0.62f`) | `GUI_OPEN` (`1.0f`, `0.62f`) | `UI_TICK` (`1.15f`, `0.52f`) | *(silent)* |
| `playClose()` | `GUI_CLOSE` (`1.0f`, `0.58f`) | `GUI_CLOSE` (`1.0f`, `0.58f`) | `UI_TICK` (`0.88f`, `0.48f`) | `UI_BUTTON_CLICK` (`0.92f`, `0.20f`) |
| `playClick(p)` | `UI_CLICK` (`p`, `0.78f`) | `UI_TYPE` (`0.96f * p`, `0.72f`) | `UI_TICK` (`1.02f * p`, `0.55f`) | `UI_BUTTON_CLICK` (`p`, `0.25f`) |
| `playTab(p)` | `UI_TICK` (`p`, `0.68f`) | `UI_TICK` (`p`, `0.68f`) | `UI_TICK` (`p`, `0.68f`) | `UI_BUTTON_CLICK` (`1.12f * p`, `0.20f`) |
| `playSliderScrub(n)` | `UI_TICK` (`0.86f + 0.36f * n`, `0.38f`) | `UI_TICK` (`0.86f + 0.36f * n`, `0.38f`) | `UI_TICK` (`0.86f + 0.36f * n`, `0.38f`) | `UI_TICK` (`0.86f + 0.36f * n`, `0.38f`) |
| `playTypeKey()` | `UI_TYPE` (`1.0f ± 0.06f`, `0.62f`) | `UI_TYPE` (`1.0f ± 0.06f`, `0.62f`) | `UI_TICK` (`1.08f ± 0.06f`, `0.42f`) | `UI_BUTTON_CLICK` (`1.35f ± 0.06f`, `0.14f`) |
| `playToggle(true)` *(chimes on)* | `MODULE_ON` (`1.0f`, `0.76f`) | `MODULE_ON` (`0.88f`, `0.68f`) | `UI_TICK` (`1.24f`, `0.64f`) | `UI_BUTTON_CLICK` (`1.20f`, `0.26f`) |
| `playToggle(false)` *(chimes on)* | `MODULE_OFF` (`1.0f`, `0.76f`) | `MODULE_OFF` (`0.86f`, `0.68f`) | `UI_TICK` (`0.84f`, `0.64f`) | `UI_BUTTON_CLICK` (`0.90f`, `0.26f`) |
| `playNotify()` | `NOTIFY_POP` (`1.0f`, `0.72f`) | `NOTIFY_POP` (`1.0f`, `0.72f`) | `UI_TICK` (`1.28f`, `0.62f`) | `UI_BUTTON_CLICK` (`1.25f`, `0.25f`) |
| `playError()` | `MODULE_OFF` (`0.78f`, `0.68f`) | `MODULE_OFF` (`0.78f`, `0.68f`) | `MODULE_OFF` (`0.78f`, `0.68f`) | `UI_BUTTON_CLICK` (`0.65f`, `0.30f`) |

---

## Usage Example

```java
import dev.nightlib.audio.NightSoundSink;
import dev.nightlib.audio.NightSounds;
import dev.nightlib.audio.StudioSoundSink;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

// 1. Configure a StudioSoundSink for a NightApp or NightUiConfig
StudioSoundSink sounds = new StudioSoundSink();
sounds.setProfile(StudioSoundSink.Profile.THOCK);
sounds.setVolume(0.85f);
sounds.setToggleChimes(true);
sounds.playOpen();

// 2. Play a bundled NightSounds SoundEvent directly via Minecraft's SoundManager
Minecraft.getInstance().getSoundManager().play(
    SimpleSoundInstance.forUI(NightSounds.NOTIFY_POP, 1.0f, 0.7f)
);

// 3. Implement a lightweight custom NightSoundSink
NightSoundSink clickOnlySink = new NightSoundSink() {
    @Override
    public void playClick(float pitchScale) {
        Minecraft.getInstance().getSoundManager().play(
            SimpleSoundInstance.forUI(NightSounds.UI_CLICK, pitchScale, 0.5f)
        );
    }
};
```
