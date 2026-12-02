---
description: Build structured mod menus with NightCatalog, NightCatalogBuilder, categories, tabs, TabLayoutMode, cards, custom NightSections, header accessories, dashboards, and NightSessionTracker.
---

# Catalogs & Layout

Every NightLib menu is driven by a **`NightCatalog`** — a declarative tree of **Categories -> Tabs -> Cards -> Choices & Controls**, backed by fast ID-indexed maps for runtime lookup, search, and JSON persistence.

## Hierarchy Overview

```text
NightCatalog
 └── NightCategory  (sidebar item or icon rail button; optional sidebar group header)
      └── NightTab  (top tab in Classic layout, filter pill in Client layout)
           ├── topSection:    optional NightSection rendered above cards
           ├── NightCard[]    (toggleable module, action card, or settings container)
           │    ├── choices:         NightChoice[]
           │    ├── quickControl:    optional inline NightControl shown on Detailed cards
           │    ├── controls:        NightControl[] shown in Detail View
           │    ├── headerAccessory: optional NightHeaderAccessory in Detail header
           │    └── customSection:   optional NightSection below Detail controls
           └── customSection: optional NightSection rendered below cards
```

## Building a Catalog with `NightCatalogBuilder`

Create a catalog via `NightCatalog.builder()` (or pass a `Consumer<NightCatalogBuilder>` directly to `NightApp.Builder#catalog(Consumer)`):

```java
NightCatalog catalog = NightCatalog.builder()
    .category("combat", "Combat", LucideIcon.SWORDS, cat -> {
        cat.group("Modules")
           .visibleWhen(() -> true);

        cat.tab("melee", "Melee", LucideIcon.SWORD, tab -> {
            tab.layoutMode(TabLayoutMode.AUTO_GRID)
               .footerHint("Right-click any module to adjust detailed settings.");

            tab.card("reach_assist", "Reach Indicator", LucideIcon.CROSSHAIR, card -> card
                .subtitle("Highlights targets within strike distance")
                .summary("Renders a subtle indicator when your crosshair is within melee range.")
                .keywords("hit range melee pvp")
                .enabled(false)
                .pinned(true)
                .defaultBindMode(BindMode.TOGGLE)
                .onToggleChanged(enabled -> {
                    // React directly when toggled
                })
                .slider("reach_alpha", "Opacity", 80f, 10f, 100f, 5f, "%", 0,
                    LucideIcon.DROPLET, "Indicator transparency.", null)
            );
        });
    })
    .build();
```

### Shared Controls Across Multiple Cards

If two or more cards need to expose the same `NightControl.Toggle` or `NightControl.Slider` instance, create it once on `NightCatalogBuilder`:

```java
NightCatalogBuilder builder = NightCatalog.builder();
NightControl.Toggle debugMode = builder.sharedToggle(
    "global_debug", "Debug Overlay", false,
    LucideIcon.CPU, "Show diagnostic metrics across all modules.", null
);
NightControl.Slider masterOpacity = builder.sharedSlider(
    "global_opacity", "Global Opacity", 90f, 20f, 100f, 5f,
    "%", 0, LucideIcon.DROPLET, "Shared overlay opacity.", null
);
```

Calling `sharedToggle` or `sharedSlider` with an ID that was already created returns the existing control instance. Both cards share live state and serialize cleanly under a single ID in `NightCatalog`.

### Appending Categories After Construction

You can add categories dynamically after `build()` with `catalog.appendCategory(NightCategory)` (which is how `NightApp` appends the built-in Settings studio). `appendCategory` automatically re-indexes all cards and controls.

## Categories (`NightCategory`)

Each `NightCategory` has:
- `id()` — Unique string identifier.
- `title()` — Display label (shown as sidebar row text in `CLIENT` layout, or hover tooltip on the icon rail in `CLASSIC` layout).
- `group()` — Optional sidebar section header in `CLIENT` layout (consecutive categories sharing the same case-insensitive group name appear under one uppercase group heading, e.g., `"MODULES"`).
- `icon()` — Any `NightIcon` (`LucideIcon`, item/block icon, or custom texture).
- `visibleWhen(BooleanSupplier)` — Dynamically hides or shows the category via `catalog.visibleCategories()`.

