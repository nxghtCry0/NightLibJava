// src/main/java/dev/nightlib/notify/NightNotificationOverlay.java
package dev.nightlib.notify;

import dev.nightlib.asset.LucideIcon;
import dev.nightlib.asset.NightIcon;
import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class NightNotificationOverlay {
    public static final class Entry {
        public final long id;
        public final String title;
        public final String tag;
        public final String subtitle;
        public final NightIcon icon;
        public final NightNotificationKind kind;
        public final long createdNanos;
        public final float durationSec;
        public float animSlide;
        public float animY = -1.0f;

        public Entry(
            long id, String title, String tag, String subtitle,
            NightIcon icon, NightNotificationKind kind,
            long createdNanos, float durationSec
        ) {
            this.id = id;
            this.title = title;
            this.tag = tag;
            this.subtitle = subtitle;
            this.icon = icon;
            this.kind = kind;
            this.createdNanos = createdNanos;
            this.durationSec = durationSec;
        }
    }

    private NightNotificationConfig config;
    private final CopyOnWriteArrayList<Entry> entries = new CopyOnWriteArrayList<>();
    private long nextId = 1L;
    private long lastRenderNanos = System.nanoTime();

    public NightNotificationOverlay() {
        this(NightNotificationConfig.defaults());
    }

    public NightNotificationOverlay(NightNotificationConfig config) {
        this.config = config != null ? config : NightNotificationConfig.defaults();
    }

    public NightNotificationConfig config() {
        return config;
    }

    public void setConfig(NightNotificationConfig config) {
        if (config != null) {
            this.config = config;
        }
    }

    public boolean hasActiveNotifications() {
        return config.enabled().getAsBoolean() && !entries.isEmpty();
    }

    public void clear() {
        entries.clear();
    }

    public void pushInfo(String title, String subtitle) {
        push(title, "INFO", subtitle, LucideIcon.BELL, NightNotificationKind.INFO, false);
    }

    public void pushWarning(String title, String subtitle) {
        push(title, "WARN", subtitle, LucideIcon.DANGER, NightNotificationKind.WARNING, false);
    }

    public void pushError(String title, String subtitle) {
        push(title, "ERR", subtitle, LucideIcon.DANGER, NightNotificationKind.ERROR, false);
    }

    public void pushToggle(String title, String subtitle, NightIcon icon, boolean enabled) {
        push(
            title,
            enabled ? "ON" : "OFF",
            subtitle,
            icon != null ? icon : LucideIcon.POWER,
            enabled ? NightNotificationKind.ENABLED : NightNotificationKind.DISABLED,
            true
        );
    }

    public synchronized void push(
        String title,
        String tag,
        String subtitle,
        NightIcon icon,
        NightNotificationKind kind,
        boolean dedupeToggle
    ) {
        if (!config.enabled().getAsBoolean()) {
            return;
        }
        float dur = Math.clamp((float) config.durationSeconds().getAsDouble(), 1.0f, 6.0f);
        long now = System.nanoTime();
        if (dedupeToggle) {
            entries.removeIf(it ->
                it.title.equals(title)
                    && (it.kind == NightNotificationKind.ENABLED || it.kind == NightNotificationKind.DISABLED)
                    && (kind == NightNotificationKind.ENABLED || kind == NightNotificationKind.DISABLED)
            );
        }
        while (entries.size() >= 5) {
            entries.remove(0);
        }
        entries.add(new Entry(
            nextId++,
            title != null ? title : "",
            tag != null ? tag : "INFO",
            subtitle != null ? subtitle : "",
            icon != null ? icon : LucideIcon.BELL,
            kind != null ? kind : NightNotificationKind.INFO,
            now,
            dur
        ));
    }

    public void renderHud(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (config.suppressHudForScreen().test(mc.gui.screen())) {
            return;
        }
        if (!config.enabled().getAsBoolean()) {
            entries.clear();
            return;
        }
        if (entries.isEmpty()) {
            return;
        }

        int guiW = mc.getWindow().getGuiScaledWidth();
        int guiH = mc.getWindow().getGuiScaledHeight();
        if (guiW <= 0 || guiH <= 0) {
            return;
        }

        renderStack(graphics, guiW, guiH, false, 1.0f);
    }

    public void renderInsidePanel(GuiGraphicsExtractor graphics, float panelW, float panelH, float panelAlpha) {
        if (!config.enabled().getAsBoolean() || entries.isEmpty()) {
            return;
        }
        renderStack(graphics, panelW, panelH, true, panelAlpha);
    }

    private void renderStack(
        GuiGraphicsExtractor graphics,
        float areaW, float areaH,
        boolean insidePanel, float masterAlpha
    ) {
        long now = System.nanoTime();
        float dt = Math.clamp(Math.max(0L, now - lastRenderNanos) / 1_000_000_000.0f, 0.0005f, 0.05f);
        lastRenderNanos = now;

        NightNotificationLayout layout = config.layout().get();
        boolean compact = layout == NightNotificationLayout.COMPACT || insidePanel;
        float cardW = insidePanel ? 164.0f : (compact ? 158.0f : 190.0f);
        float cardH = insidePanel ? 28.0f : (compact ? 26.0f : 34.0f);
        float gap = 6.0f;

        boolean topDown = !insidePanel && (layout == NightNotificationLayout.TOP_RIGHT || layout == NightNotificationLayout.TOP_LEFT);
        boolean leftSide = !insidePanel && (layout == NightNotificationLayout.TOP_LEFT || layout == NightNotificationLayout.BOTTOM_LEFT);
        boolean centered = !insidePanel && layout == NightNotificationLayout.CENTER;

        List<Entry> expired = new ArrayList<>();
        List<Entry> snapshot = new ArrayList<>(entries);

        for (int idx = 0, n = snapshot.size(); idx < n; idx++) {
            Entry entry = snapshot.get(idx);
            float age = Math.max(0L, now - entry.createdNanos) / 1_000_000_000.0f;
            if (age >= entry.durationSec) {
                expired.add(entry);
                continue;
            }
            int reverseIdx = n - 1 - idx;
            float marginY = insidePanel ? 12.0f : (centered ? 50.0f : 14.0f);
            float targetY = topDown
                ? (marginY + reverseIdx * (cardH + gap))
                : (areaH - marginY - cardH - reverseIdx * (cardH + gap));
            entry.animY = entry.animY < 0.0f ? targetY : NightRender.approachExp(entry.animY, targetY, 18.0f, dt);

            float outRem = Math.max(0.0f, entry.durationSec - age);
            float targetSlide = outRem < 0.24f ? Math.clamp(outRem / 0.24f, 0.0f, 1.0f) : 1.0f;
            entry.animSlide = NightRender.approachExp(entry.animSlide, targetSlide, 18.0f, dt);

            float marginX = insidePanel ? 12.0f : 14.0f;
            float baseX = centered ? (areaW - cardW) * 0.5f : (leftSide ? marginX : (areaW - cardW - marginX));
            float slideOffset = centered ? 0.0f : (leftSide ? -(1.0f - entry.animSlide) * 20.0f : (1.0f - entry.animSlide) * 20.0f);
            float alpha = Math.clamp(entry.animSlide * masterAlpha, 0.0f, 1.0f);
            drawCard(graphics, entry, baseX + slideOffset, entry.animY, cardW, cardH, age, alpha, compact);
        }

        if (!expired.isEmpty()) {
            entries.removeAll(expired);
        }
    }

    private void drawCard(
        GuiGraphicsExtractor graphics,
        Entry entry,
        float x, float y, float w, float h,
        float ageSec, float alpha, boolean compact
    ) {
        if (alpha <= 0.02f) {
            return;
        }
        NightTheme theme = config.theme().get();
        float r = Math.min(h * 0.45f, 10.0f * theme.cornerRadiusScale());
        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();
        int statusColor = switch (entry.kind) {
            case ENABLED, INFO -> accent;
            case DISABLED, ERROR -> theme.dangerColor();
            case WARNING -> theme.warningColor();
            case ACTION -> secondary;
        };

        NightRender.drawRoundedShadow(graphics, x, y + 1.2f, w, h, r, 6.0f, NightColor.argb(Math.round(92f * alpha), 0, 0, 0));

        int topBg = theme.windowTopColor(Math.clamp(Math.round(236f * alpha), 0, 250));
        int botBg = theme.windowBottomColor(Math.clamp(Math.round(244f * alpha), 0, 252));
        int topRim = NightColor.lerp(
            NightColor.argb(Math.round(64f * alpha), 225, 234, 252),
            NightColor.multiplyAlpha(statusColor, 0.78f * alpha),
            entry.kind == NightNotificationKind.DISABLED ? 0.35f : 0.55f
        );
        int botRim = NightColor.argb(Math.round(26f * alpha), 205, 216, 238);
        NightRender.drawGlassCard(graphics, x, y, w, h, r, topBg, botBg, topRim, botRim);

        float badgeSz = compact ? 16.0f : 20.0f;
        float bx = x + 7.0f;
        float by = y + (h - badgeSz) * 0.5f - 0.8f;
        NightRender.drawRoundedRect(graphics, bx, by, badgeSz, badgeSz, badgeSz * 0.42f, NightColor.multiplyAlpha(statusColor, 0.22f * alpha));
        float iconSz = entry.icon.isItemIcon() ? badgeSz * 0.76f : badgeSz * 0.56f;
        int iconTint = entry.icon.isItemIcon()
            ? NightColor.argb(Math.round(255f * alpha), 255, 255, 255)
            : NightColor.multiplyAlpha(statusColor, alpha);
        NightRender.drawIcon(graphics, entry.icon, bx + (badgeSz - iconSz) * 0.5f, by + (badgeSz - iconSz) * 0.5f, iconSz, iconTint);

        float textX = bx + badgeSz + 7.0f;
        float tagFont = compact ? 4.4f : 4.6f;
        float tagW = SatoshiFont.width(entry.tag, tagFont, SatoshiWeight.SEMIBOLD) + 8.0f;
        float tagH = compact ? 10.0f : 11.0f;
        float tagX = x + w - tagW - 7.0f;
        float tagY = compact ? y + (h - tagH) * 0.5f - 0.8f : y + 6.2f;

        NightRender.drawRoundedRect(graphics, tagX, tagY, tagW, tagH, tagH * 0.5f, NightColor.multiplyAlpha(statusColor, 0.24f * alpha));
        SatoshiFont.drawCentered(graphics, entry.tag, tagX + tagW * 0.5f, tagY + (tagH - tagFont) * 0.5f, tagFont, TextGradient.pearl(alpha, statusColor, 0.45f, theme), SatoshiWeight.SEMIBOLD);

        float maxTitleW = Math.max(40.0f, tagX - textX - 5.0f);
        float titleSize = compact ? 5.5f : 6.0f;
        float titleY = compact ? y + (h - titleSize) * 0.5f - 0.8f : y + 6.4f;
        SatoshiFont.draw(
            graphics,
            SatoshiFont.ellipsize(entry.title, maxTitleW, titleSize, SatoshiWeight.SEMIBOLD),
            textX, titleY, titleSize, TextGradient.pearl(alpha, statusColor, 0.28f, theme), SatoshiWeight.SEMIBOLD
        );

        if (!compact) {
            float subSize = 4.6f;
            float subY = y + 18.6f;
            float maxSubW = Math.max(50.0f, w - (textX - x) - 8.0f);
            SatoshiFont.draw(
                graphics,
                SatoshiFont.ellipsize(entry.subtitle, maxSubW, subSize, SatoshiWeight.MEDIUM),
                textX, subY, subSize, TextGradient.mist(0.86f * alpha, theme), SatoshiWeight.MEDIUM
            );
        }

        float lifeFrac = Math.clamp(1.0f - (ageSec / entry.durationSec), 0.0f, 1.0f);
        float barPad = 7.0f;
        float barMaxW = Math.max(10.0f, w - barPad * 2.0f);
        float barW = barMaxW * lifeFrac;
        if (barW > 1.2f) {
            NightRender.drawRoundedRect(graphics, x + barPad, y + h - 2.6f, barW, 1.4f, 0.7f, NightColor.multiplyAlpha(statusColor, 0.85f * alpha));
        }
    }
}
