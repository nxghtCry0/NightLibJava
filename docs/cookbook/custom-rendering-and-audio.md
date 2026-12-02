---
description: Use NightRender, NightColor, SatoshiFont, TextGradient, SmoothScroller, BlockIconRenderer, LucideIcon, and NightSounds inside custom screens and HUDs.
---

# Custom Rendering & Audio

You can use NightLib's GPU-accelerated rendering primitives, Satoshi typography engine, smooth scroller, 3D high-resolution block/item icon renderer, icon set, and sound library in **any** vanilla Minecraft `Screen`, `NightSection`, `NightModal`, or `NightHudElement`.

## Complete Custom Glass Screen Recipe

This standalone `Screen` demonstrates every core rendering and audio class working together:

- `NightRender` (shadows, glass cards, themed glass cards, switches, arc rings, lines, icons, scissor)
- `NightColor` (ARGB packing, alpha scaling, linear interpolation, HSB conversion)
- `SatoshiFont`, `SatoshiWeight`, and `TextGradient` (measured, ellipsized, wrapped, gradient-tinted typography)
- `SmoothScroller` (inertial mouse-wheel scrolling, rubber-band overscroll, edge fade, draggable scrollbar)
- `BlockIconRenderer` (high-resolution cached 3D block/item icons)
- `LucideIcon` & `NightIcon` (bundled vector-crisp icons and item/block icons)
- `StudioSoundSink` & `NightSounds` (custom UI click, tab, toggle, and notification audio)