## Tabs (`NightTab`) & `TabLayoutMode`

Each `NightTab` belongs to a category and configures how its cards are arranged:

- In **`NightLayoutStyle.CLASSIC`**, tabs render across the top header bar with a sliding accent underline.
- In **`NightLayoutStyle.CLIENT`**, categories with multiple tabs render a filter pill bar (`All`, `Pinned`, plus one pill per tab with its optional `icon()`). Categories with a single tab show `All` and `Pinned` pills.

### `TabLayoutMode` Options

| Enum Constant | Classic (`DETAILED`) Columns | Client (`CLIENT_TILE`) Columns | Card Height |
| --- | --- | --- | --- |
| `AUTO_GRID` *(default)* | 3 cols (`>=690px`), 2 cols (`420–689px`), 1 col (`<420px`) | 4 cols (`>=510px`), 3 cols (`365–509px`), 2 cols (`220–364px`), 1 col (`<220px`) | `96px` (with choices/quickControl) or `72px` (`DETAILED`); `68px` (`CLIENT_TILE`) |
| `TWO_COLUMN` | 2 columns | 2 columns | Same as above |
| `THREE_COLUMN` | 3 columns | 3 columns | Same as above |
| `SINGLE_COLUMN` | 1 column | 1 column | Same as above |
| `COMPACT_LIST` | 1 column (`43px` dense single-row cards) | Forces `43px` compact rows (overrides `CLIENT_TILE`) | `43px` |

## Cards (`NightCard`)

Cards support three primary interaction patterns depending on `toggleable(boolean)` and `onAction(Runnable)`:

1. **Toggleable Card** *(default: `toggleable = true`)*
   - Renders a toggle switch (Detailed) or accent bottom toggle strip (Client Tile).
   - Bindable by default (`bindable = true` unless explicitly set to `bindable(false)`).
   - Supports `defaultBindMode(BindMode)` (`TOGGLE`, `HOLD`, or `AUTO`).
2. **Instant Action Card** (`toggleable(false)` + `onAction(Runnable)`)
   - Renders an accent action button using `actionLabel(...)` (default `"Run"`).
   - Not bindable by default; opt in with `.bindable(true)` so a hotkey triggers `onAction()` on the next client tick via `NightKeybindManager.flushQueuedActions()`.
3. **Settings Container Card** (`toggleable(false)`, no `onAction`)
   - Renders an options button using `optionsLabel(...)` (default `"Options"`) in Detailed mode, or opens its Detail View on click in Client Tile mode.
   - Always non-bindable (`isBindable() == false`).

### Card Builder Properties

| Method | Default | Purpose |
| --- | --- | --- |
| `subtitle(String)` | `""` | Short line shown below the card title (and tooltip in Client Tile mode). |
| `summary(String)` | `""` | Longer description shown in card body (when no choices/quickControl) and Detail header. |
| `keywords(String)` | `""` | Extra search terms matched by `NightCatalog#search(...)` without appearing in the UI. |
| `enabled(boolean)` | `false` | Initial enabled state (ignored if `toggleable(false)`). |
| `pinned(boolean)` | `false` | Pins the card to the `Pinned` filter pill and Overview dashboard. |
| `selectedChoice(int)` | `0` | Initial selected index for `choices()`. |
| `quickControl(NightControl)` | `null` | Single control rendered inline on Detailed cards when the card has no `choices()`. |
| `bindable(boolean)` | `true` for toggleable, `false` otherwise | Controls whether keybind pills and the Detail View keybind row appear. |
| `defaultBindMode(BindMode)` | `BindMode.TOGGLE` | Default `BindMode` used by `NightKeybindManager` when the user has not customized it. |
| `actionLabel(String)` | `"Run"` | Button text for non-toggleable action cards. |
| `optionsLabel(String)` | `"Options"` | Button text for non-toggleable settings-only cards. |
| `badgeText(String)` | `""` | Optional badge text field stored on the `NightCard` model. |
| `headerAccessory(NightHeaderAccessory)` | `null` | Custom visual rendered in the Detail View header bar. |
| `customSection(NightSection)` | `null` | Custom rendered section placed below controls inside Detail View. |
| `visibleWhen(BooleanSupplier)` | `() -> true` | Dynamically hides or shows the card. |

