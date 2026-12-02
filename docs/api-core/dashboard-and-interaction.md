---
description: API reference for NightDashboardProvider, NightHeaderAccessory, NightSessionTracker, NightScreenActions, NightModal, and NightHitRect.
---

# Dashboard & Interaction

These model types power the overview dashboard, card detail header accessories, client session telemetry, screen action callbacks, custom modal overlays, and hit-testing geometry.

---

## `NightDashboardProvider`

**Package:** `dev.nightlib.model`  
**Declaration:** `public interface NightDashboardProvider`

Data provider for the `NightScreen` overview/dashboard panel. When `NightApp.Builder.includeOverview(true)` is active and no custom provider is supplied, `NightApp` defaults to `NightClientOverview`.

### Methods

| Signature | Default | Description |
| :--- | :--- | :--- |
| `Identifier avatarSkin(Minecraft mc)` | `return null;` | Optional player skin texture `Identifier` rendered in the dashboard header (returning `null` lets the view resolve the active player's skin or fallback avatar). |
| `boolean hasActiveStatus()` | `return false;` | Controls whether the dashboard header shows an active/online status indicator dot. |
| `Snapshot buildSnapshot(Minecraft mc)` | *(required)* | Builds a fresh immutable `Snapshot` describing the current dashboard contents. |

### Nested Types

#### `NightDashboardProvider.ActionHandler`

**Declaration:** `@FunctionalInterface public interface ActionHandler`

| Signature | Description |
| :--- | :--- |
| `void onClick(NightScreenActions actions, float localX, float localY)` | Invoked when the user clicks a `DashboardAction` tile in the overview panel. |

#### `NightDashboardProvider.LocationBadge`

**Declaration:** `public record LocationBadge(String coordsLabel, String clipboardText, String subDetail)`

| Component | Type | Description |
| :--- | :--- | :--- |
| `coordsLabel` | `String` | Primary coordinate or location line. |
| `clipboardText` | `String` | Text copied to clipboard on click (empty string disables copy). |
| `subDetail` | `String` | Secondary metadata line (e.g., level, health, speed). |

#### `NightDashboardProvider.StatCard`

**Declaration:** `public record StatCard(String label, String value, String detail, float progress, NightIcon icon)`

| Component | Type | Description |
| :--- | :--- | :--- |
| `label` | `String` | Metric category title. |
| `value` | `String` | Primary formatted metric value. |
| `detail` | `String` | Supporting sub-label. |
| `progress` | `float` | Normalized progress bar fill (`0.0f..1.0f`). |
| `icon` | `NightIcon` | Card icon. |

#### `NightDashboardProvider.ActivityItem`

**Declaration:** `public record ActivityItem(String title, String detail, String timeAgo, NightIcon icon)`

| Component | Type | Description |
| :--- | :--- | :--- |
| `title` | `String` | Event title. |
| `detail` | `String` | Event subtitle/context. |
| `timeAgo` | `String` | Relative timestamp label (e.g., `"Just now"`, `"3m ago"`). |
| `icon` | `NightIcon` | Event icon. |

#### `NightDashboardProvider.DashboardAction`

**Declaration:** `public record DashboardAction(String title, String subtitle, NightIcon icon, boolean active, boolean danger, ActionHandler onClick)`

| Component | Type | Description |
| :--- | :--- | :--- |
| `title` | `String` | Action button title. |
| `subtitle` | `String` | Action description. |
| `icon` | `NightIcon` | Action icon. |
| `active` | `boolean` | Highlights the action as currently active/selected. |
| `danger` | `boolean` | Renders the action with destructive/danger accent styling. |
| `onClick` | `ActionHandler` | Click callback. |

#### `NightDashboardProvider.Snapshot`

**Declaration:**

```java
public record Snapshot(
    String title,
    String subtitle,
    String badgeText,
    LocationBadge location,
    List<StatCard> stats,
    List<ActivityItem> recentActivity,
    List<DashboardAction> actions,
    boolean showPinnedAndActive
)
```

Also provides a compact 5-argument constructor:

```java
public Snapshot(
    String title,
    String subtitle,
    String badgeText,
    List<StatCard> stats,
    List<DashboardAction> actions
)
```

This delegates to `this(title, subtitle, badgeText, null, stats, List.of(), actions, true)`.

### Usage Example

```java
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.model.NightDashboardProvider;
import net.minecraft.client.Minecraft;

import java.util.List;

NightDashboardProvider customDashboard = mc -> new NightDashboardProvider.Snapshot(
    "My Mod",
    "Ready in " + (mc.level != null ? "world" : "main menu"),
    "v1.0",
    List.of(
        new NightDashboardProvider.StatCard("Modules", "4 Active", "Out of 12", 4f / 12f, LucideIcon.ZAP)
    ),
    List.of(
        new NightDashboardProvider.DashboardAction(
            "Edit HUD", "Move screen widgets", LucideIcon.LAYERS,
            false, false, (actions, x, y) -> actions.openHudEditor()
        )
    )
);
```

---

## `NightHeaderAccessory`

**Package:** `dev.nightlib.model`  
**Declaration:** `@FunctionalInterface public interface NightHeaderAccessory`

Renders a custom right-aligned accessory inside a card's detail view header. Attached via `CardBuilder.headerAccessory(NightHeaderAccessory)`.

* In `NightCardStyle.CLIENT_TILE` detail view (`renderClientDetail`), it renders to the left of the pin button and its returned width is subtracted from `rightEdge` before laying out the card title.
* In Classic (`NightCardStyle.DETAILED`) detail view (`renderClassicDetail`), it renders at the far right edge (`areaX + areaW - 9.5f`) and its returned width is subtracted from `rightControlEdge` before laying out the master toggle or action button.

### Abstract Method

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `render(GuiGraphicsExtractor graphics, float rightEdgeX, float headerY, float headerH, float alpha, NightTheme theme)` | `float` | Draws the accessory anchored against `rightEdgeX` within `[headerY, headerY + headerH]`, respecting `alpha` and `theme`. Must return the total horizontal width consumed (including left padding), which `NightDetailView` subtracts from the remaining header right edge. |

### Static Factories

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `dualColorSwatch(Function<NightTheme, int[]> colorPairProvider)` | `static NightHeaderAccessory` | Draws two `15×15` circular swatches with white translucent borders. Uses `pair[0]` (fallback `theme.accentColor()`) for the left swatch and `pair[1]` (fallback `theme.secondaryAccentColor()`) for the right swatch. Always returns `42.0f`. |
| `liveBadge(Supplier<String> textSupplier)` | `static NightHeaderAccessory` | Evaluates `textSupplier` each frame. Returns `0.0f` if the string is `null` or empty; otherwise draws a `13px`-tall accent pill badge centered vertically and returns `w + 7.0f`. |

### Usage Example

```java
import dev.nightlib.model.NightHeaderAccessory;

card.headerAccessory(NightHeaderAccessory.liveBadge(() ->
    catalog.isEnabled("my_mod") ? "ACTIVE" : ""
));

card.headerAccessory(NightHeaderAccessory.dualColorSwatch(theme ->
    new int[]{ theme.accentColor(), theme.secondaryAccentColor() }
));
```

---

## `NightSessionTracker`

**Package:** `dev.nightlib.model`  
**Declaration:** `public final class NightSessionTracker`

Thread-safe (`synchronized`) static client-session telemetry tracker automatically ticked on every `ClientTickEvents.END_CLIENT_TICK` by `NightLibClient`. Tracks world joins, dimension transitions, biome exploration, altitude records, travel distances, jumps, arm swings, player vitals, and an in-memory rolling activity feed (up to `12` entries).

### `NightSessionTracker.ActivityEntry`

**Declaration:** `public record ActivityEntry(String title, String detail, NightIcon icon, long timestampMillis)`

| Method | Return Type | Behavior |
| :--- | :--- | :--- |
| `formatTimeAgo(long nowMillis)` | `String` | Formats elapsed time since `timestampMillis`: `< 10s` → `"Just now"`, `< 60s` → `"<N>s ago"`, `< 60m` → `"<N>m ago"`, else `"<H>h <M>m ago"`. |

### Lifecycle & Activity Feed Methods

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `tick(Minecraft mc)` | `static synchronized void` | Updates all session metrics from `mc.player` and `mc.level`. Resets `wasInWorld`, `hasPositionSample`, `smoothedSpeedMps`, and sets `currentWorldName` to `"In Main Menu"` when outside a world. Automatically logs world joins, dimension changes, high peaks (`Y >= 160`, once), deep caves (`Y <= -32`, once), biome discoveries (sampled every 20 ticks), and distance milestones (`500 m`, `1000 m`, `2500 m`, then every `+2500 m`). Teleports (`fullDist >= 18.0` blocks/tick) are ignored for distance/speed. |
| `recordEvent(String title, String detail, NightIcon icon)` | `static synchronized void` | Prepends a custom entry to the activity log. Ignores `null`/blank `title`. Defaults null `detail` to `""` and null `icon` to `LucideIcon.CHECK`. Replaces the head entry if it has the same `title` within `4000 ms`, and trims the log to at most `12` entries. |
| `recentActivity(int limit)` | `static synchronized List<ActivityEntry>` | Returns up to `limit` newest `ActivityEntry` records (most recent first). |

### Telemetry Accessors

| Signature | Return Type | Default / Description |
| :--- | :--- | :--- |
| `sessionSeconds()` | `static long` | Whole seconds elapsed since class load (`SESSION_START_MS`). |
| `inWorldSeconds()` | `static synchronized long` | `inWorldTicks / 20L`. |
| `isInWorld()` | `static synchronized boolean` | `true` if the player was in a world on the most recent tick. |
| `hasVisitedWorld()` | `static synchronized boolean` | `true` once the player has entered any world this session. |
| `lastBlockX()` | `static synchronized int` | Last recorded block X (`0` initially). |
| `lastBlockY()` | `static synchronized int` | Last recorded block Y (`64` initially). |
| `lastBlockZ()` | `static synchronized int` | Last recorded block Z (`0` initially). |
| `lastFacing()` | `static synchronized String` | `"North"`, `"South"`, `"West"`, `"East"`, or `"Up"` (`"North"` initially). |
| `currentDimension()` | `static synchronized String` | Formatted dimension name (`"Overworld"`, `"The Nether"`, `"The End"`, or title-cased path). |
| `currentBiome()` | `static synchronized String` | Formatted biome name (`"Unknown"` initially; refreshed every 20 ticks). |
| `currentWorldName()` | `static synchronized String` | Server name/IP, singleplayer level name, `"Local World"`, or `"In Main Menu"`. |
| `currentWorldDay()` | `static synchronized long` | `(gameTime / 24000L) + 1L` (`>= 1L`). |
| `currentDayTicks()` | `static synchronized long` | `Math.floorMod(gameTime, 24000L)`. |
| `smoothedSpeedMps()` | `static synchronized double` | Exponentially smoothed horizontal speed in blocks/sec (`0.80 * prev + 0.20 * inst`). |
| `lastHealth()` | `static synchronized float` | Last player health (`20.0f` initially). |
| `lastFood()` | `static synchronized int` | Last food level (`20` initially). |
| `lastXpLevel()` | `static synchronized int` | Last experience level (`0` initially). |
| `walkedMetres()` | `static synchronized double` | Ground walking distance in blocks/metres. |
| `sprintedMetres()` | `static synchronized double` | Ground sprinting distance in blocks/metres. |
| `otherMetres()` | `static synchronized double` | Airborne / swimming 3D travel distance in blocks/metres. |
| `totalMetres()` | `static synchronized double` | `walkedMetres + sprintedMetres + otherMetres`. |
| `jumpCount()` | `static synchronized int` | Count of detected jumps (`prevOnGround && !onGround && dy > 0.16`). |
| `swingCount()` | `static synchronized int` | Count of rising edges on `player.isSwinging()`. |
| `worldsJoined()` | `static synchronized int` | Number of world joins this session. |
| `visitedBiomeCount()` | `static synchronized int` | Count of unique non-`"Unknown"` biomes visited. |
| `visitedDimensionCount()` | `static synchronized int` | Count of unique dimensions visited. |
| `elevationSummary()` | `static synchronized String` | `"No terrain recorded yet"` before visiting a world, otherwise `"Y <lowestY> to Y <highestY>"`. |

### Formatting Utilities

| Signature | Return Type | Examples |
| :--- | :--- | :--- |
| `formatDuration(long totalSeconds)` | `static String` | `45` → `"45s"`; `125` → `"2m 05s"`; `3720` → `"1h 2m"`. |
| `formatMetres(double metres)` | `static String` | `420.4` → `"420 m"`; `1540.0` → `"1.54 km"`. |
| `formatClockTime(long dayTicks)` | `static String` | `0` → `"06:00"`; `6000` → `"12:00"`; `18000` → `"00:00"`. |

---

## `NightScreenActions`

**Package:** `dev.nightlib.model`  
**Declaration:** `public interface NightScreenActions`

Callback interface passed by `NightScreen` to `NightSection`, `NightModal`, `NightControl.Custom`, and `NightDashboardProvider.ActionHandler` so custom UI components can interact safely with the hosting screen without coupling to `NightScreen` internals.

### Methods

| Signature | Return Type | Behavior in `NightScreen` |
| :--- | :--- | :--- |
| `theme()` | `NightTheme` | Returns the active `NightTheme`. |
| `sounds()` | `NightSoundSink` | Returns the active `NightSoundSink`. |
| `elapsedSeconds()` | `float` | Seconds elapsed since the screen opened (useful for continuous shader/shimmer animations). |
| `panelWidth()` | `float` | Current panel width in scaled GUI units. |
| `panelHeight()` | `float` | Current panel height in scaled GUI units. |
| `showToast(String message)` | `void` | Displays a `2.1s` in-screen toast pill if `theme().toastsEnabled()` is `true` and `message` is non-empty. |
| `pushTooltip(String title, String body, float anchorX, float anchorY)` | `void` | Requests a floating tooltip anchored at `(anchorX, anchorY)` for the current frame. |
| `default spawnRipple(float x, float y)` | `void` | Delegates to `spawnRipple(x, y, 20.0f, theme().accentColor())`. |
| `spawnRipple(float x, float y, float maxRadius, int color)` | `void` | Spawns an expanding click ripple (capped at 18 concurrent ripples). |
| `openModal(NightModal modal)` | `void` | Closes any currently open modal (invoking its `onClose`), sets the active modal, resets `modalAnim`, and calls `syncTextInput()`. |
| `closeModal()` | `void` | Invokes `onClose(this)` on the active modal, clears it, and calls `syncTextInput()`. |
| `requestClose()` | `void` | Triggers an animated screen close (`requestAnimatedClose()`), playing close sound and running `triggerAutoSave()`. |
| `closeOverlays()` | `void` | Closes dashboard, card detail view, active modal, and unfocused inline inputs without closing the screen. |
| `openCardDetail(String cardId, float localX, float localY)` | `void` | Navigates into the detail view for `cardId` (if present in the catalog), spawns a `26f` ripple, and plays a click sound. |
| `openCardDetailAndHighlight(String cardId, String controlId, float localX, float localY)` | `void` | Calls `openCardDetail(...)` and queues smooth scroll + highlight pulse on `controlId`. |
| `openHudEditor()` | `void` | Opens `NightHudEditorScreen` with the current screen as parent via `minecraft.gui.setScreen(...)` (no-op if `hudManager` is `null`). |
| `refreshDashboardAnimation()` | `void` | Resets dashboard entrance animation timestamp to `elapsedSeconds()`. |
| `syncTextInput()` | `void` | Synchronizes `minecraft.textInputManager()` with current text-input focus state (search bar, focused `NightControl.Text`, inline slider/range edit buffers, active `NightModal.isTextInputFocused()`, or active `NightSection.isTextInputFocused()`): calls `startTextInput(this)` when any text input is active and `stopTextInput(this)` otherwise. |
| `triggerAutoSave()` | `void` | Invokes `config.onAutoSave()` if configured. |

---

## `NightModal`

**Package:** `dev.nightlib.model`  
**Declaration:** `public interface NightModal`

Contract for modal dialog overlays hosted inside `NightScreen` via `NightScreenActions.openModal(NightModal)`. Built-in implementations include `NightColorPickerModal` and `NightBindSettingsModal`.

### Methods

| Signature | Default | Description |
| :--- | :--- | :--- |
| `void render(GuiGraphicsExtractor graphics, NightScreenActions actions, float panelW, float panelH, float mouseX, float mouseY, float animDt, float alpha)` | *(required)* | Renders the modal overlay inside the `(panelW × panelH)` panel coordinate space. |
| `boolean onMouseClicked(NightScreenActions actions, float localX, float localY, int button)` | *(required)* | Handles mouse clicks in panel-local coordinates. Typically calls `actions.closeModal()` when clicking outside the modal card. |
| `boolean onMouseDragged(NightScreenActions actions, float localX, float localY, int button)` | `return false;` | Handles mouse drags. |
| `boolean onMouseReleased(NightScreenActions actions, float localX, float localY, int button)` | `return false;` | Handles mouse button releases. |
| `boolean onMouseScrolled(NightScreenActions actions, float localX, float localY, float scrollY)` | `return false;` | Handles mouse wheel scrolling. |
| `boolean onKeyPressed(NightScreenActions actions, KeyEvent event)` | `return false;` | Handles key presses while the modal is open. |
| `boolean onCharTyped(NightScreenActions actions, CharacterEvent event)` | `return false;` | Handles character input while the modal is open. |
| `boolean isTextInputFocused()` | `return false;` | Return `true` when an input field inside the modal holds keyboard focus. |
| `void onClose(NightScreenActions actions)` | *(no-op)* | Lifecycle cleanup hook called when `closeModal()` or `openModal(...)` replaces this modal. |

### Usage Example

```java
import dev.nightlib.model.NightHitRect;
import dev.nightlib.model.NightModal;
import dev.nightlib.model.NightScreenActions;
import dev.nightlib.render.NightRender;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ConfirmModal implements NightModal {
    private NightHitRect dialogBounds = NightHitRect.EMPTY;

    @Override
    public void render(GuiGraphicsExtractor g, NightScreenActions actions, float pw, float ph,
                       float mx, float my, float animDt, float alpha) {
        float w = 220f, h = 110f;
        dialogBounds = new NightHitRect((pw - w) * 0.5f, (ph - h) * 0.5f, w, h);
        NightRender.drawRoundedRect(
            g, dialogBounds.x(), dialogBounds.y(), dialogBounds.w(), dialogBounds.h(),
            10f, actions.theme().windowBottomColor(Math.round(240f * alpha))
        );
    }

    @Override
    public boolean onMouseClicked(NightScreenActions actions, float lx, float ly, int button) {
        if (!dialogBounds.contains(lx, ly)) {
            actions.closeModal();
            return true;
        }
        return true;
    }
}
```

---

## `NightHitRect`

**Package:** `dev.nightlib.model`  
**Declaration:** `public record NightHitRect(float x, float y, float w, float h)`

Lightweight immutable 2D axis-aligned bounding box used throughout NightLib views, sections, and modals for pointer hit-testing.

### Constant

| Field | Type | Value |
| :--- | :--- | :--- |
| `EMPTY` | `public static final NightHitRect` | `new NightHitRect(0f, 0f, 0f, 0f)` |

### Methods

| Signature | Return Type | Behavior |
| :--- | :--- | :--- |
| `contains(float px, float py)` | `boolean` | Returns `w > 0.0f && h > 0.0f && px >= x && px <= x + w && py >= y && py <= y + h`. |
| `expand(float padX, float padY)` | `NightHitRect` | Returns `new NightHitRect(x - padX, y - padY, w + padX * 2.0f, h + padY * 2.0f)`. |
| `centerX()` | `float` | Returns `x + w * 0.5f`. |
| `centerY()` | `float` | Returns `y + h * 0.5f`. |
