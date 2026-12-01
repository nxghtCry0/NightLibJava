// src/main/java/dev/nightlib/hud/NightHudElement.java
package dev.nightlib.hud;

import dev.nightlib.asset.LucideIcon;
import dev.nightlib.asset.NightIcon;
import dev.nightlib.model.NightCard;
import dev.nightlib.model.NightCatalog;
import dev.nightlib.model.NightControl;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

public abstract class NightHudElement {
    @FunctionalInterface
    public interface CustomRenderer {
        void render(GuiGraphicsExtractor graphics, NightTheme theme, float width, float height, float alpha, boolean previewInEditor);
    }

    private final String id;
    private final String title;
    private final NightIcon icon;
    private final NightHudAnchor defaultAnchor;
    private final float defaultOffsetX;
    private final float defaultOffsetY;
    private final boolean defaultEnabled;
    private final float defaultOpacity;
    private final List<NightControl> settings = new ArrayList<>();

    private NightHudAnchor anchor;
    private float offsetX;
    private float offsetY;
    private float scale = 1.0f;
    private float opacity = 1.0f;
    private boolean enabled = true;

    protected NightHudElement(
        String id,
        String title,
        NightIcon icon,
        NightHudAnchor defaultAnchor,
        float defaultOffsetX,
        float defaultOffsetY,
        boolean defaultEnabled
    ) {
        this(id, title, icon, defaultAnchor, defaultOffsetX, defaultOffsetY, defaultEnabled, 1.0f);
    }

    protected NightHudElement(
        String id,
        String title,
        NightIcon icon,
        NightHudAnchor defaultAnchor,
        float defaultOffsetX,
        float defaultOffsetY,
        boolean defaultEnabled,
        float defaultOpacity
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.title = Objects.requireNonNull(title, "title");
        this.icon = icon != null ? icon : LucideIcon.LAYERS;
        this.defaultAnchor = defaultAnchor != null ? defaultAnchor : NightHudAnchor.TOP_LEFT;
        this.defaultOffsetX = defaultOffsetX;
        this.defaultOffsetY = defaultOffsetY;
        this.defaultEnabled = defaultEnabled;
        this.defaultOpacity = Math.clamp(defaultOpacity, 0.0f, 1.0f);
        this.anchor = this.defaultAnchor;
        this.offsetX = defaultOffsetX;
        this.offsetY = defaultOffsetY;
        this.enabled = defaultEnabled;
        this.opacity = this.defaultOpacity;
    }

    public final String id() { return id; }
    public final String title() { return title; }
    public final NightIcon icon() { return icon; }
    public final NightHudAnchor anchor() { return anchor; }
    public final void setAnchor(NightHudAnchor anchor) { this.anchor = anchor != null ? anchor : NightHudAnchor.TOP_LEFT; }
    public final float offsetX() { return offsetX; }
    public final void setOffsetX(float offsetX) { this.offsetX = offsetX; }
    public final float offsetY() { return offsetY; }
    public final void setOffsetY(float offsetY) { this.offsetY = offsetY; }
    public final float scale() { return scale; }
    public final void setScale(float scale) { this.scale = Math.clamp(scale, 0.5f, 2.0f); }
    public final float opacity() { return opacity; }
    public final void setOpacity(float opacity) { this.opacity = Math.clamp(opacity, 0.0f, 1.0f); }
    public final boolean isEnabled() { return enabled; }
    public final void setEnabled(boolean enabled) { this.enabled = enabled; }
    public final List<NightControl> settings() { return Collections.unmodifiableList(settings); }

    public final <C extends NightControl> C addSetting(C control) {
        if (control != null) {
            settings.add(control);
        }
        return control;
    }

    public final NightControl.Toggle toggleSetting(String id, String label, boolean defaultVal, Consumer<Boolean> onChanged) {
        return addSetting(new NightControl.Toggle(id, label, defaultVal, "", LucideIcon.SLIDERS_HORIZONTAL, onChanged));
    }