{% hint style="success" %}
If you pass the same `NightControl` instance to both `card.quickControl(ctrl)` and `card.control(ctrl)` (as `NightDevShowcase` does with `delayRange` and `tagInput`), edits from the card face stay 100% in sync with the card's Detail View and are indexed once in `NightCatalog`.
{% endhint %}

## Querying, Updating & Searching `NightCatalog`

`NightCatalog` indexes every card and control by ID on construction (and whenever `appendCategory` is called):

```java
// Typed getters (safe fallback when ID is missing)
boolean on       = catalog.isEnabled("auto_sprint");
boolean flag     = catalog.getBool("sprint_omni", false);
float speed      = catalog.getFloat("demo_smooth", 1.0f);
int fov          = catalog.getInt("demo_fov", 90);
float minDelay   = catalog.getRangeLow("demo_delay_range", 40f);
float maxDelay   = catalog.getRangeHigh("demo_delay_range", 120f);
int sortIdx      = catalog.getSelectIndex("demo_priority", 0);
String label     = catalog.getText("demo_watermark_tag", "NightLib");
int argbColor    = catalog.getColor("demo_outline_col", 0xFF3B82F6);
int modeIdx      = catalog.getChoice("demo_sliders", 0);

// Mutators
catalog.setEnabled("auto_sprint", true);          // triggers card & catalog listeners (notify = true)
catalog.setEnabled("auto_sprint", false, false);  // silent toggle (notify = false)
catalog.setBool("sprint_omni", true);
catalog.setFloat("demo_smooth", 2.5f);
catalog.setChoice("demo_sliders", 1, true);       // animate = true

// Bulk operations & counts
int activeCount = catalog.activeCardCount();
int toggleableCount = catalog.toggleableCardCount();
int disabled = catalog.disableMatching(card -> !card.id().startsWith("nl_"));

// Global catalog listeners (note: NightApp binds setOnCardToggleListener internally)
catalog.setOnChoiceChangeListener((card, choiceIndex) -> { /* ... */ });
catalog.setOnControlChangeListener(control -> { /* ... */ });
```

{% hint style="warning" %}
`NightApp` registers its own `setOnCardToggleListener` on your catalog to handle auto-saving, toggle chimes, `NightSessionTracker` logging, and toggle notifications. If you want to react to card toggles inside a `NightApp`, attach per-card `card.onToggleChanged(enabled -> ...)` callbacks or set `NightUiConfig.Builder#onCardToggle(...)` via `.customizeUiConfig(...)` instead of overwriting `catalog.setOnCardToggleListener(...)`.
{% endhint %}

### Search & Filtering

`catalog.search(query, filter, keybinds)` returns `List<NightCatalog.SearchHit>`, matching case-insensitively across card `title`, `subtitle`, `summary`, `keywords`, choice labels/descriptions, and visible control labels/descriptions:

- `SearchFilter.ALL` — All visible cards matching `query`.
- `SearchFilter.ACTIVE` — Only enabled toggleable cards.
- `SearchFilter.PINNED` — Only pinned cards.
- `SearchFilter.BOUND` — Only cards that currently have an assigned `NightInputBind`.

Each `SearchHit(NightCard card, NightControl matchedControl, String categoryTitle)` indicates whether the match came directly from the card (`matchedControl == null`) or from a specific child control (clicking the result opens Detail View and auto-scrolls/highlights that control).

## Custom Sections (`NightSection`)

When standard cards and controls are not enough (such as a live preview canvas, server list, or telemetry graph), implement `NightSection` and attach it to:
- `tab.topSection(section)` — Rendered above a tab's cards.
- `tab.customSection(section)` — Rendered below a tab's cards.
- `card.customSection(section)` — Rendered below a card's controls inside Detail View.

