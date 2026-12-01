// src/main/java/dev/nightlib/model/NightHeaderAccessory.java
package dev.nightlib.model;

import dev.nightlib.render.NightColor;
import dev.nightlib.render.NightRender;
import dev.nightlib.render.SatoshiFont;
import dev.nightlib.render.SatoshiWeight;
import dev.nightlib.render.TextGradient;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.function.Function;
import java.util.function.Supplier;

@FunctionalInterface
public interface NightHeaderAccessory {
    float render(
        GuiGraphicsExtractor graphics,
        float rightEdgeX,
        float headerY,
        float headerH,
        float alpha,
        NightTheme theme
    );

    static NightHeaderAccessory dualColorSwatch(Function<NightTheme, int[]> colorPairProvider) {
        return (graphics, rightEdgeX, headerY, headerH, alpha, theme) -> {
            int[] pair = colorPairProvider.apply(theme);
            int primary = pair != null && pair.length > 0 ? pair[0] : theme.accentColor();
            int secondary = pair != null && pair.length > 1 ? pair[1] : theme.secondaryAccentColor();
            float sw2X = rightEdgeX - 16.0f;
            float sw1X = sw2X - 18.0f;
            float swY = headerY + (headerH - 15.0f) * 0.5f;
            int borderCol = NightColor.argb(Math.round(190.0f * alpha), 255, 255, 255);
            NightRender.drawRoundedRect(graphics, sw1X, swY, 15.0f, 15.0f, 7.5f, NightColor.multiplyAlpha(primary, alpha));
            NightRender.drawRoundedBorder(graphics, sw1X, swY, 15.0f, 15.0f, 7.5f, 0.9f, borderCol);
            NightRender.drawRoundedRect(graphics, sw2X, swY, 15.0f, 15.0f, 7.5f, NightColor.multiplyAlpha(secondary, alpha));
            NightRender.drawRoundedBorder(graphics, sw2X, swY, 15.0f, 15.0f, 7.5f, 0.9f, borderCol);
            return 42.0f;
        };
    }

    static NightHeaderAccessory liveBadge(Supplier<String> textSupplier) {
        return (graphics, rightEdgeX, headerY, headerH, alpha, theme) -> {
            String txt = textSupplier.get();
            if (txt == null || txt.isEmpty()) {
                return 0.0f;
            }
            float font = 4.7f;
            float w = SatoshiFont.width(txt, font, SatoshiWeight.SEMIBOLD) + 12.0f;
            float h = 13.0f;
            float x = rightEdgeX - w;
            float y = headerY + (headerH - h) * 0.5f;
            NightRender.drawRoundedRect(graphics, x, y, w, h, h * 0.5f, NightColor.multiplyAlpha(theme.accentColor(), 0.24f * alpha));
            NightRender.drawRoundedBorder(graphics, x, y, w, h, h * 0.5f, 0.8f, NightColor.multiplyAlpha(theme.accentColor(), 0.72f * alpha));
            SatoshiFont.drawCentered(
                graphics,
                txt,
                x + w * 0.5f,
                y + (h - font) * 0.5f,
                font,
                TextGradient.accent(0.96f * alpha, theme.accentColor(), theme),
                SatoshiWeight.SEMIBOLD
            );
            return w + 7.0f;
        };
    }
}
