---
description: Create anchored on-screen HUD widgets with NightHudElement, NightHudManager, NightHudAnchor, the visual NightHudEditorScreen, and HudMixin.
---

# HUD System

NightLib's HUD system lets you register lightweight, theme-aware on-screen overlays that players can freely drag, magnetically snap, resize, fade, toggle, and customize through an interactive full-screen editor (`NightHudEditorScreen`).

## How HUD Rendering Fits Into Minecraft

1. **`HudMixin`** (`@Mixin(Hud.class)`) injects at `@At("RETURN")` of `Hud#extractRenderState(GuiGraphicsExtractor, DeltaTracker)` and calls `NightLibClient.renderHudOverlays(graphics)`.
2. **`NightLibClient`** calls `app.hudManager().renderHud(graphics)` for every registered `NightApp`, followed by any standalone managers registered via `NightLib.registerHudManager(manager)`.
3. **`NightHudManager#renderHud(GuiGraphicsExtractor)`** checks `isMasterEnabled()` and skips rendering while `mc.gui.screen() instanceof NightHudEditorScreen` (the editor renders interactive previews itself). For each enabled element with `opacity() > 0.01f`, it computes the anchored screen position, clamps it inside the viewport (`2px` margin), pushes a translate + scale pose matrix, and calls `renderContent(...)`.

## 9-Point Anchoring (`NightHudAnchor`)

Every `NightHudElement` stores an anchor point plus pixel offsets `(offsetX, offsetY)` relative to that anchor, ensuring widgets stay properly aligned when the player resizes the game window or changes GUI scale:

| Anchor | `normX` | `normY` | Typical Offset Convention |
| --- | --- | --- | --- |
| `TOP_LEFT` | `0.0` | `0.0` | Positive X/Y (e.g., `10f, 10f`) |
| `TOP_CENTER` | `0.5` | `0.0` | Centered X, positive Y |
| `TOP_RIGHT` | `1.0` | `0.0` | Negative X, positive Y (e.g., `-10f, 10f`) |
| `CENTER_LEFT` | `0.0` | `0.5` | Positive X, centered Y |
| `CENTER` | `0.5` | `0.5` | Offsets from screen center |
| `CENTER_RIGHT` | `1.0` | `0.5` | Negative X, centered Y |
| `BOTTOM_LEFT` | `0.0` | `1.0` | Positive X, negative Y (e.g., `10f, -10f`) |
| `BOTTOM_CENTER` | `0.5` | `1.0` | Centered X, negative Y |
| `BOTTOM_RIGHT` | `1.0` | `1.0` | Negative X/Y (e.g., `-10f, -10f`) |

Screen coordinates are computed as:
- `screenX = (screenW - scaledElemW) * anchor.normX() + offsetX`
- `screenY = (screenH - scaledElemH) * anchor.normY() + offsetY`

When a player drags a widget in `NightHudEditorScreen`, `NightHudAnchor.nearestFor(...)` automatically switches the widget to whichever 3×3 screen region its center lands in and recalculates `offsetX` / `offsetY`.

## Built-in HUD Factories

`NightHudElement` provides three ready-to-use static factories:

### 1. Watermark Pill (`NightHudElement.watermark`)
Displays a glass pill with an icon, live brand text, and an optional FPS counter (anchored `TOP_LEFT` at `10, 10`, enabled by default). Adds two built-in inspector toggles: **Show FPS** (`id + "_show_fps"`) and **Background** (`id + "_show_bg"`).

```java
NightHudElement watermark = NightHudElement.watermark(
    "my_watermark",
    () -> catalog.getText("hud_label", "My Mod"),
    LucideIcon.SPARKLES
);
```

### 2. Active Cards List (`NightHudElement.activeCardsList`)
Lists all currently enabled toggleable cards from a `NightCatalog`, sorted widest-first with an accent-to-secondary vertical bar along the anchored edge (anchored `TOP_RIGHT` at `-10, 10`, disabled by default). Adds a **Background** toggle (`id + "_show_bg"`). In the HUD editor, shows `"Auto Sprint"` and `"Fullbright"` as preview entries when no cards are enabled.

```java
NightHudElement arrayList = NightHudElement.activeCardsList("my_active_list", catalog);
```

### 3. Fixed-Size Lambda Widget (`NightHudElement.custom`)
Quick way to register a fixed-dimension HUD element without creating a subclass:

```java
NightHudElement fpsBox = NightHudElement.custom(
    "simple_fps", "FPS Counter", LucideIcon.GAUGE,
    NightHudAnchor.TOP_LEFT, 10f, 36f, 68f, 18f,
    (graphics, theme, w, h, alpha, previewInEditor) -> {
        String label = Minecraft.getInstance().getFps() + " FPS";
        NightRender.drawGlassCard(
            graphics, 0f, 0f, w, h, 7f * theme.cornerRadiusScale(),
            theme.windowTopColor(Math.round(225f * alpha)),
            theme.windowBottomColor(Math.round(238f * alpha)),
            NightColor.argb(Math.round(48f * alpha), 220, 230, 248),
            NightColor.argb(Math.round(20f * alpha), 200, 212, 236)
        );
        SatoshiFont.drawCentered(
            graphics, label, w * 0.5f, (h - 5.4f) * 0.5f, 5.4f,
            TextGradient.pearl(alpha, theme.accentColor(), 0.3f, theme),
            SatoshiWeight.SEMIBOLD
        );
    }
);
```

## Creating a Custom `NightHudElement` With Settings