```java
package com.example.mymod.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nightlib.asset.LucideIcon;
import dev.nightlib.asset.NightIcon;
import dev.nightlib.audio.NightSounds;
import dev.nightlib.audio.StudioSoundSink;
import dev.nightlib.model.NightHitRect;
import dev.nightlib.render.BlockIconRenderer;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.SmoothScroller;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightTheme;
import dev.nightlib.theme.NightThemeContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

public final class CustomGlassGalleryScreen extends Screen {
    private static final class GalleryRow {
        final String name;
        final String subtitle;
        final Block block;
        final int fallbackColor;
        boolean enabled;
        float animToggle;
        float animHover;
        NightHitRect rect = NightHitRect.EMPTY;

        GalleryRow(String name, String subtitle, Block block, int fallbackColor, boolean enabled) {
            this.name = name;
            this.subtitle = subtitle;
            this.block = block;
            this.fallbackColor = fallbackColor;
            this.enabled = enabled;
            this.animToggle = enabled ? 1.0f : 0.0f;
        }
    }

    private final StudioSoundSink sounds = new StudioSoundSink();
    private final SmoothScroller scroller = new SmoothScroller();
    private final List<GalleryRow> rows = new ArrayList<>();

    private long lastFrameNanos = System.nanoTime();
    private float openProgress = 0.0f;
    private float elapsedSeconds = 0.0f;

    public CustomGlassGalleryScreen() {
        super(Component.literal("Block Gallery"));
        rows.add(new GalleryRow("Crying Obsidian", "High-res PiP block icon", Blocks.CRYING_OBSIDIAN, 0xFFA855F7, true));
        rows.add(new GalleryRow("Respawn Anchor", "Smooth switch & glow", Blocks.RESPAWN_ANCHOR, 0xFF8B5CF6, true));
        rows.add(new GalleryRow("Amethyst Block", "Themed glass surface", Blocks.AMETHYST_BLOCK, 0xFFC084FC, false));
        rows.add(new GalleryRow("Diamond Ore", "Crisp Satoshi kerning", Blocks.DIAMOND_ORE, 0xFF22D3EE, true));
        rows.add(new GalleryRow("Emerald Block", "Gradient text rendering", Blocks.EMERALD_BLOCK, 0xFF2ED89A, false));
        rows.add(new GalleryRow("Gold Block", "Inertial smooth scroller", Blocks.GOLD_BLOCK, 0xFFF59E0B, false));
        rows.add(new GalleryRow("Beacon", "Hardware scissor clip", Blocks.BEACON, 0xFF38BDF8, true));
        rows.add(new GalleryRow("Ancient Debris", "Edge fade alpha", Blocks.ANCIENT_DEBRIS, 0xFF92400E, false));
    }

    @Override
    protected void init() {
        super.init();
        sounds.playOpen();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        sounds.playClose();
        super.onClose();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        NightTheme theme = NightThemeContext.current();
        if (minecraft.level == null) {
            extractPanorama(graphics, partialTick);
        }
        if (theme.blurEnabled()) {
            extractBlurredBackground(graphics);
        }
        int scrim = theme.backdropScrimAlpha(NightRender.easeOutCubic(openProgress));
        if (scrim > 0) {
            graphics.fill(0, 0, width, height, NightColor.argb(scrim, 8, 10, 15));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Always call BlockIconRenderer.beginGuiFrame() once per frame in custom screens!
        BlockIconRenderer.beginGuiFrame();

        long now = System.nanoTime();
        float dt = Math.clamp(Math.max(0L, now - lastFrameNanos) / 1_000_000_000.0f, 0.0005f, 0.05f);
        lastFrameNanos = now;

        NightTheme theme = NightThemeContext.current();
        float animDt = dt * theme.animationSpeedScale();
        elapsedSeconds += dt;
        openProgress = Math.min(1.0f, openProgress + animDt * 5.0f);
        float alpha = NightRender.easeOutCubic(openProgress);

        float panelW = Math.min(360f, width - 24f);
        float panelH = Math.min(280f, height - 24f);
        float px = (width - panelW) * 0.5f;
        float py = (height - panelH) * 0.5f + (1.0f - alpha) * 8.0f;
        float radius = 14.0f * theme.cornerRadiusScale();

        // 1. Main glass panel + soft drop shadow
        NightRender.drawRoundedShadow(
            graphics, px, py + 2f, panelW, panelH, radius, 14f,
            NightColor.argb(Math.round(130f * alpha), 0, 0, 0)
        );
        NightRender.drawGlassCard(
            graphics, px, py, panelW, panelH, radius,
            theme.windowTopColor(Math.round(240f * alpha)),
            theme.windowBottomColor(Math.round(248f * alpha)),
            NightColor.argb(Math.round(68f * alpha), 225, 234, 252),
            NightColor.argb(Math.round(24f * alpha), 195, 208, 235)
        );

        // 2. Header with LucideIcon, SatoshiFont + TextGradient, and animated progress arc
        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();

        NightRender.drawIconBadge(graphics, LucideIcon.SPARKLES, px + 12f, py + 11f, 20f, 0.85f, alpha, theme);
        SatoshiFont.draw(
            graphics, "Block Gallery",
            px + 38f, py + 13.5f, 7.6f,
            TextGradient.pearl(alpha, accent, 0.35f, theme),
            SatoshiWeight.SEMIBOLD
        );
        SatoshiFont.draw(
            graphics, "Custom NightRender + SmoothScroller demo",
            px + 38f, py + 23.0f, 4.7f,
            TextGradient.mist(0.86f * alpha, theme),
            SatoshiWeight.MEDIUM
        );

        // Animated progress ring showing how many rows are enabled
        long activeCount = rows.stream().filter(r -> r.enabled).count();
        float ratio = rows.isEmpty() ? 0f : (float) activeCount / (float) rows.size();
        float ringCx = px + panelW - 22f;
        float ringCy = py + 21f;
        NightRender.drawCircleOutline(graphics, ringCx, ringCy, 9f, 1.8f, NightColor.argb(Math.round(36f * alpha), 255, 255, 255));
        if (ratio > 0.01f) {
            NightRender.drawArcRing(
                graphics, ringCx, ringCy, 9f, 1.8f,
                (float) (-Math.PI * 0.5),
                (float) (Math.PI * 2.0 * ratio),
                NightColor.multiplyAlpha(accent, alpha),
                NightColor.multiplyAlpha(secondary, alpha)
            );
        }
        SatoshiFont.drawCentered(
            graphics, String.valueOf(activeCount),
            ringCx, ringCy - 2.4f, 4.8f,
            TextGradient.accent(alpha, accent, theme),
            SatoshiWeight.SEMIBOLD
        );

        // Subtle divider line
        NightRender.drawLine(
            graphics, px + 12f, py + 38f, px + panelW - 12f, py + 38f,
            1.0f,
            NightColor.argb(Math.round(32f * alpha), 220, 230, 248),
            NightColor.argb(Math.round(12f * alpha), 220, 230, 248),
            0.0f
        );

        // 3. Scrollable list viewport with SmoothScroller
        float listX = px + 12f;
        float listW = panelW - 32f;
        float viewTop = py + 44f;
        float viewBottom = py + panelH - 12f;
        float viewportH = Math.max(40f, viewBottom - viewTop);
        float rowH = 36f;
        float rowGap = 6f;
        float contentH = rows.size() * rowH + Math.max(0, rows.size() - 1) * rowGap;

        scroller.updateBounds(Math.max(0f, contentH - viewportH), viewportH, contentH);
        scroller.update(animDt, dt);

        NightRender.enableScissor(
            graphics,
            (int) Math.floor(listX - 2f),
            (int) Math.floor(viewTop),
            (int) Math.ceil(listX + listW + 2f),
            (int) Math.ceil(viewBottom)
        );

        float scrollOff = scroller.visualOffset();
        for (int i = 0; i < rows.size(); i++) {
            GalleryRow row = rows.get(i);
            float ry = viewTop + i * (rowH + rowGap) - scrollOff + scroller.accordionShift(i, rows.size());

            if (ry + rowH < viewTop - 6f || ry > viewBottom + 6f) {
                row.rect = NightHitRect.EMPTY;
                continue;
            }

            row.rect = new NightHitRect(listX, ry, listW, rowH);
            boolean hovered = mouseY >= viewTop && mouseY <= viewBottom && row.rect.contains(mouseX, mouseY);
            row.animHover = NightRender.approachExp(row.animHover, hovered ? 1.0f : 0.0f, 18.0f, animDt);
            row.animToggle = NightRender.approachExp(row.animToggle, row.enabled ? 1.0f : 0.0f, 18.0f, animDt);

            float rowAlpha = alpha * scroller.edgeFadeAlpha(ry, rowH, viewTop, viewBottom);
            float cardR = 9.0f * theme.cornerRadiusScale();
            float normX = hovered ? Math.clamp((mouseX - listX) / listW, 0f, 1f) : 0.5f;
            float normY = hovered ? Math.clamp((mouseY - ry) / rowH, 0f, 1f) : 0.5f;

            // Dynamic hover-reactive glass card
            NightRender.drawDynamicThemedGlassCard(
                graphics, listX, ry, listW, rowH, cardR,
                34f, 18f, 54f, 22f,
                rowAlpha, row.animToggle * 0.65f, row.animHover,
                normX, normY, elapsedSeconds + i * 0.4f,
                theme
            );

            // 3D cached high-res block icon via BlockIconRenderer
            BlockIconRenderer.drawBlockIcon(
                graphics, row.block, null, row.fallbackColor,
                listX + 9f, ry + (rowH - 18f) * 0.5f, 18f, rowAlpha
            );

            String title = SatoshiFont.ellipsize(row.name, listW - 82f, 5.8f, SatoshiWeight.SEMIBOLD);
            SatoshiFont.draw(
                graphics, title,
                listX + 34f, ry + 8.5f, 5.8f,
                TextGradient.pearl(rowAlpha, accent, row.animToggle * 0.35f, theme),
                SatoshiWeight.SEMIBOLD
            );
            SatoshiFont.draw(
                graphics, row.subtitle,
                listX + 34f, ry + 19.5f, 4.6f,
                TextGradient.mist(0.84f * rowAlpha, theme),
                SatoshiWeight.MEDIUM
            );

            NightRender.drawSwitch(
                graphics,
                listX + listW - 32f, ry + (rowH - 12f) * 0.5f,
                22f, 12f,
                row.animToggle, row.animHover, rowAlpha, theme
            );
        }

        NightRender.disableScissor(graphics);

        // 4. Draggable SmoothScroller track & thumb
        scroller.drawScrollbar(
            graphics,
            px + panelW - 14f, viewTop, viewBottom,
            mouseX, mouseY, animDt, alpha, true, theme
        );
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        float mx = (float) event.x();
        float my = (float) event.y();
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            if (scroller.hitTestScrollbar(mx, my)) {
                scroller.setDragging(true);
                scroller.dragToLocalY(my);
                return true;
            }
            for (GalleryRow row : rows) {
                if (row.rect.contains(mx, my)) {
                    row.enabled = !row.enabled;
                    sounds.playToggle(row.enabled);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (scroller.isDragging()) {
            scroller.dragToLocalY((float) event.y());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (scroller.isDragging()) {
            scroller.setDragging(false);
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroller.onWheel((float) (-scrollY * 26.0));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    /**
     * Example: playing a raw NightSounds event directly via Minecraft's SoundManager.
     */
    public static void playRawChime() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getSoundManager() != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(NightSounds.NOTIFY_POP, 1.0f, 0.72f));
        }
    }

    /**
     * Example: drawing an ItemStack icon via NightIcon or BlockIconRenderer directly.
     */
    public static void drawCustomIcons(GuiGraphicsExtractor graphics, float x, float y, float alpha) {
        // Via NightIcon factories + NightRender.drawIcon:
        NightIcon crystal = NightIcon.ofItem(Items.END_CRYSTAL);
        NightIcon obsidian = NightIcon.ofBlock(Blocks.OBSIDIAN, 0xFF6D28D9);
        NightRender.drawIcon(graphics, crystal, x, y, 16f, NightColor.argb(Math.round(255f * alpha), 255, 255, 255));
        NightRender.drawIcon(graphics, obsidian, x + 22f, y, 16f, NightColor.argb(Math.round(255f * alpha), 255, 255, 255));

        // Or directly via BlockIconRenderer:
        BlockIconRenderer.drawBlockIcon(graphics, "minecraft:amethyst_cluster", 0xFFA855F7, x + 44f, y, 16f, alpha);
        BlockIconRenderer.drawItemStackIcon(graphics, new ItemStack(Items.NETHER_STAR), null, 0xFFFDE047, x + 66f, y, 16f, alpha);
    }
}
```

