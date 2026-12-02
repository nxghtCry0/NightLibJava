---
description: API reference for NightStatePersistence, NightConfigStore, and NightCatalogSnapshot.
---

# Persistence

The `dev.nightlib.persist` package provides lossless JSON serialization and named profile management for catalogs, controls, keybinds, HUD placements, HUD element settings, window geometry, and custom mod data.

---

## `NightStatePersistence`

**Package:** `dev.nightlib.persist`  
**Declaration:** `public final class NightStatePersistence`

Stateless utility class (private constructor) that converts live NightLib state to and from a `NightCatalogSnapshot`. Every parameter in both `capture(...)` and `apply(...)` is null-safe, allowing standalone use with any subset of subsystems.

### Methods

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `capture(NightCatalog catalog, NightKeybindManager keybinds, NightHudManager hudManager, NightNavigationMemory navMemory)` | `static NightCatalogSnapshot` | Creates a new `NightCatalogSnapshot` populated from all non-null subsystems. |
| `apply(NightCatalogSnapshot snap, NightCatalog catalog, NightKeybindManager keybinds, NightHudManager hudManager, NightNavigationMemory navMemory)` | `static void` | Restores state from `snap` into all non-null subsystems. Immediate no-op if `snap == null`. |

### Exact `capture(...)` Behavior

1. **`catalog` (if non-null):**
   * Cards: stores toggleable cards in `snap.cards`, pinned cards (`true` only) in `snap.pinnedCards`, and cards with non-empty `choices()` in `snap.choices`.
   * Controls: stores all `Toggle` → `toggles`, `Slider` → `sliders`, `RangeSlider` → `ranges`, `Select` → `selects`, `Text` → `texts`, and `ColorPicker` → `colors`.
2. **`keybinds` (if non-null):**
   * Merges key sets from `keybinds.snapshotBinds()` and `keybinds.snapshotModes()`.
   * For every ID that is either bound (`b.isBound()`) or has an explicit mode entry, writes a `PersistedBind(b.isMouse(), b.code(), b.modifiers(), mode.name())` into `snap.keybinds`.
3. **`hudManager` (if non-null):**
   * For each `NightHudElement`, writes a `HudPlacement` into `snap.hudElements`.
   * Iterates `elem.settings()` and stores any `Toggle`, `Slider`, `RangeSlider`, `Select`, `Text`, or `ColorPicker` settings into the same top-level snapshot control maps (`toggles`, `sliders`, `ranges`, `selects`, `texts`, `colors`).
4. **`navMemory` (if non-null):**
   * Writes `panelWidth` when `customPanelWidth() > 0f`, `panelHeight` when `customPanelHeight() > 0f`, and always writes `windowOffsetX` and `windowOffsetY`.

### Exact `apply(...)` Behavior

1. **`catalog` (if non-null):**
   * `snap.cards`: for each matching toggleable card with non-null value, calls `setEnabledInternal(val)`, snaps `card.animToggle`, and invokes `card.onToggleChanged().accept(val)` if present.
   * `snap.pinnedCards`: iterates **all** cards in `catalog.allCards()` and calls `card.setPinned(Boolean.TRUE.equals(snap.pinnedCards.get(card.id())))` (unpinning cards absent from `snap.pinnedCards`).
   * `snap.toggles`, `snap.sliders`, `snap.ranges`, `snap.selects`, `snap.texts`, `snap.colors`: restores each matching control via its mutator (`set`, `setRange(..., true)`, `select`) and snaps `animToggle` / `animNorm` / `animLowNorm` / `animHighNorm`.
   * `snap.choices`: calls `catalog.setChoice(id, choiceIdx, false)` (without animation).
2. **`keybinds` (if non-null and `snap.keybinds != null`):**
   * Builds `loadedBinds` (entries with `pb.code >= 0`) and `loadedModes` (via `BindMode.fromName(pb.mode)`), then calls `keybinds.loadBinds(loadedBinds, loadedModes)`.
3. **`hudManager` (if non-null):**
   * Restores anchor (`NightHudAnchor.fromName(hp.anchor)`), `offsetX`, `offsetY`, `scale`, `opacity` (`1.0f` if `null`), and `enabled` on matching `NightHudElement` instances.
   * Restores each HUD element's `settings()` controls from `snap.toggles`, `snap.sliders`, `snap.ranges`, `snap.selects`, `snap.texts`, and `snap.colors`.