```java
NightSection previewSection = new NightSection() {
    private NightHitRect buttonHit = NightHitRect.EMPTY;

    @Override
    public float measureHeight(MeasureContext ctx) {
        return 64.0f;
    }

    @Override
    public void render(RenderContext ctx) {
        NightTheme theme = ctx.theme();
        float x = ctx.areaX();
        float y = ctx.startY();
        float w = ctx.areaW();
        float h = 64.0f;

        NightRender.drawThemedGlassCard(
            ctx.graphics(), x, y, w, h, 10f * theme.cornerRadiusScale(),
            34f, 20f, 52f, 22f, ctx.alpha(), 0.25f, 0f, theme
        );
        buttonHit = new NightHitRect(x + 12f, y + 18f, 96f, 24f);
        SatoshiFont.draw(
            ctx.graphics(), "Live Preview Section",
            x + 14f, y + 26f, 6.0f,
            TextGradient.pearl(ctx.alpha(), theme.accentColor(), 0.3f, theme),
            SatoshiWeight.SEMIBOLD
        );
    }

    @Override
    public boolean onMouseClicked(NightScreenActions actions, float localX, float localY, int button) {
        if (buttonHit.contains(localX, localY)) {
            actions.showToast("Clicked custom section!");
            actions.sounds().playClick();
            return true;
        }
        return false;
    }

    @Override
    public void clearHitboxes() {
        buttonHit = NightHitRect.EMPTY;
    }
};
```

`NightSection` also provides optional default hooks: `onMouseDragged`, `onMouseReleased`, `onMouseScrolled`, `onKeyPressed`, `onCharTyped`, `isTextInputFocused`, `clearFocus`, and `clearHitboxes`.

## Header Accessories (`NightHeaderAccessory`)

A `NightHeaderAccessory` draws a small live indicator on the right side of a card's Detail View header and returns the horizontal width it consumed. Two factories are built in:

```java
// Dual circular color swatch (used by NightThemeStudio's Colours & Text Style cards)
card.headerAccessory(NightHeaderAccessory.dualColorSwatch(
    theme -> new int[]{ theme.accentColor(), theme.secondaryAccentColor() }
));

// Live pill badge
card.headerAccessory(NightHeaderAccessory.liveBadge(
    () -> catalog.activeCardCount() + " Active"
));
```

## Dashboards (`NightDashboardProvider`) & `NightSessionTracker`

Clicking the player avatar in the sidebar (`CLIENT` layout) or top-right header (`CLASSIC` layout) opens `NightDashboardView`, which queries your `NightDashboardProvider`:

- **`NightClientOverview`** is the built-in implementation enabled automatically by `NightApp` (`includeOverview(true)`).
- To provide a custom Overview page, implement `NightDashboardProvider#buildSnapshot(Minecraft)` and pass it to `NightApp.Builder#dashboard(...)` or `NightUiConfig.Builder#dashboard(...)`:

```java
NightDashboardProvider customDashboard = mc -> new NightDashboardProvider.Snapshot(
    "My Mod Overview",
    "Custom telemetry & quick controls",
    "Online",
    new NightDashboardProvider.LocationBadge("XYZ 120, 64, -45", "120 64 -45", "Overworld"),
    List.of(
        new NightDashboardProvider.StatCard("Modules", catalog.activeCardCount() + " On",
            "Active features", 0.5f, LucideIcon.ZAP),
        new NightDashboardProvider.StatCard("Distance", NightSessionTracker.formatMetres(NightSessionTracker.totalMetres()),
            "Walk & sprint", 0.7f, LucideIcon.FOOTPRINTS)
    ),
    List.of(
        new NightDashboardProvider.ActivityItem("Session started", "Ready", "Just now", LucideIcon.CHECK)
    ),
    List.of(
        new NightDashboardProvider.DashboardAction("Edit HUD", "Move on-screen widgets",
            LucideIcon.LAYERS, false, false, (actions, lx, ly) -> actions.openHudEditor())
    ),
    true // showPinnedAndActive split panel
);
```

### Recording Custom Events in `NightSessionTracker`

`NightLibClient` ticks `NightSessionTracker.tick(mc)` automatically on every client tick to track coordinates, dimension, biome, world day/clock time, smoothed speed (m/s), health/food/XP, walked/sprinted/other metres, jumps, swings, and elevation range.

You can push your own events into the Overview's **Recent Activity** feed (capped at the 12 most recent entries, with 4-second deduplication for identical consecutive titles):

```java
NightSessionTracker.recordEvent(
    "Switched Profile",
    "Loaded PvP layout",
    LucideIcon.SAVE
);
```
