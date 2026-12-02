---
description: Complete API reference for NightAssets, NightIcon, and all 51 bundled LucideIcon textures in dev.nightlib.asset.
---

# Assets & Icons

Package: `dev.nightlib.asset`

This package centralizes resource-namespace resolution (`NightAssets`), defines the unified 2D-texture and 3D-item icon abstraction (`NightIcon`), and ships 51 pre-bundled monochrome Lucide icons (`LucideIcon`).

---

## `NightAssets`

```java
public final class NightAssets
```

Global namespace and resource-path registry used by `LucideIcon` and `SatoshiFont`. All mutable path fields are `volatile` for safe cross-thread reads.

### Constant

| Constant | Type | Value |
| --- | --- | --- |
| `DEFAULT_NAMESPACE` | `public static final String` | `"nightlib"` |

### Public Static Methods

| Signature | Return Type | Default / Behavior |
| --- | --- | --- |
| `public static String namespace()` | `String` | Returns the active namespace (defaults to `"nightlib"`). |
| `public static void setNamespace(String newNamespace)` | `void` | Updates the namespace (trimmed) when `newNamespace` is non-null and non-blank. |
| `public static void setFontPaths(String atlasTexturePath, String metricsDataPath)` | `void` | Overrides relative font paths (defaults: `"textures/gui/font/satoshi_atlas.png"` and `"gui_data/satoshi_metrics.json"`). Ignores null/blank arguments independently. Call `SatoshiFont.reloadMetrics()` afterward to refresh cached metrics. |
| `public static Identifier id(String path)` | `Identifier` | Requires non-null `path` and returns `Identifier.fromNamespaceAndPath(namespace, path)`. |
| `public static Identifier fontAtlasTexture()` | `Identifier` | Returns `id(fontAtlasPath)` (default: `nightlib:textures/gui/font/satoshi_atlas.png`). |
| `public static String fontAtlasClasspath()` | `String` | Returns `"/assets/" + namespace + "/" + fontAtlasPath` (default: `"/assets/nightlib/textures/gui/font/satoshi_atlas.png"`). |
| `public static String fontMetricsClasspath()` | `String` | Returns `"/assets/" + namespace + "/" + fontMetricsResourcePath` (default: `"/assets/nightlib/gui_data/satoshi_metrics.json"`). |
| `public static Identifier iconTexture(String fileName)` | `Identifier` | Returns `id("textures/gui/icons/" + fileName + ".png")`. |

### Usage Example

```java
import dev.nightlib.asset.NightAssets;
import dev.nightlib.render.SatoshiFont;
import net.minecraft.resources.Identifier;

Identifier atlas = NightAssets.fontAtlasTexture(); // nightlib:textures/gui/font/satoshi_atlas.png
Identifier icon = NightAssets.iconTexture("sparkles"); // nightlib:textures/gui/icons/sparkles.png

// Optional custom font override:
// NightAssets.setFontPaths("textures/gui/font/custom_atlas.png", "gui_data/custom_metrics.json");
// SatoshiFont.reloadMetrics();
```

---

## `NightIcon`

```java
public interface NightIcon
```

Unified icon interface accepted by categories, tabs, cards, choices, controls, notifications, HUD elements, and `NightRender.drawIcon(...)`. Supports both flat monochrome/colored PNG textures (`TextureIcon`, `LucideIcon`) and live 3D Minecraft items/blocks (`ItemStackIcon`).

### Interface Methods

| Signature | Return Type | Default / Behavior |
| --- | --- | --- |
| `Identifier texture()` | `Identifier` | Returns the texture `Identifier` for textured icons (for `ItemStackIcon`, returns `LucideIcon.CUBOID.texture()` as fallback). |
| `default ItemStack itemStack()` | `ItemStack` | Returns `ItemStack.EMPTY` for texture icons; supplies the live `ItemStack` for item icons. |
| `default Identifier blockOrItemId()` | `Identifier` | Returns `null` for texture icons, or the registry `Identifier` for item/block icons. |
| `default int fallbackColor()` | `int` | Returns `0xFF2AA8FF` by default; used by `BlockIconRenderer` if the item stack is empty. |
| `default boolean isItemIcon()` | `boolean` | Returns `false` for texture icons and `true` for `ItemStackIcon`. |