## Quick Reference Snippets

### `NightColor` Utilities

```java
import dev.nightlib.render.NightColor;

int packed   = NightColor.argb(220, 59, 130, 246);
int faded    = NightColor.multiplyAlpha(packed, 0.5f);
int reAlpha  = NightColor.withAlpha(packed, 180);
int blended  = NightColor.lerp(0xFF3B82F6, 0xFF2ED89A, 0.5f);
int fromHsb  = NightColor.hsbToArgb(215f, 0.80f, 0.96f, 255);
float[] hsba = NightColor.argbToHsba(packed); // {hueDeg, satNorm, briNorm, alphaNorm}
String hex   = NightColor.toHexString(packed, true); // "#DC3B82F6"
Integer col  = NightColor.parseHex("#3B82F6", false); // 0xFF3B82F6 (or null if invalid)
```

### `SatoshiFont` Wrapping & Alignment

```java
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

// Left, centered, and right-aligned drawing (graphics is a GuiGraphicsExtractor)
SatoshiFont.draw(graphics, "Left", x, y, 6.0f, TextGradient.pearl(1f, theme.accentColor(), 0.3f, theme), SatoshiWeight.SEMIBOLD);
SatoshiFont.drawCentered(graphics, "Center", cx, y, 6.0f, TextGradient.accent(1f, theme.accentColor(), theme), SatoshiWeight.SEMIBOLD);
SatoshiFont.drawRight(graphics, "Right", rightX, y, 5.2f, TextGradient.silver(0.9f, theme), SatoshiWeight.MEDIUM);

// Multiline word wrap
List<String> lines = SatoshiFont.wrapLines(longText, 180f, 5.0f, SatoshiWeight.MEDIUM);
float ly = y;
for (String line : lines) {
    SatoshiFont.draw(graphics, line, x, ly, 5.0f, TextGradient.mist(0.9f, theme), SatoshiWeight.MEDIUM);
    ly += 7.2f;
}
```

