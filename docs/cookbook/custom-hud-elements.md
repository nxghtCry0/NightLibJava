---
description: Create draggable, resizable, anchor-snapped HUD overlays using NightHudElement, NightHudAnchor, NightHudManager, and NightHudEditorScreen.
---

# Custom HUD Elements

NightLib includes a complete HUD framework with 9-point screen anchoring (`NightHudAnchor`), per-widget opacity and scale, built-in glass rendering, automatic JSON persistence, and a full-screen drag-and-snap editor (`NightHudEditorScreen`) with right-click per-element settings popovers.

## Built-In HUD Presets

For common widgets, you don't even need a subclass. `NightHudElement` provides three factory methods out of the box:

```java
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.hud.NightHudAnchor;
import dev.nightlib.hud.NightHudElement;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;

// 1. Live watermark pill with built-in "Show FPS" and "Background" inspector toggles
NightHudElement watermark = NightHudElement.watermark(
    "mymod_watermark",
    () -> "MyMod",
    LucideIcon.SPARKLES
);

// 2. Auto-sorted list of enabled toggleable cards from your NightCatalog
NightHudElement activeList = NightHudElement.activeCardsList(
    "mymod_active_list",
    catalog
);

// 3. Fixed-size inline NightHudElement.CustomRenderer lambda (graphics is a GuiGraphicsExtractor)
NightHudElement simpleBadge = NightHudElement.custom(
    "mymod_ping_badge",
    "Status Badge",
    LucideIcon.ZAP,
    NightHudAnchor.TOP_CENTER,
    0f, 10f,
    92f, 18f,
    (graphics, theme, w, h, alpha, previewInEditor) -> {
        float r = Math.min(h * 0.5f, 8f * theme.cornerRadiusScale());
        NightRender.drawGlassCard(
            graphics, 0f, 0f, w, h, r,
            theme.windowTopColor(Math.round(225f * alpha)),
            theme.windowBottomColor(Math.round(238f * alpha)),
            NightColor.multiplyAlpha(theme.accentColor(), 0.65f * alpha),
            NightColor.argb(Math.round(24f * alpha), 255, 255, 255)
        );
        SatoshiFont.drawCentered(
            graphics, "ONLINE", w * 0.5f, (h - 5.2f) * 0.5f, 5.2f,
            TextGradient.accent(alpha, theme.accentColor(), theme),
            SatoshiWeight.SEMIBOLD
        );
    }
);
```

## Subclassing `NightHudElement` with Custom Inspector Settings

When your widget has dynamic width/height or per-widget toggles, sliders, or dropdowns, extend `NightHudElement`. Calling `toggleSetting(...)`, `sliderSetting(...)`, or `selectSetting(...)` registers controls that automatically appear inside the right-click inspector popover of `NightHudEditorScreen` **and** persist automatically through `NightStatePersistence`.