### Static Factory Methods

| Signature | Return Type | Description |
| --- | --- | --- |
| `static NightIcon of(Identifier texture)` | `NightIcon` | Wraps an arbitrary Minecraft texture `Identifier` in a `TextureIcon` (non-null). |
| `static NightIcon of(String namespace, String path)` | `NightIcon` | Convenience factory calling `Identifier.fromNamespaceAndPath(namespace, path)`. |
| `static NightIcon ofItem(Item item)` | `NightIcon` | Creates an `ItemStackIcon` supplying `new ItemStack(item)` with `BuiltInRegistries.ITEM.getKey(item)` and fallback color `0xFF2AA8FF`. |
| `static NightIcon ofBlock(Block block, int fallbackColor)` | `NightIcon` | Creates an `ItemStackIcon` supplying `new ItemStack(block.asItem())` with `BuiltInRegistries.BLOCK.getKey(block)` and custom `fallbackColor`. |
| `static NightIcon ofStack(Supplier<ItemStack> supplier, Identifier id, int fallbackColor)` | `NightIcon` | Creates a dynamic `ItemStackIcon` evaluated from `supplier` on each render (useful for enchanted, dyed, or component-bearing `ItemStack`s; null results coerce to `ItemStack.EMPTY`). |

### Nested Records

| Record | Definition | Notes |
| --- | --- | --- |
| `NightIcon.TextureIcon` | `record TextureIcon(Identifier texture) implements NightIcon` | Uses all default methods (`isItemIcon() == false`). |
| `NightIcon.ItemStackIcon` | `record ItemStackIcon(Supplier<ItemStack> stackSupplier, Identifier resourceId, int fallbackColor) implements NightIcon` | Overrides `texture()` (`LucideIcon.CUBOID.texture()`), `itemStack()` (null-safe), `blockOrItemId()` (`resourceId`), and `isItemIcon()` (`true`). |

### Usage Example

```java
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.asset.NightIcon;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

NightIcon bundled = LucideIcon.COMPASS;
NightIcon customTex = NightIcon.of("mymod", "textures/gui/logo.png");
NightIcon swordItem = NightIcon.ofItem(Items.DIAMOND_SWORD);
NightIcon emeraldBlock = NightIcon.ofBlock(Blocks.EMERALD_BLOCK, 0xFF2ED89A);
NightIcon dynamicStack = NightIcon.ofStack(
    () -> new ItemStack(Items.NETHER_STAR),
    null,
    0xFFE5EEFF
);
```

---

## `LucideIcon`

```java
public enum LucideIcon implements NightIcon
```

51 bundled 64×64 monochrome white Lucide icons (designed for arbitrary ARGB tinting via `NightRender.drawIcon`). Every single icon ships with both `<fileName>.png` and `<fileName>.png.mcmeta` (`{"texture": {"blur": true, "clamp": true}}`) under `src/main/resources/assets/nightlib/textures/gui/icons/`.

### Methods

| Signature | Return Type | Description |
| --- | --- | --- |
| `public String fileName()` | `String` | Returns the base filename (without `.png` extension). |
| `public Identifier texture()` | `Identifier` | Implements `NightIcon`. Returns `NightAssets.iconTexture(fileName)`. |

{% hint style="warning" %}
Notice two constants whose `fileName()` differs from their enum constant name: `X_CLOSE` maps to `"x"` (`x.png`) and `DANGER` maps to `"triangle_alert"` (`triangle_alert.png`).
{% endhint %}

### Complete `LucideIcon` Catalog (All 51 Bundled Icons)