4. **`navMemory` (if non-null):**
   * Restores `customPanelWidth` only when `snap.panelWidth > 200f`, `customPanelHeight` only when `snap.panelHeight > 160f`, and restores `windowOffsetX` / `windowOffsetY` when non-null.

{% hint style="warning" %}
Because HUD element settings are stored in the same top-level snapshot maps (`toggles`, `sliders`, etc.) as catalog controls, keep control IDs unique across your `NightCatalog` and `NightHudElement` settings.
{% endhint %}

---

## `NightConfigStore`

**Package:** `dev.nightlib.persist`  
**Declaration:** `public final class NightConfigStore`

Disk-backed JSON configuration and named profile manager using pretty-printed Gson. Resolves file paths inside Fabric's config directory (`FabricLoader.getInstance().getConfigDir()`):

* **Main config file:** `<configDir>/<appId>.json`
* **Profiles directory:** `<configDir>/<appId>-profiles/<profileName>.json`

### Constructor

| Signature | Behavior |
| :--- | :--- |
| `NightConfigStore(String appId)` | Trims `appId`; if `null` or blank, falls back to `"nightlib-app"`. |

### Methods

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `bind(NightCatalog catalog, NightKeybindManager keybinds, NightHudManager hudManager, NightNavigationMemory navMemory)` | `NightConfigStore` | Attaches the four live subsystem references used by `save()` / `load()` and returns `this`. |
| `onCaptureExtra(Consumer<NightCatalogSnapshot> hook)` | `NightConfigStore` | Registers a callback executed after `NightStatePersistence.capture(...)` and before writing JSON (ideal for populating `snap.customData`). Returns `this`. |
| `onApplyExtra(Consumer<NightCatalogSnapshot> hook)` | `NightConfigStore` | Registers a callback executed after `NightStatePersistence.apply(...)` when reading JSON. Returns `this`. |
| `mainConfigPath()` | `Path` | Returns the resolved `Path` to `<configDir>/<appId>.json`. |
| `save()` | `synchronized void` | Captures state, runs `onCaptureExtra`, creates parent directories if needed, and writes pretty-printed JSON to `mainConfigPath`. Swallows I/O exceptions silently. |
| `load()` | `synchronized boolean` | Reads and applies `mainConfigPath`, then invokes `onApplyExtra`. Returns `true` on success, `false` if missing, null, or malformed. |
| `saveProfile(String profileName)` | `synchronized boolean` | Sanitizes `profileName` and writes a snapshot to `<profilesDir>/<clean>.json`. Returns `false` if the sanitized name is empty or writing fails. |
| `loadProfile(String profileName)` | `synchronized boolean` | Sanitizes `profileName`, loads `<profilesDir>/<clean>.json`, and—if loading succeeded—immediately calls `save()` so the loaded profile becomes the active main config. |
| `deleteProfile(String profileName)` | `synchronized boolean` | Sanitizes `profileName` and deletes `<profilesDir>/<clean>.json` via `Files.deleteIfExists`. Returns `false` if name is empty, file did not exist, or an `IOException` occurred. |
| `listProfiles()` | `List<String>` | Lists all `.json` files in `profilesDir`, strips the `.json` suffix, sorts alphabetically (`Collections.sort`), and returns the list (returns `List.of()` if the directory does not exist). |

{% hint style="info" %}
**Profile Name Sanitization**  
`saveProfile`, `loadProfile`, and `deleteProfile` sanitize names with `name.trim().replaceAll("[^a-zA-Z0-9_\\- ]", "").trim()`. Characters outside ASCII letters, digits, `_`, `-`, and spaces are stripped, preventing path traversal.
{% endhint %}

### Usage Example