Subclass `NightHudElement` when your widget needs dynamic sizing (`measureWidth`/`measureHeight`) or custom per-widget inspector controls. All `Toggle`, `Slider`, and `Select` controls added via `toggleSetting(...)`, `sliderSetting(...)`, `selectSetting(...)`, or `addSetting(...)` appear automatically inside `NightHudEditorScreen`'s right-click inspector popover **and** are automatically saved/loaded by `NightStatePersistence`:

```java
public final class PingHudElement extends NightHudElement {
    private final NightControl.Toggle showBg =
        toggleSetting("my_ping_bg", "Background", true, null);
    private final NightControl.Select format =
        selectSetting("my_ping_fmt", "Label", List.of("12 ms", "Ping: 12ms"), 0, null);
    private final NightControl.Slider padX =
        sliderSetting("my_ping_pad", "Padding", 8f, 4f, 16f, 1f, "px", 0, null);

    public PingHudElement() {
        super(
            "my_ping_hud", "Ping", LucideIcon.GAUGE,
            NightHudAnchor.TOP_RIGHT, -10f, 36f, true, 1.0f
        );
    }

    private String text(boolean preview) {
        int ms = preview ? 24 : readCurrentPing();
        return format.selectedIndex() == 0 ? (ms + " ms") : ("Ping: " + ms + "ms");
    }

    private int readCurrentPing() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) return 0;
        var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return info != null ? info.getLatency() : 0;
    }

    @Override
    public float measureWidth(NightTheme theme, boolean previewInEditor) {
        return SatoshiFont.width(text(previewInEditor), 5.3f, SatoshiWeight.SEMIBOLD) + padX.get() * 2f + 13f;
    }

    @Override
    public float measureHeight(NightTheme theme, boolean previewInEditor) {
        return 18.5f;
    }

    @Override
    public void renderContent(GuiGraphicsExtractor graphics, NightTheme theme, float w, float h, float alpha, boolean previewInEditor) {
        float r = Math.min(h * 0.5f, 8f * theme.cornerRadiusScale());
        if (showBg.get()) {
            NightRender.drawGlassCard(
                graphics, 0f, 0f, w, h, r,
                theme.windowTopColor(Math.round(228f * alpha)),
                theme.windowBottomColor(Math.round(240f * alpha)),
                NightColor.argb(Math.round(48f * alpha), 220, 230, 248),
                NightColor.argb(Math.round(20f * alpha), 200, 212, 236)
            );
        }
        NightRender.drawIcon(graphics, icon(), padX.get() - 1f, (h - 9.2f) * 0.5f, 9.2f,
            NightColor.multiplyAlpha(theme.accentColor(), alpha));
        SatoshiFont.draw(
            graphics, text(previewInEditor),
            padX.get() + 11.5f, (h - 5.3f) * 0.5f, 5.3f,
            TextGradient.silver(0.96f * alpha, theme),
            SatoshiWeight.SEMIBOLD
        );
    }
}
```

{% hint style="success" %}
Always draw inside `(0, 0)` to `(width, height)` in `renderContent(...)` and multiply every color's alpha by the `alpha` parameter. `NightHudManager` and `NightHudEditorScreen` already apply the element's screen translation and `scale()` matrix around your call, and pass `previewInEditor = true` when rendering sample content inside the editor.
{% endhint %}

## Registering Elements & Opening `NightHudEditorScreen`

### With `NightApp` (Recommended)
```java
NightApp app = NightApp.builder("my_mod", "My Mod")
    .catalog(catalog)
    .hudElement(NightHudElement.watermark("my_watermark", () -> "My Mod", LucideIcon.SPARKLES))
    .hudElement(new PingHudElement())
    .register();

// Open the visual HUD editor from anywhere:
app.openHudEditor();
```
Whenever `NightHudManager` has at least one registered element, `NightScreen` automatically shows an **Edit HUD** button in the Client sidebar (or a **HUD** button in the Classic header) and an **Edit HUD** quick action in `NightClientOverview`.

### Standalone (Without `NightApp`)
```java
NightHudManager hudManager = new NightHudManager(() -> myTheme);
hudManager.register(new PingHudElement());
NightLib.registerHudManager(hudManager);

// Open editor manually:
Minecraft mc = Minecraft.getInstance();
mc.gui.setScreen(new NightHudEditorScreen(hudManager, mc.gui.screen(), mySoundSink, mySaveRunnable));
```

## Using `NightHudEditorScreen`

`NightHudEditorScreen` gives players a full visual layout tool over a dimmed live game view (`isPauseScreen() == false`):

- **Left-drag a widget** to reposition it. Magnetic snapping aligns widget edges and centers within `5px` of the `10px` safe margin, screen centerlines, rule-of-thirds guides, and other widgets' edges/centers—plus `3.2px` snapping to an `8px` grid in `Fine` mode. Hold **Shift** while dragging to disable snapping temporarily.
- **Scroll wheel over a widget** to scale it in `5%` increments between `50%` (`0.5f`) and `200%` (`2.0f`).
- **Right-click a widget** to open the **Inspector Popover**, featuring:
  - **Visible** toggle (re-enabling a `0%` opacity widget restores opacity to `100%`).
  - **Opacity** slider (`0%–100%` in `5%` steps, drag or scroll).
  - **Size** slider (`50%–200%` in `5%` steps, drag or scroll).
  - Any custom `NightControl.Toggle`, `NightControl.Slider`, or `NightControl.Select` registered on that `NightHudElement`.
  - **Centre X**, **Centre Y**, and **Reset** (calls `elem.resetPlacement()`) buttons.
- **Bottom Toolbar:** **Done** (saves and returns to `parentScreen`), **Grid: Fine / Thirds / Off**, **Snap: On / Off**, and **Reset** (calls `hudManager.resetAllPlacements()`).
- Closing via **Done** or **Escape** invokes the `onSave` callback automatically.