```java
package com.example.mymod.hud;

import dev.nightlib.asset.LucideIcon;
import dev.nightlib.hud.NightHudAnchor;
import dev.nightlib.hud.NightHudElement;
import dev.nightlib.model.NightControl;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;
import java.util.Locale;

public final class CoordinatesHudElement extends NightHudElement {
    private final NightControl.Toggle showDirection;
    private final NightControl.Toggle showBackground;
    private final NightControl.Select formatStyle;
    private final NightControl.Slider paddingPx;

    public CoordinatesHudElement() {
        super(
            "mymod_coords_hud",        // unique persistent ID
            "Coordinates",             // title in HUD editor
            LucideIcon.COMPASS,        // icon in HUD editor popover
            NightHudAnchor.BOTTOM_LEFT,// default screen anchor
            10.0f,                     // default X offset from anchor
            -10.0f,                    // default Y offset from anchor
            true,                      // enabled by default
            0.95f                      // default opacity (0.0 - 1.0)
        );

        // Settings appear in the HUD Editor right-click popover & auto-save!
        this.showDirection = toggleSetting("mymod_coords_dir", "Show Facing", true, null);
        this.showBackground = toggleSetting("mymod_coords_bg", "Glass Background", true, null);
        this.formatStyle = selectSetting(
            "mymod_coords_fmt",
            "Format",
            List.of("Compact", "Verbose"),
            0,
            null
        );
        this.paddingPx = sliderSetting(
            "mymod_coords_pad",
            "Padding",
            7.0f, 4.0f, 14.0f, 1.0f,
            "px", 0,
            null
        );
    }

    private String buildLabel(boolean previewInEditor) {
        Minecraft mc = Minecraft.getInstance();
        boolean verbose = formatStyle.selectedIndex() == 1;

        if (mc.player == null) {
            if (!previewInEditor) {
                return "";
            }
            String sample = verbose ? "X: 128  Y: 64  Z: -42" : "XYZ  128, 64, -42";
            return showDirection.get() ? (sample + "  •  N") : sample;
        }

        int x = mc.player.getBlockX();
        int y = mc.player.getBlockY();
        int z = mc.player.getBlockZ();
        String base = verbose
            ? String.format(Locale.ROOT, "X: %d  Y: %d  Z: %d", x, y, z)
            : String.format(Locale.ROOT, "XYZ  %d, %d, %d", x, y, z);

        if (!showDirection.get()) {
            return base;
        }
        String facing = switch (mc.player.getDirection()) {
            case NORTH -> "N";
            case SOUTH -> "S";
            case WEST -> "W";
            case EAST -> "E";
            default -> "";
        };
        return facing.isEmpty() ? base : (base + "  •  " + facing);
    }

    @Override
    public float measureWidth(NightTheme theme, boolean previewInEditor) {
        String text = buildLabel(previewInEditor);
        if (text.isEmpty()) {
            return 0.0f;
        }
        float pad = paddingPx.get();
        return pad + 10.0f + 4.0f + SatoshiFont.width(text, 5.4f, SatoshiWeight.SEMIBOLD) + pad;
    }

    @Override
    public float measureHeight(NightTheme theme, boolean previewInEditor) {
        return buildLabel(previewInEditor).isEmpty() ? 0.0f : 20.0f;
    }

    @Override
    public void renderContent(
        GuiGraphicsExtractor graphics,
        NightTheme theme,
        float w,
        float h,
        float alpha,
        boolean previewInEditor
    ) {
        String text = buildLabel(previewInEditor);
        if (text.isEmpty()) {
            return;
        }
        float pad = paddingPx.get();
        float r = Math.min(h * 0.5f, 8.5f * theme.cornerRadiusScale());

        // Note: NightHudManager already translates to (0, 0) and applies elem.scale()!
        if (showBackground.get()) {
            NightRender.drawRoundedShadow(
                graphics, 0f, 1f, w, h, r, 5f,
                NightColor.argb(Math.round(72f * alpha), 0, 0, 0)
            );
            NightRender.drawGlassCard(
                graphics, 0f, 0f, w, h, r,
                theme.windowTopColor(Math.round(228f * alpha)),
                theme.windowBottomColor(Math.round(240f * alpha)),
                NightColor.argb(Math.round(52f * alpha), 220, 230, 248),
                NightColor.argb(Math.round(20f * alpha), 200, 212, 236)
            );
        }

        NightRender.drawIcon(
            graphics,
            LucideIcon.COMPASS,
            pad,
            (h - 9.5f) * 0.5f,
            9.5f,
            NightColor.multiplyAlpha(theme.accentColor(), alpha)
        );
        SatoshiFont.draw(
            graphics,
            text,
            pad + 13.5f,
            (h - 5.4f) * 0.5f,
            5.4f,
            TextGradient.silver(0.95f * alpha, theme),
            SatoshiWeight.SEMIBOLD
        );
    }
}
```

{% hint style="info" %}
`NightHudManager#renderHud` pushes a pose matrix translated to the element's screen position and scaled by `elem.scale()`. Inside `renderContent(...)`, always draw relative to `(0, 0)` within `(w, h)`, and always multiply your colors/gradients by the provided `alpha` parameter so the HUD Editor's Opacity slider works smoothly.
{% endhint %}