```java
import dev.nightlib.persist.NightConfigStore;

import java.util.List;

NightConfigStore store = app.configStore();

// Persist extra mod-specific metadata alongside NightLib's built-in state:
store.onCaptureExtra(snap -> snap.customData.put("lastPreset", currentPresetName));
store.onApplyExtra(snap -> {
    if (snap.customData != null && snap.customData.containsKey("lastPreset")) {
        currentPresetName = snap.customData.get("lastPreset");
    }
});

// Profile management:
store.saveProfile("PvP Setup");
List<String> available = store.listProfiles();
store.loadProfile("PvP Setup");
```

---

## `NightCatalogSnapshot`

**Package:** `dev.nightlib.persist`  
**Declaration:** `public final class NightCatalogSnapshot`

Mutable Gson-serializable DTO holding the full state schema persisted by `NightConfigStore`.

### Public Fields

| Field | Type | Default Value | Description |
| :--- | :--- | :--- | :--- |
| `schemaVersion` | `public int` | `2` | Snapshot format version. |
| `cards` | `public Map<String, Boolean>` | `new LinkedHashMap<>()` | Toggleable card ID → enabled state. |
| `pinnedCards` | `public Map<String, Boolean>` | `new LinkedHashMap<>()` | Pinned card ID → `true`. |
| `choices` | `public Map<String, Integer>` | `new LinkedHashMap<>()` | Card ID → selected choice index. |
| `toggles` | `public Map<String, Boolean>` | `new LinkedHashMap<>()` | Toggle control ID → boolean value (catalog + HUD settings). |
| `sliders` | `public Map<String, Float>` | `new LinkedHashMap<>()` | Slider control ID → float value (catalog + HUD settings). |
| `ranges` | `public Map<String, RangePair>` | `new LinkedHashMap<>()` | RangeSlider control ID → `{ low, high }`. |
| `selects` | `public Map<String, Integer>` | `new LinkedHashMap<>()` | Select control ID → selected option index. |
| `texts` | `public Map<String, String>` | `new LinkedHashMap<>()` | Text control ID → string value. |
| `colors` | `public Map<String, Integer>` | `new LinkedHashMap<>()` | ColorPicker control ID → packed ARGB int. |
| `keybinds` | `public Map<String, PersistedBind>` | `new LinkedHashMap<>()` | Target ID → persisted key/mouse bind and mode. |
| `hudElements` | `public Map<String, HudPlacement>` | `new LinkedHashMap<>()` | HUD element ID → anchor, offsets, scale, opacity, enabled. |
| `customData` | `public Map<String, String>` | `new LinkedHashMap<>()` | Free-form key/value map for `onCaptureExtra` / `onApplyExtra` hooks. |
| `panelWidth` | `public Float` | `null` | Saved custom `NightScreen` width (restored only if `> 200f`). |
| `panelHeight` | `public Float` | `null` | Saved custom `NightScreen` height (restored only if `> 160f`). |
| `windowOffsetX` | `public Float` | `null` | Saved horizontal window drag offset. |
| `windowOffsetY` | `public Float` | `null` | Saved vertical window drag offset. |

### Nested DTO Classes

#### `RangePair`

**Declaration:** `public static final class RangePair`

* **Constructors:** `public RangePair()`, `public RangePair(float low, float high)`
* **Fields:** `public float low`, `public float high`

#### `PersistedBind`

**Declaration:** `public static final class PersistedBind`

* **Constructors:** `public PersistedBind()`, `public PersistedBind(boolean mouse, int code, int modifiers, String mode)`
* **Fields:**

| Field | Type | Default |
| :--- | :--- | :--- |
| `mouse` | `public boolean` | `false` |
| `code` | `public int` | `-1` |
| `modifiers` | `public int` | `0` |
| `mode` | `public String` | `"TOGGLE"` |

#### `HudPlacement`

**Declaration:** `public static final class HudPlacement`

* **Constructors:** `public HudPlacement()`, `public HudPlacement(String anchor, float offsetX, float offsetY, float scale, float opacity, boolean enabled)`
* **Fields:**

| Field | Type | Default |
| :--- | :--- | :--- |
| `anchor` | `public String` | `"TOP_LEFT"` |
| `offsetX` | `public float` | `0.0f` |
| `offsetY` | `public float` | `0.0f` |
| `scale` | `public float` | `1.0f` |
| `opacity` | `public Float` | `1.0f` |
| `enabled` | `public boolean` | `true` |