    public final NightControl.Slider sliderSetting(
        String id, String label, float defaultVal, float min, float max, float step, String suffix, int decimals, Consumer<Float> onChanged
    ) {
        return addSetting(new NightControl.Slider(id, label, defaultVal, min, max, step, suffix, decimals, "", LucideIcon.SLIDERS_HORIZONTAL, onChanged));
    }

    public final NightControl.Select selectSetting(String id, String label, List<String> options, int defaultIdx, Consumer<Integer> onChanged) {
        return addSetting(new NightControl.Select(id, label, options, defaultIdx, "", LucideIcon.LAYERS, onChanged));
    }

    public final void resetPlacement() {
        this.anchor = defaultAnchor;
        this.offsetX = defaultOffsetX;
        this.offsetY = defaultOffsetY;
        this.scale = 1.0f;
        this.opacity = defaultOpacity;
        this.enabled = defaultEnabled;
    }

    public abstract float measureWidth(NightTheme theme, boolean previewInEditor);

    public abstract float measureHeight(NightTheme theme, boolean previewInEditor);

    public abstract void renderContent(
        GuiGraphicsExtractor graphics,
        NightTheme theme,
        float width,
        float height,
        float alpha,
        boolean previewInEditor
    );

    public static NightHudElement custom(
        String id,
        String title,
        NightIcon icon,
        NightHudAnchor anchor,
        float offsetX,
        float offsetY,
        float width,
        float height,
        CustomRenderer renderer
    ) {
        return new NightHudElement(id, title, icon, anchor, offsetX, offsetY, true) {
            @Override
            public float measureWidth(NightTheme theme, boolean previewInEditor) {
                return width;
            }

            @Override
            public float measureHeight(NightTheme theme, boolean previewInEditor) {
                return height;
            }

            @Override
            public void renderContent(GuiGraphicsExtractor graphics, NightTheme theme, float w, float h, float alpha, boolean previewInEditor) {
                renderer.render(graphics, theme, w, h, alpha, previewInEditor);
            }
        };
    }

    public static NightHudElement watermark(String id, Supplier<String> brandText, NightIcon brandIcon) {
        NightHudElement elem = new NightHudElement(id, "Watermark", brandIcon, NightHudAnchor.TOP_LEFT, 10.0f, 10.0f, true) {
            private final NightControl.Toggle showFps = toggleSetting(id + "_show_fps", "Show FPS", true, null);
            private final NightControl.Toggle showBg = toggleSetting(id + "_show_bg", "Background", true, null);

            private String buildText() {
                String base = brandText.get();
                String cleanBase = (base != null && !base.isBlank()) ? base : "NightLib";
                if (!showFps.get()) {
                    return cleanBase;
                }
                Minecraft mc = Minecraft.getInstance();
                int fps = mc != null ? mc.getFps() : 60;
                return cleanBase + "  •  " + fps + " FPS";
            }

            @Override
            public float measureWidth(NightTheme theme, boolean previewInEditor) {
                return SatoshiFont.width(buildText(), 5.8f, SatoshiWeight.SEMIBOLD) + 28.0f;
            }

            @Override
            public float measureHeight(NightTheme theme, boolean previewInEditor) {
                return 20.0f;
            }

            @Override
            public void renderContent(GuiGraphicsExtractor graphics, NightTheme theme, float w, float h, float alpha, boolean previewInEditor) {
                float r = Math.min(h * 0.5f, 9.0f * theme.cornerRadiusScale());
                int accent = theme.accentColor();
                if (showBg.get()) {
                    NightRender.drawRoundedShadow(graphics, 0f, 1f, w, h, r, 5f, NightColor.argb(Math.round(78f * alpha), 0, 0, 0));
                    NightRender.drawGlassCard(
                        graphics, 0f, 0f, w, h, r,
                        theme.windowTopColor(Math.round(230f * alpha)),
                        theme.windowBottomColor(Math.round(240f * alpha)),
                        NightColor.multiplyAlpha(accent, 0.65f * alpha),
                        NightColor.argb(Math.round(28f * alpha), 255, 255, 255)
                    );
                }
                NightRender.drawIcon(graphics, icon(), 7.0f, (h - 10.5f) * 0.5f, 10.5f, NightColor.multiplyAlpha(accent, alpha));
                SatoshiFont.draw(
                    graphics,
                    buildText(),
                    21.5f,
                    (h - 5.8f) * 0.5f,
                    5.8f,
                    TextGradient.pearl(alpha, accent, 0.30f, theme),
                    SatoshiWeight.SEMIBOLD
                );
            }
        };
        return elem;
    }

