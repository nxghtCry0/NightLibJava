---
description: Save and load catalogs, controls, keybinds, HUD placements, window geometry, and named profiles with NightConfigStore, NightStatePersistence, and NightCatalogSnapshot.
---

# Persistence & Profiles

NightLib includes a Gson-backed JSON persistence layer (`dev.nightlib.persist`) that snapshots and restores your entire UI state—card states, pins, choices, all control values, keybinds, HUD widget placements and settings, and window geometry—plus named configuration profiles.

## How Persistence Works in `NightApp`

When you build a `NightApp` with ID `"my_mod"`, it automatically:
1. Creates a `NightConfigStore("my_mod")` targeting:
   - Main config file: `<minecraft>/config/my_mod.json`
   - Profiles directory: `<minecraft>/config/my_mod-profiles/<profile>.json`
2. Calls `configStore.bind(catalog, keybinds, hudManager, navigationMemory)`.
3. Wires `autoSave` triggers onto keybind changes, card toggles, Theme Studio edits, control edits, window drag/resize completion, and screen close.
4. Calls `configStore.load()` at the end of `NightApp`'s constructor so saved values are active immediately before the player even opens the menu.

{% hint style="success" %}
Because `NightThemeStudio` controls (accent color, glass surface, layout style, sound profile, notification layout, etc.) live inside `NightCatalog` as regular `NightControl`s and `NightCard` choices, and `NightStatePersistence.apply(...)` invokes each control's `set(...)` / choice callback, your entire **Theme Studio state** is automatically saved and restored alongside your mod's own settings.
{% endhint %}

## What `NightStatePersistence` Captures & Restores

`NightStatePersistence.capture(catalog, keybinds, hudManager, navMemory)` produces a `NightCatalogSnapshot` (`schemaVersion = 2`) containing:

| Snapshot Field | Java Type | Source |
| --- | --- | --- |
| `cards` | `Map<String, Boolean>` | Enabled state of every toggleable `NightCard` |
| `pinnedCards` | `Map<String, Boolean>` | Pinned cards (`true` entries) |
| `choices` | `Map<String, Integer>` | Selected choice index for cards with `choices()` |
| `toggles` | `Map<String, Boolean>` | All `NightControl.Toggle` in `catalog` and `hudManager` element settings |
| `sliders` | `Map<String, Float>` | All `NightControl.Slider` in `catalog` and `hudManager` element settings |
| `ranges` | `Map<String, RangePair>` | All `NightControl.RangeSlider` (`low`, `high`) |
| `selects` | `Map<String, Integer>` | All `NightControl.Select` (`selectedIndex`) |
| `texts` | `Map<String, String>` | All `NightControl.Text` values |
| `colors` | `Map<String, Integer>` | All `NightControl.ColorPicker` ARGB values |
| `keybinds` | `Map<String, PersistedBind>` | Every bound key/mouse (`mouse`, `code`, `modifiers`) and non-default `mode` (`TOGGLE`/`HOLD`/`AUTO`) |
| `hudElements` | `Map<String, HudPlacement>` | Every `NightHudElement`'s `anchor`, `offsetX`, `offsetY`, `scale`, `opacity`, and `enabled` |
| `panelWidth` / `panelHeight` | `Float` | Resized panel dimensions from `NightNavigationMemory` |
| `windowOffsetX` / `windowOffsetY` | `Float` | Dragged window position offset from `NightNavigationMemory` |
| `customData` | `Map<String, String>` | Reserved map for mod-specific key-value data |

{% hint style="warning" %}
Keep every `NightControl` ID unique across **both** your `NightCatalog` and all `NightHudElement#settings()`, because both write into the same `toggles`, `sliders`, `ranges`, `selects`, `texts`, and `colors` maps in `NightCatalogSnapshot`.
{% endhint %}

## Working with `NightConfigStore` & Named Profiles

Access your app's store via `app.configStore()`:

```java
NightConfigStore store = app.configStore();

// Main config file location
Path configFile = store.mainConfigPath(); // <configDir>/my_mod.json

// Manual save / reload
store.save();
boolean loaded = store.load();

// Named profiles (stored in <configDir>/my_mod-profiles/<name>.json)
store.saveProfile("survival");
store.saveProfile("pvp-ranked");

List<String> available = store.listProfiles(); // sorted list, e.g. ["pvp-ranked", "survival"]

// Loading a profile applies it AND saves it as the active main config
boolean ok = store.loadProfile("pvp-ranked");

// Delete a profile
store.deleteProfile("survival");
```

Profile names are automatically sanitized to allow only `[a-zA-Z0-9_\- ]` (invalid characters are stripped, and blank names return `false`).

## Persisting Custom Mod Data (`customData` Hooks)

If your mod maintains extra state outside `NightCatalog` (such as a list of friend names, custom waypoint JSON, or a version flag), attach `onCaptureExtra` and `onApplyExtra` hooks to store it inside `NightCatalogSnapshot#customData`:

```java
app.configStore()
    .onCaptureExtra(snapshot -> {
        snapshot.customData.put("last_server", myState.lastServerIp);
        snapshot.customData.put("waypoint_count", String.valueOf(myState.waypoints.size()));
    })
    .onApplyExtra(snapshot -> {
        String ip = snapshot.customData.get("last_server");
        if (ip != null) {
            myState.lastServerIp = ip;
        }
    });

// Re-load once if you registered onApplyExtra after NightApp.register()
app.configStore().load();
```

{% hint style="info" %}
`NightApp`'s constructor calls `configStore.load()` before returning the `NightApp` instance. If you attach `onApplyExtra(...)` after `NightApp.builder(...).register()`, call `app.configStore().load()` once afterwards so your extra fields are hydrated from disk immediately.
{% endhint %}

## Standalone Snapshot Serialization

If you manage your own file storage or want in-memory undo/export strings (e.g., copying a config snapshot to clipboard), call `NightStatePersistence` directly:

```java
Gson gson = new GsonBuilder().setPrettyPrinting().create();

// Capture to JSON string
NightCatalogSnapshot snapshot = NightStatePersistence.capture(
    catalog, keybinds, hudManager, navigationMemory
);
String json = gson.toJson(snapshot);

// Apply from JSON string (any subsystem argument may be null)
NightCatalogSnapshot parsed = gson.fromJson(json, NightCatalogSnapshot.class);
NightStatePersistence.apply(parsed, catalog, keybinds, hudManager, navigationMemory);
```

All four subsystem arguments (`catalog`, `keybinds`, `hudManager`, `navMemory`) are null-safe in both `capture(...)` and `apply(...)`.
