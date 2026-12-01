// src/main/java/dev/nightlib/hud/NightHudManager.java
package dev.nightlib.hud;

import dev.nightlib.theme.NightTheme;
import dev.nightlib.theme.NightThemeContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class NightHudManager {
    private final Map<String, NightHudElement> elements = new LinkedHashMap<>();
    private Supplier<NightTheme> themeSupplier = NightThemeContext::current;
    private volatile boolean masterEnabled = true;

    public NightHudManager() {
    }

    public NightHudManager(Supplier<NightTheme> themeSupplier) {
        if (themeSupplier != null) {
            this.themeSupplier = themeSupplier;
        }
    }

    public void setThemeSupplier(Supplier<NightTheme> themeSupplier) {
        if (themeSupplier != null) {
            this.themeSupplier = themeSupplier;
        }
    }

    public NightTheme theme() {
        return themeSupplier.get();
    }

    public boolean isMasterEnabled() {
        return masterEnabled;
    }

    public void setMasterEnabled(boolean masterEnabled) {
        this.masterEnabled = masterEnabled;
    }

    public NightHudManager register(NightHudElement element) {
        if (element != null) {
            elements.put(element.id(), element);
        }
        return this;
    }

    public NightHudElement find(String id) {
        return elements.get(id);
    }

    public Collection<NightHudElement> elements() {
        return Collections.unmodifiableCollection(elements.values());
    }

    public boolean isEmpty() {
        return elements.isEmpty();
    }

    public void resetAllPlacements() {
        for (NightHudElement elem : elements.values()) {
            elem.resetPlacement();
        }
    }

    public void renderHud(GuiGraphicsExtractor graphics) {
        if (!masterEnabled || elements.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof NightHudEditorScreen) {
            return;
        }
        int guiW = mc.getWindow().getGuiScaledWidth();
        int guiH = mc.getWindow().getGuiScaledHeight();
        if (guiW <= 0 || guiH <= 0) {
            return;
        }

        NightTheme theme = themeSupplier.get();
        for (NightHudElement elem : elements.values()) {
            float alpha = elem.opacity();
            if (!elem.isEnabled() || alpha <= 0.01f) {
                continue;
            }
            float baseW = elem.measureWidth(theme, false);
            float baseH = elem.measureHeight(theme, false);
            if (baseW <= 0.5f || baseH <= 0.5f) {
                continue;
            }
            float scaledW = baseW * elem.scale();
            float scaledH = baseH * elem.scale();
            float sx = Math.clamp(elem.anchor().computeScreenX(guiW, scaledW, elem.offsetX()), 2.0f, Math.max(2.0f, guiW - scaledW - 2.0f));
            float sy = Math.clamp(elem.anchor().computeScreenY(guiH, scaledH, elem.offsetY()), 2.0f, Math.max(2.0f, guiH - scaledH - 2.0f));

            var pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(sx, sy);
            pose.scale(elem.scale(), elem.scale());
            try {
                elem.renderContent(graphics, theme, baseW, baseH, alpha, false);
            } finally {
                pose.popMatrix();
            }
        }
    }
}