### `NightSounds` & `StudioSoundSink`

NightLib registers 8 `SoundEvent` constants in `dev.nightlib.audio.NightSounds` (initialized automatically by `NightLib#onInitialize()`):

| `NightSounds` Constant | Sound ID | Used For |
| --- | --- | --- |
| `NightSounds.UI_CLICK` | `nightlib:ui_click` | Glass button clicks |
| `NightSounds.UI_TICK` | `nightlib:ui_tick` | Tab switches, minimal ticks, slider scrubs |
| `NightSounds.UI_TYPE` | `nightlib:ui_type` | Typing clicks and `THOCK` keyboard profile |
| `NightSounds.MODULE_ON` | `nightlib:module_on` | Toggle enabled chime |
| `NightSounds.MODULE_OFF` | `nightlib:module_off` | Toggle disabled chime / error cue |
| `NightSounds.NOTIFY_POP` | `nightlib:notify_pop` | Notification pop and confirmation sound |
| `NightSounds.GUI_OPEN` | `nightlib:gui_open` | Window open transition |
| `NightSounds.GUI_CLOSE` | `nightlib:gui_close` | Window close transition |

`StudioSoundSink` wraps these with rate-limited typing/scrubbing and five sound profiles (`StudioSoundSink.Profile.GLASS`, `THOCK`, `MINIMAL`, `VANILLA`, `MUTED`):

```java
import dev.nightlib.audio.StudioSoundSink;

StudioSoundSink sink = new StudioSoundSink();
sink.setProfile(StudioSoundSink.Profile.THOCK);
sink.setVolume(0.85f);       // clamped 0.0 - 1.5
sink.setToggleChimes(true);
sink.setEnabled(true);

sink.playClick();
sink.playTab(1.08f);
sink.playSliderScrub(0.5f);  // rate-limited to 40 ms
sink.playTypeKey();          // rate-limited to 24 ms with subtle pitch jitter
sink.playToggle(true);
sink.playNotify();
sink.playError();
```

{% hint style="warning" %}
If you render 3D block or item icons with `BlockIconRenderer` or `NightRender.drawIcon(graphics, NightIcon.ofItem(...), ...)` inside your own custom `Screen` (not `NightScreen` or `NightHudEditorScreen`), remember to call `BlockIconRenderer.beginGuiFrame()` at the start of `extractRenderState(...)` so the shared `GuiItemAtlas` advances its frame boundary (`endFrame()`) and animated item models refresh cleanly once per frame.
{% endhint %}