    public static NightHudElement activeCardsList(String id, NightCatalog catalog) {
        return new NightHudElement(id, "Enabled Cards", LucideIcon.LAYERS, NightHudAnchor.TOP_RIGHT, -10.0f, 10.0f, false) {
            private final NightControl.Toggle showBg = toggleSetting(id + "_show_bg", "Background", true, null);

            private List<String> entries(boolean preview) {
                List<String> active = catalog.allCards().stream()
                    .filter(c -> c.isToggleable() && c.isEnabled())
                    .map(NightCard::title)
                    .sorted(Comparator.comparingDouble((String s) -> -SatoshiFont.width(s, 5.4f, SatoshiWeight.SEMIBOLD)))
                    .toList();
                if (active.isEmpty() && preview) {
                    return List.of("Auto Sprint", "Fullbright");
                }
                return active;
            }

            @Override
            public float measureWidth(NightTheme theme, boolean previewInEditor) {
                List<String> list = entries(previewInEditor);
                if (list.isEmpty()) return 96.0f;
                float maxW = 60.0f;
                for (String s : list) {
                    maxW = Math.max(maxW, SatoshiFont.width(s, 5.4f, SatoshiWeight.SEMIBOLD) + 16.0f);
                }
                return maxW;
            }

            @Override
            public float measureHeight(NightTheme theme, boolean previewInEditor) {
                List<String> list = entries(previewInEditor);
                if (list.isEmpty()) return previewInEditor ? 32.0f : 0.0f;
                return list.size() * 15.5f;
            }

            @Override
            public void renderContent(GuiGraphicsExtractor graphics, NightTheme theme, float w, float h, float alpha, boolean previewInEditor) {
                List<String> list = entries(previewInEditor);
                if (list.isEmpty()) return;
                boolean rightAligned = anchor().normX() >= 0.5f;
                int accent = theme.accentColor();
                int secondary = theme.secondaryAccentColor();
                float y = 0.0f;
                for (int i = 0; i < list.size(); i++) {
                    String name = list.get(i);
                    float pillW = SatoshiFont.width(name, 5.4f, SatoshiWeight.SEMIBOLD) + 13.0f;
                    float pillH = 13.8f;
                    float px = rightAligned ? (w - pillW) : 0.0f;
                    float colorT = list.size() > 1 ? (float) i / (list.size() - 1) : 0.0f;
                    int barCol = NightColor.lerp(accent, secondary, colorT);
                    float r = Math.min(5.5f, 5.5f * theme.cornerRadiusScale());
                    if (showBg.get()) {
                        NightRender.drawGlassCard(
                            graphics, px, y, pillW, pillH, r,
                            theme.windowTopColor(Math.round(220f * alpha)),
                            theme.windowBottomColor(Math.round(234f * alpha)),
                            NightColor.argb(Math.round(44f * alpha), 255, 255, 255),
                            NightColor.argb(Math.round(18f * alpha), 255, 255, 255)
                        );
                    }
                    float barX = rightAligned ? (px + pillW - 2.2f) : (px + 1.0f);
                    NightRender.drawRoundedRect(graphics, barX, y + 2.4f, 1.5f, pillH - 4.8f, 0.75f, NightColor.multiplyAlpha(barCol, alpha));
                    SatoshiFont.draw(
                        graphics, name,
                        rightAligned ? px + 5.5f : px + 6.8f,
                        y + (pillH - 5.4f) * 0.5f,
                        5.4f,
                        TextGradient.pearl(alpha, barCol, 0.34f, theme),
                        SatoshiWeight.SEMIBOLD
                    );
                    y += 15.5f;
                }
            }
        };
    }
}