| # | Enum Constant | `fileName()` | Resolved `Identifier` (default namespace) | Resource File Path |
| --- | --- | --- | --- | --- |
| 1 | `PORTAL_ARROW` | `"portal_arrow"` | `nightlib:textures/gui/icons/portal_arrow.png` | `assets/nightlib/textures/gui/icons/portal_arrow.png` |
| 2 | `CROSSHAIR` | `"crosshair"` | `nightlib:textures/gui/icons/crosshair.png` | `assets/nightlib/textures/gui/icons/crosshair.png` |
| 3 | `LOG_IN` | `"log_in"` | `nightlib:textures/gui/icons/log_in.png` | `assets/nightlib/textures/gui/icons/log_in.png` |
| 4 | `USER` | `"user"` | `nightlib:textures/gui/icons/user.png` | `assets/nightlib/textures/gui/icons/user.png` |
| 5 | `EYE` | `"eye"` | `nightlib:textures/gui/icons/eye.png` | `assets/nightlib/textures/gui/icons/eye.png` |
| 6 | `PALETTE` | `"palette"` | `nightlib:textures/gui/icons/palette.png` | `assets/nightlib/textures/gui/icons/palette.png` |
| 7 | `SETTINGS` | `"settings"` | `nightlib:textures/gui/icons/settings.png` | `assets/nightlib/textures/gui/icons/settings.png` |
| 8 | `POWER` | `"power"` | `nightlib:textures/gui/icons/power.png` | `assets/nightlib/textures/gui/icons/power.png` |
| 9 | `SEARCH` | `"search"` | `nightlib:textures/gui/icons/search.png` | `assets/nightlib/textures/gui/icons/search.png` |
| 10 | `SAVE` | `"save"` | `nightlib:textures/gui/icons/save.png` | `assets/nightlib/textures/gui/icons/save.png` |
| 11 | `CHECK` | `"check"` | `nightlib:textures/gui/icons/check.png` | `assets/nightlib/textures/gui/icons/check.png` |
| 12 | `MOVE_DIAGONAL` | `"move_diagonal"` | `nightlib:textures/gui/icons/move_diagonal.png` | `assets/nightlib/textures/gui/icons/move_diagonal.png` |
| 13 | `FOCUS` | `"focus"` | `nightlib:textures/gui/icons/focus.png` | `assets/nightlib/textures/gui/icons/focus.png` |
| 14 | `ZAP` | `"zap"` | `nightlib:textures/gui/icons/zap.png` | `assets/nightlib/textures/gui/icons/zap.png` |
| 15 | `BOX` | `"box"` | `nightlib:textures/gui/icons/box.png` | `assets/nightlib/textures/gui/icons/box.png` |
| 16 | `WIND` | `"wind"` | `nightlib:textures/gui/icons/wind.png` | `assets/nightlib/textures/gui/icons/wind.png` |
| 17 | `FEATHER` | `"feather"` | `nightlib:textures/gui/icons/feather.png` | `assets/nightlib/textures/gui/icons/feather.png` |
| 18 | `FOOTPRINTS` | `"footprints"` | `nightlib:textures/gui/icons/footprints.png` | `assets/nightlib/textures/gui/icons/footprints.png` |
| 19 | `SHIELD` | `"shield"` | `nightlib:textures/gui/icons/shield.png` | `assets/nightlib/textures/gui/icons/shield.png` |
| 20 | `SPARKLES` | `"sparkles"` | `nightlib:textures/gui/icons/sparkles.png` | `assets/nightlib/textures/gui/icons/sparkles.png` |
| 21 | `SUN` | `"sun"` | `nightlib:textures/gui/icons/sun.png` | `assets/nightlib/textures/gui/icons/sun.png` |
| 22 | `LAYERS` | `"layers"` | `nightlib:textures/gui/icons/layers.png` | `assets/nightlib/textures/gui/icons/layers.png` |
| 23 | `COMPASS` | `"compass"` | `nightlib:textures/gui/icons/compass.png` | `assets/nightlib/textures/gui/icons/compass.png` |
| 24 | `GLOBE` | `"globe"` | `nightlib:textures/gui/icons/globe.png` | `assets/nightlib/textures/gui/icons/globe.png` |
| 25 | `CLOCK` | `"clock"` | `nightlib:textures/gui/icons/clock.png` | `assets/nightlib/textures/gui/icons/clock.png` |
| 26 | `SLIDERS_HORIZONTAL` | `"sliders_horizontal"` | `nightlib:textures/gui/icons/sliders_horizontal.png` | `assets/nightlib/textures/gui/icons/sliders_horizontal.png` |
| 27 | `CPU` | `"cpu"` | `nightlib:textures/gui/icons/cpu.png` | `assets/nightlib/textures/gui/icons/cpu.png` |
| 28 | `GAUGE` | `"gauge"` | `nightlib:textures/gui/icons/gauge.png` | `assets/nightlib/textures/gui/icons/gauge.png` |
| 29 | `BELL` | `"bell"` | `nightlib:textures/gui/icons/bell.png` | `assets/nightlib/textures/gui/icons/bell.png` |
| 30 | `SWORDS` | `"swords"` | `nightlib:textures/gui/icons/swords.png` | `assets/nightlib/textures/gui/icons/swords.png` |
| 31 | `SWORD` | `"sword"` | `nightlib:textures/gui/icons/sword.png` | `assets/nightlib/textures/gui/icons/sword.png` |
| 32 | `GAVEL` | `"gavel"` | `nightlib:textures/gui/icons/gavel.png` | `assets/nightlib/textures/gui/icons/gavel.png` |
| 33 | `REPEAT` | `"repeat"` | `nightlib:textures/gui/icons/repeat.png` | `assets/nightlib/textures/gui/icons/repeat.png` |
| 34 | `MOUSE` | `"mouse"` | `nightlib:textures/gui/icons/mouse.png` | `assets/nightlib/textures/gui/icons/mouse.png` |
| 35 | `FLAME` | `"flame"` | `nightlib:textures/gui/icons/flame.png` | `assets/nightlib/textures/gui/icons/flame.png` |
| 36 | `ARROW_LEFT` | `"arrow_left"` | `nightlib:textures/gui/icons/arrow_left.png` | `assets/nightlib/textures/gui/icons/arrow_left.png` |
| 37 | `X_CLOSE` | `"x"` | `nightlib:textures/gui/icons/x.png` | `assets/nightlib/textures/gui/icons/x.png` |
| 38 | `DROPLET` | `"droplet"` | `nightlib:textures/gui/icons/droplet.png` | `assets/nightlib/textures/gui/icons/droplet.png` |
| 39 | `PACKAGE` | `"package"` | `nightlib:textures/gui/icons/package.png` | `assets/nightlib/textures/gui/icons/package.png` |
| 40 | `HEART_PULSE` | `"heart_pulse"` | `nightlib:textures/gui/icons/heart_pulse.png` | `assets/nightlib/textures/gui/icons/heart_pulse.png` |
| 41 | `HAND` | `"hand"` | `nightlib:textures/gui/icons/hand.png` | `assets/nightlib/textures/gui/icons/hand.png` |
| 42 | `DANGER` | `"triangle_alert"` | `nightlib:textures/gui/icons/triangle_alert.png` | `assets/nightlib/textures/gui/icons/triangle_alert.png` |
| 43 | `SCAN` | `"scan"` | `nightlib:textures/gui/icons/scan.png` | `assets/nightlib/textures/gui/icons/scan.png` |
| 44 | `NAVIGATION` | `"navigation"` | `nightlib:textures/gui/icons/navigation.png` | `assets/nightlib/textures/gui/icons/navigation.png` |
| 45 | `TAG` | `"tag"` | `nightlib:textures/gui/icons/tag.png` | `assets/nightlib/textures/gui/icons/tag.png` |
| 46 | `CUBOID` | `"cuboid"` | `nightlib:textures/gui/icons/cuboid.png` | `assets/nightlib/textures/gui/icons/cuboid.png` |
| 47 | `PLUS` | `"plus"` | `nightlib:textures/gui/icons/plus.png` | `assets/nightlib/textures/gui/icons/plus.png` |
| 48 | `PIN` | `"pin"` | `nightlib:textures/gui/icons/pin.png` | `assets/nightlib/textures/gui/icons/pin.png` |
| 49 | `PIN_FILLED` | `"pin_filled"` | `nightlib:textures/gui/icons/pin_filled.png` | `assets/nightlib/textures/gui/icons/pin_filled.png` |
| 50 | `STAR` | `"star"` | `nightlib:textures/gui/icons/star.png` | `assets/nightlib/textures/gui/icons/star.png` |
| 51 | `STAR_FILLED` | `"star_filled"` | `nightlib:textures/gui/icons/star_filled.png` | `assets/nightlib/textures/gui/icons/star_filled.png` |