## Registering Elements & Opening `NightHudEditorScreen`

### With `NightApp` (Automatic Rendering & Saving)

Pass HUD elements directly to `NightApp.Builder#hudElement(...)`, and open the editor with `app.openHudEditor()` (or from a card's `.onAction(...)` callback):

```java
NightApp app = NightApp.builder("my-mod", "My Mod")
    .catalog(catalog -> catalog
        .category("hud", "HUD", LucideIcon.LAYERS, cat -> cat
            .tab("widgets", "Widgets", tab -> tab
                .card("open_hud_editor", "Edit HUD Layout", LucideIcon.FOCUS, card -> card
                    .subtitle("Drag widgets, snap to grid, right-click for opacity & size")
                    .toggleable(false)
                    .actionLabel("Open Editor")
                    .onAction(() -> {
                        if (MyModClient.app() != null) {
                            MyModClient.app().openHudEditor();
                        }
                    })
                )
            )
        )
    )
    .hudElement(NightHudElement.watermark("mymod_wm", () -> "MyMod", LucideIcon.SPARKLES))
    .hudElement(new CoordinatesHudElement())
    .register();
```

### Standalone `NightHudManager` (Without `NightApp`)

If your mod only wants NightLib's HUD system without a full `NightApp`:

```java
package com.example.mymod;

import com.example.mymod.hud.CoordinatesHudElement;
import dev.nightlib.NightLib;
import dev.nightlib.audio.StudioSoundSink;
import dev.nightlib.hud.NightHudEditorScreen;
import dev.nightlib.hud.NightHudManager;
import dev.nightlib.theme.MutableNightTheme;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

public final class StandaloneHudMod implements ClientModInitializer {
    private static NightHudManager hudManager;
    private static StudioSoundSink sounds;

    @Override
    public void onInitializeClient() {
        MutableNightTheme theme = new MutableNightTheme();
        sounds = new StudioSoundSink();

        hudManager = new NightHudManager(() -> theme)
            .register(new CoordinatesHudElement());

        // Registers with NightLibClient's HudMixin render loop automatically
        NightLib.registerHudManager(hudManager);
    }

    public static void openHudEditor() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && hudManager != null) {
            mc.gui.setScreen(new NightHudEditorScreen(
                hudManager,
                mc.gui.screen(), // parent screen to return to on Escape / Done
                sounds,
                () -> {
                    // optional save hook called when dragging, resizing, or closing
                }
            ));
        }
    }
}
```

## Available `NightHudAnchor` Values

`NightHudAnchor` positions widgets relative to 9 screen points so layouts survive window resizing:

| Anchor Constant | Normalized `(X, Y)` | Typical Offsets `(offsetX, offsetY)` |
| --- | --- | --- |
| `TOP_LEFT` | `(0.0, 0.0)` | `+10f, +10f` |
| `TOP_CENTER` | `(0.5, 0.0)` | `0f, +10f` |
| `TOP_RIGHT` | `(1.0, 0.0)` | `-10f, +10f` |
| `CENTER_LEFT` | `(0.0, 0.5)` | `+10f, 0f` |
| `CENTER` | `(0.5, 0.5)` | `0f, 0f` |
| `CENTER_RIGHT` | `(1.0, 0.5)` | `-10f, 0f` |
| `BOTTOM_LEFT` | `(0.0, 1.0)` | `+10f, -10f` |
| `BOTTOM_CENTER` | `(0.5, 1.0)` | `0f, -44f` (above hotbar) |
| `BOTTOM_RIGHT` | `(1.0, 1.0)` | `-10f, -10f` |

{% hint style="success" %}
In `NightHudEditorScreen`, users can:
- **Left-drag** any widget to move it (hold **Shift** to temporarily bypass grid/edge snapping).
- **Scroll the mouse wheel** over a widget to resize its scale (`0.5x` to `2.0x`).
- **Right-click** any widget to open its inspector popover (Visible, Opacity, Size, custom `Toggle`/`Slider`/`Select` settings, Centre X, Centre Y, Reset).
{% endhint %}
