// src/main/java/dev/nightlib/render/NightRender.java
package dev.nightlib.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.nightlib.asset.NightIcon;
import dev.nightlib.theme.BorderStyle;
import dev.nightlib.theme.NightTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

import java.util.ArrayList;
import java.util.List;

public final class NightRender {
    private static final int CORNER_SEGMENTS = 10;
    private static final int CIRCLE_SEGMENTS = 28;
    private static final float PI = (float) Math.PI;

    private NightRender() {
    }

    public static float approachExp(float current, float target, float speed, float dt) {
        float clampedDt = Math.clamp(dt, 0.0f, 0.1f);
        float factor = 1.0f - (float) Math.exp(-speed * clampedDt);
        float next = current + (target - current) * factor;
        return Math.abs(target - next) < 0.0005f ? target : next;
    }

    public static float easeOutCubic(float t) {
        float clamped = Math.clamp(t, 0.0f, 1.0f);
        float inv = 1.0f - clamped;
        return 1.0f - inv * inv * inv;
    }

    public static float easeOutBack(float t, float overshoot) {
        float c = Math.clamp(t, 0.0f, 1.0f) - 1.0f;
        return 1.0f + (overshoot + 1.0f) * c * c * c + overshoot * c * c;
    }

    public static void enableScissor(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
        graphics.enableScissor(x0, y0, x1, y1);
    }

    public static void disableScissor(GuiGraphicsExtractor graphics) {
        graphics.disableScissor();
    }

    public static float screenPixelSize() {
        int scale = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
        return 1.0f / (float) scale;
    }

    public static void drawRoundedRect(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, int color) {
        drawRoundedGradient(graphics, x, y, w, h, radius, color, color);
    }

    public static void drawRoundedGradient(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h, float radius,
        int topColor, int bottomColor
    ) {
        if (w <= 0.5f || h <= 0.5f) return;
        if (NightColor.alpha(topColor) == 0 && NightColor.alpha(bottomColor) == 0) return;
        drawRoundedQuadGradient(graphics, x, y, w, h, radius, topColor, topColor, bottomColor, bottomColor);
    }

    public static void drawRoundedHorizontalGradient(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h, float radius,
        int leftColor, int rightColor
    ) {
        if (w <= 0.5f || h <= 0.5f) return;
        if (NightColor.alpha(leftColor) == 0 && NightColor.alpha(rightColor) == 0) return;
        drawRoundedQuadGradient(graphics, x, y, w, h, radius, leftColor, rightColor, leftColor, rightColor);
    }

    public static void drawRoundedQuadGradient(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h, float radius,
        int topLeft, int topRight, int bottomLeft, int bottomRight
    ) {
        if (w <= 0.5f || h <= 0.5f) return;
        if (NightColor.alpha(topLeft) == 0 && NightColor.alpha(topRight) == 0
            && NightColor.alpha(bottomLeft) == 0 && NightColor.alpha(bottomRight) == 0) {
            return;
        }
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = computeBounds(x - 1f, y - 1f, x + w + 1f, y + h + 1f, pose, scissor);
        if (bounds == null) return;
        graphics.guiRenderState.addGuiElement(new SmoothRoundedQuadState(
            pose, x, y, w, h,
            Math.clamp(radius, 0.0f, Math.min(w, h) * 0.5f),
            topLeft, topRight, bottomLeft, bottomRight,
            scissor, bounds
        ));
    }

    public static void drawTopBottomRoundedGradient(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h,
        float topRadius, float bottomRadius,
        int topLeft, int topRight, int bottomLeft, int bottomRight
    ) {
        if (w <= 0.5f || h <= 0.5f) return;
        if (NightColor.alpha(topLeft) == 0 && NightColor.alpha(topRight) == 0
            && NightColor.alpha(bottomLeft) == 0 && NightColor.alpha(bottomRight) == 0) {
            return;
        }
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = computeBounds(x - 1f, y - 1f, x + w + 1f, y + h + 1f, pose, scissor);
        if (bounds == null) return;
        float maxR = Math.min(w * 0.5f, h);
        graphics.guiRenderState.addGuiElement(new SmoothSelectiveRoundedQuadState(
            pose, x, y, w, h,
            Math.clamp(topRadius, 0.0f, maxR),
            Math.clamp(bottomRadius, 0.0f, maxR),
            topLeft, topRight, bottomLeft, bottomRight,
            scissor, bounds
        ));
    }

    public static void drawHueRainbowBar(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float radius, float alpha) {
        if (w <= 2.0f || h <= 0.5f || alpha <= 0.01f) return;
        int[] stops = {
            NightColor.multiplyAlpha(0xFFFF0000, alpha),
            NightColor.multiplyAlpha(0xFFFFFF00, alpha),
            NightColor.multiplyAlpha(0xFF00FF00, alpha),
            NightColor.multiplyAlpha(0xFF00FFFF, alpha),
            NightColor.multiplyAlpha(0xFF0000FF, alpha),
            NightColor.multiplyAlpha(0xFFFF00FF, alpha),
            NightColor.multiplyAlpha(0xFFFF0000, alpha)
        };
        float segW = w / 6.0f;
        enableScissor(graphics, (int) Math.floor(x), (int) Math.floor(y), (int) Math.ceil(x + w), (int) Math.ceil(y + h));
        for (int i = 0; i < 6; i++) {
            float sx = x + i * segW;
            float sw = (i == 5) ? (w - i * segW) : (segW + 0.4f);
            float r = (i == 0 || i == 5) ? radius : 0.0f;
            drawRoundedHorizontalGradient(graphics, sx, y, sw, h, r, stops[i], stops[i + 1]);
        }
        disableScissor(graphics);
    }

    public static void drawCheckerboard(GuiGraphicsExtractor graphics, float x, float y, float w, float h, float cellSize, float alpha) {
        if (w <= 1f || h <= 1f || alpha <= 0.01f) return;
        int cDark = NightColor.argb(Math.round(140f * alpha), 32, 35, 44);
        int cLight = NightColor.argb(Math.round(140f * alpha), 68, 74, 88);
        drawRoundedRect(graphics, x, y, w, h, Math.min(w, h) * 0.35f, cDark);
        int cols = Math.max(1, (int) Math.ceil(w / cellSize));
        int rows = Math.max(1, (int) Math.ceil(h / cellSize));
        enableScissor(graphics, (int) Math.floor(x), (int) Math.floor(y), (int) Math.ceil(x + w), (int) Math.ceil(y + h));
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (((r + c) & 1) == 0) continue;
                float cx = x + c * cellSize;
                float cy = y + r * cellSize;
                float cw = Math.min(cellSize, x + w - cx);
                float ch = Math.min(cellSize, y + h - cy);
                if (cw > 0.2f && ch > 0.2f) {
                    drawRoundedRect(graphics, cx, cy, cw, ch, 0f, cLight);
                }
            }
        }
        disableScissor(graphics);
    }

    public static void drawRoundedBorder(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h, float radius, float thickness, int color
    ) {
        drawRoundedBorder(graphics, x, y, w, h, radius, thickness, color, color);
    }

    public static void drawRoundedBorder(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h, float radius, float thickness, int topColor, int bottomColor
    ) {
        if (w <= 1.0f || h <= 1.0f || thickness <= 0.05f) return;
        if (NightColor.alpha(topColor) == 0 && NightColor.alpha(bottomColor) == 0) return;
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = computeBounds(x - 2f, y - 2f, x + w + 2f, y + h + 2f, pose, scissor);
        if (bounds == null) return;
        graphics.guiRenderState.addGuiElement(new SmoothRoundedBorderState(
            pose, x, y, w, h,
            Math.clamp(radius, 0.0f, Math.min(w, h) * 0.5f),
            thickness, topColor, bottomColor, scissor, bounds
        ));
    }

    public static void drawRoundedShadow(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h, float radius, float spread, int shadowColor
    ) {
        if (w <= 1.0f || h <= 1.0f || spread <= 0.5f || NightColor.alpha(shadowColor) == 0) return;
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = computeBounds(x - spread - 1f, y - spread - 1f, x + w + spread + 1f, y + h + spread + 1f, pose, scissor);
        if (bounds == null) return;
        graphics.guiRenderState.addGuiElement(new SmoothRoundedShadowState(
            pose, x, y, w, h,
            Math.clamp(radius, 0.0f, Math.min(w, h) * 0.5f),
            spread, shadowColor, scissor, bounds
        ));
    }

    public static void drawGlassCard(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h, float radius,
        int topFill, int bottomFill, int topBorder, int bottomBorder
    ) {
        drawRoundedGradient(graphics, x, y, w, h, radius, topFill, bottomFill);
        drawRoundedBorder(graphics, x, y, w, h, radius, 1.0f, topBorder, bottomBorder);
    }

    public static void drawThemedGlassCard(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h, float radius,
        float baseTopAlpha, float baseBotAlpha, float baseRimTopAlpha, float baseRimBotAlpha,
        float alpha, float activeTintAmount, float hoverAmount, NightTheme theme
    ) {
        float frost = theme.cardFrostScale();
        float glowScale = theme.activeGlowScale();
        BorderStyle borderStyle = theme.borderStyle();
        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();

        float rimMult = switch (borderStyle) {
            case CRISP -> 1.38f;
            case MINIMAL -> 0.46f;
            case GLOW -> 1.22f;
            default -> 0.92f;
        };

        int topFillWhite = NightColor.argb(Math.clamp(Math.round(baseTopAlpha * 0.62f * frost * alpha), 0, 240), 215, 226, 248);
        int botFillWhite = NightColor.argb(Math.clamp(Math.round(baseBotAlpha * 0.58f * frost * alpha), 0, 230), 190, 204, 232);

        float tintBlend = Math.clamp(activeTintAmount * glowScale * 0.42f, 0.0f, 0.55f);
        int topFill = tintBlend > 0.01f
            ? NightColor.lerp(topFillWhite, NightColor.multiplyAlpha(accent, ((baseTopAlpha * 0.62f * frost + 24f) / 255f) * alpha), tintBlend)
            : topFillWhite;
        int botFill = tintBlend > 0.01f
            ? NightColor.lerp(botFillWhite, NightColor.multiplyAlpha(secondary, ((baseBotAlpha * 0.58f * frost + 16f) / 255f) * alpha), tintBlend * 0.85f)
            : botFillWhite;

        int whiteRimTop = NightColor.argb(Math.clamp(Math.round(baseRimTopAlpha * 0.78f * rimMult * alpha), 0, 255), 225, 234, 252);
        int whiteRimBot = NightColor.argb(Math.clamp(Math.round(baseRimBotAlpha * 0.72f * rimMult * alpha), 0, 255), 200, 212, 236);

        float rimAccentBlend = switch (borderStyle) {
            case ACCENT -> Math.clamp(Math.max(activeTintAmount * 0.88f, hoverAmount * 0.48f), 0.0f, 0.92f);
            case GLOW -> Math.clamp(Math.max(activeTintAmount * 0.96f, hoverAmount * 0.62f), 0.0f, 0.98f);
            default -> Math.clamp(activeTintAmount * glowScale * 0.45f, 0.0f, 0.65f);
        };

        int topRim = rimAccentBlend > 0.01f
            ? NightColor.lerp(whiteRimTop, NightColor.multiplyAlpha(accent, Math.clamp(0.80f * alpha, 0.0f, 1.0f)), rimAccentBlend)
            : whiteRimTop;
        int botRim = rimAccentBlend > 0.01f
            ? NightColor.lerp(whiteRimBot, NightColor.multiplyAlpha(secondary, Math.clamp(0.42f * alpha, 0.0f, 1.0f)), rimAccentBlend)
            : whiteRimBot;

        if (borderStyle == BorderStyle.GLOW && (activeTintAmount > 0.08f || hoverAmount > 0.15f)) {
            float glowA = Math.max(activeTintAmount * 0.30f, hoverAmount * 0.16f) * alpha;
            drawRoundedShadow(graphics, x, y, w, h, radius, 5.5f, NightColor.multiplyAlpha(accent, glowA));
        }

        drawGlassCard(graphics, x, y, w, h, radius, topFill, botFill, topRim, botRim);
    }

    public record HoverPalette(int primary, int secondary, int crest) {}

    public static HoverPalette resolveHoverPalette(NightTheme theme) {
        int primary = theme.accentColor() | 0xFF000000;
        int rawSec = theme.secondaryAccentColor() | 0xFF000000;
        float[] hsb = NightColor.argbToHsba(primary);
        int channelDiff = Math.abs(NightColor.red(primary) - NightColor.red(rawSec))
            + Math.abs(NightColor.green(primary) - NightColor.green(rawSec))
            + Math.abs(NightColor.blue(primary) - NightColor.blue(rawSec));
        int secondary = channelDiff < 32
            ? NightColor.hsbToArgb(hsb[0] + 26.0f, Math.clamp(hsb[1] * 1.04f, 0.25f, 1.0f), hsb[2], 255)
            : rawSec;
        int shiftedBright = NightColor.hsbToArgb(
            hsb[0] - 20.0f,
            Math.clamp(hsb[1] * 0.76f, 0.18f, 0.90f),
            Math.min(1.0f, hsb[2] * 1.10f + 0.08f),
            255
        );
        int crest = NightColor.lerp(shiftedBright, 0xFFF2F7FF, 0.28f);
        float strength = Math.clamp(theme.gradientStrength(), 0.25f, 1.50f);
        if (strength < 0.99f) {
            secondary = NightColor.lerp(primary, secondary, strength);
            crest = NightColor.lerp(primary, crest, Math.clamp(0.45f + 0.55f * strength, 0.45f, 1.0f));
        }
        return new HoverPalette(primary, secondary, crest);
    }

    public static void drawDynamicHoverFill(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h,
        float topRadius, float bottomRadius,
        float focusX, float focusY, float phase,
        float hoverAmount, float peakAlpha, float alpha,
        NightTheme theme
    ) {
        if (w <= 0.5f || h <= 0.5f || hoverAmount <= 0.006f || peakAlpha <= 0.004f || alpha <= 0.006f) {
            return;
        }
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = computeBounds(x - 1f, y - 1f, x + w + 1f, y + h + 1f, pose, scissor);
        if (bounds == null) {
            return;
        }
        float maxR = Math.min(w * 0.5f, h);
        HoverPalette pal = resolveHoverPalette(theme);
        graphics.guiRenderState.addGuiElement(new DynamicHoverMeshState(
            pose, x, y, w, h,
            Math.clamp(topRadius, 0.0f, maxR),
            Math.clamp(bottomRadius, 0.0f, maxR),
            Math.clamp(focusX, 0.0f, 1.0f),
            Math.clamp(focusY, 0.0f, 1.0f),
            phase,
            Math.clamp(hoverAmount * peakAlpha * alpha, 0.0f, 1.0f),
            pal.primary(), pal.secondary(), pal.crest(),
            scissor, bounds
        ));
    }

    public static void drawDynamicActiveStrip(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h,
        float topRadius, float bottomRadius,
        int restLeft, int restRight,
        float focusX, float phase,
        float hoverAmount, float alpha,
        NightTheme theme
    ) {
        if (w <= 0.5f || h <= 0.5f || alpha <= 0.006f) {
            return;
        }
        if (hoverAmount <= 0.008f) {
            drawTopBottomRoundedGradient(graphics, x, y, w, h, topRadius, bottomRadius, restLeft, restRight, restLeft, restRight);
            return;
        }
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = computeBounds(x - 1f, y - 1f, x + w + 1f, y + h + 1f, pose, scissor);
        if (bounds == null) {
            return;
        }
        float maxR = Math.min(w * 0.5f, h);
        HoverPalette pal = resolveHoverPalette(theme);
        graphics.guiRenderState.addGuiElement(new DynamicActiveStripState(
            pose, x, y, w, h,
            Math.clamp(topRadius, 0.0f, maxR),
            Math.clamp(bottomRadius, 0.0f, maxR),
            restLeft, restRight,
            Math.clamp(focusX, 0.0f, 1.0f),
            phase,
            Math.clamp(hoverAmount, 0.0f, 1.0f),
            Math.clamp(alpha, 0.0f, 1.0f),
            pal.primary(), pal.secondary(), pal.crest(),
            scissor, bounds
        ));
    }

    public static void drawDynamicHoverBorder(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h,
        float radius, float thickness,
        int baseTopRim, int baseBotRim,
        float focusX, float focusY, float phase,
        float hoverAmount, float alpha,
        NightTheme theme
    ) {
        if (w <= 1.0f || h <= 1.0f || thickness <= 0.05f || alpha <= 0.006f) {
            return;
        }
        if (hoverAmount <= 0.008f) {
            drawRoundedBorder(graphics, x, y, w, h, radius, thickness, baseTopRim, baseBotRim);
            return;
        }
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = computeBounds(x - 2f, y - 2f, x + w + 2f, y + h + 2f, pose, scissor);
        if (bounds == null) {
            return;
        }
        HoverPalette pal = resolveHoverPalette(theme);
        BorderStyle borderStyle = theme.borderStyle();
        float rimScale = switch (borderStyle) {
            case CRISP -> 1.18f;
            case MINIMAL -> 0.68f;
            case GLOW, ACCENT -> 1.12f;
            default -> 0.96f;
        };
        graphics.guiRenderState.addGuiElement(new DynamicHoverBorderState(
            pose, x, y, w, h,
            Math.clamp(radius, 0.0f, Math.min(w, h) * 0.5f),
            thickness,
            baseTopRim, baseBotRim,
            Math.clamp(focusX, 0.0f, 1.0f),
            Math.clamp(focusY, 0.0f, 1.0f),
            phase,
            Math.clamp(hoverAmount, 0.0f, 1.0f),
            Math.clamp(alpha * rimScale, 0.0f, 1.0f),
            pal.primary(), pal.secondary(), pal.crest(),
            scissor, bounds
        ));
    }

    public static void drawDynamicThemedGlassCard(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h, float radius,
        float baseTopAlpha, float baseBotAlpha, float baseRimTopAlpha, float baseRimBotAlpha,
        float alpha, float activeTintAmount, float hoverAmount,
        float focusX, float focusY, float phase,
        NightTheme theme
    ) {
        float frost = theme.cardFrostScale();
        float glowScale = theme.activeGlowScale();
        BorderStyle borderStyle = theme.borderStyle();
        int accent = theme.accentColor();
        int secondary = theme.secondaryAccentColor();

        float rimMult = switch (borderStyle) {
            case CRISP -> 1.38f;
            case MINIMAL -> 0.46f;
            case GLOW -> 1.22f;
            default -> 0.92f;
        };

        int topFillWhite = NightColor.argb(Math.clamp(Math.round(baseTopAlpha * 0.62f * frost * alpha), 0, 240), 215, 226, 248);
        int botFillWhite = NightColor.argb(Math.clamp(Math.round(baseBotAlpha * 0.58f * frost * alpha), 0, 230), 190, 204, 232);

        float tintBlend = Math.clamp(activeTintAmount * glowScale * 0.42f, 0.0f, 0.55f);
        int topFill = tintBlend > 0.01f
            ? NightColor.lerp(topFillWhite, NightColor.multiplyAlpha(accent, ((baseTopAlpha * 0.62f * frost + 24f) / 255f) * alpha), tintBlend)
            : topFillWhite;
        int botFill = tintBlend > 0.01f
            ? NightColor.lerp(botFillWhite, NightColor.multiplyAlpha(secondary, ((baseBotAlpha * 0.58f * frost + 16f) / 255f) * alpha), tintBlend * 0.85f)
            : botFillWhite;

        int whiteRimTop = NightColor.argb(Math.clamp(Math.round(baseRimTopAlpha * 0.78f * rimMult * alpha), 0, 255), 225, 234, 252);
        int whiteRimBot = NightColor.argb(Math.clamp(Math.round(baseRimBotAlpha * 0.72f * rimMult * alpha), 0, 255), 200, 212, 236);

        float rimAccentBlend = switch (borderStyle) {
            case ACCENT -> Math.clamp(activeTintAmount * 0.88f, 0.0f, 0.92f);
            case GLOW -> Math.clamp(activeTintAmount * 0.96f, 0.0f, 0.98f);
            default -> Math.clamp(activeTintAmount * glowScale * 0.45f, 0.0f, 0.65f);
        };
        int topRim = rimAccentBlend > 0.01f
            ? NightColor.lerp(whiteRimTop, NightColor.multiplyAlpha(accent, Math.clamp(0.80f * alpha, 0.0f, 1.0f)), rimAccentBlend)
            : whiteRimTop;
        int botRim = rimAccentBlend > 0.01f
            ? NightColor.lerp(whiteRimBot, NightColor.multiplyAlpha(secondary, Math.clamp(0.42f * alpha, 0.0f, 1.0f)), rimAccentBlend)
            : whiteRimBot;

        if (borderStyle == BorderStyle.GLOW && (activeTintAmount > 0.08f || hoverAmount > 0.08f)) {
            float pulse = 0.86f + 0.14f * (float) Math.sin(phase * 2.1f);
            float glowA = Math.max(activeTintAmount * 0.30f, hoverAmount * 0.22f * pulse) * alpha;
            HoverPalette pal = resolveHoverPalette(theme);
            int glowCol = NightColor.lerp(pal.primary(), pal.secondary(), 0.5f + 0.5f * (float) Math.sin(phase * 1.7f));
            drawRoundedShadow(graphics, x, y, w, h, radius, 5.5f, NightColor.multiplyAlpha(glowCol, glowA));
        } else if (hoverAmount > 0.12f) {
            HoverPalette pal = resolveHoverPalette(theme);
            int glowCol = NightColor.lerp(pal.primary(), pal.secondary(), 0.5f + 0.5f * (float) Math.sin(phase * 1.7f));
            drawRoundedShadow(graphics, x, y, w, h, radius, 4.5f, NightColor.multiplyAlpha(glowCol, 0.11f * hoverAmount * alpha));
        }

        drawRoundedGradient(graphics, x, y, w, h, radius, topFill, botFill);
        if (hoverAmount > 0.008f) {
            drawDynamicHoverFill(graphics, x, y, w, h, radius, radius, focusX, focusY, phase, hoverAmount, 0.25f, alpha, theme);
        }
        drawDynamicHoverBorder(graphics, x, y, w, h, radius, 1.0f, topRim, botRim, focusX, focusY, phase, hoverAmount, alpha, theme);
    }

    public static void drawIconBadge(
        GuiGraphicsExtractor graphics,
        NightIcon icon,
        float bx, float by, float size,
        float activeBlend, float alpha, NightTheme theme
    ) {
        int accent = theme.accentColor();
        float r = Math.min(size * 0.45f, 6.2f * theme.cornerRadiusScale());
        int bg = NightColor.lerp(
            NightColor.argb(Math.round(20f * alpha), 215, 226, 248),
            NightColor.multiplyAlpha(accent, 0.22f * alpha),
            activeBlend
        );
        int rim = NightColor.lerp(
            NightColor.argb(Math.round(36f * alpha), 225, 234, 252),
            NightColor.multiplyAlpha(accent, 0.62f * alpha),
            activeBlend
        );
        drawRoundedRect(graphics, bx, by, size, size, r, bg);
        drawRoundedBorder(graphics, bx, by, size, size, r, 0.8f, rim, rim);

        boolean itemIcon = icon != null && icon.isItemIcon();
        float iconSz = itemIcon ? size * 0.78f : size * 0.54f;
        int iconTint = itemIcon
            ? NightColor.argb(Math.round(255f * alpha), 255, 255, 255)
            : NightColor.lerp(
                NightColor.argb(Math.round(215f * alpha), 240, 245, 255),
                NightColor.multiplyAlpha(accent, alpha),
                activeBlend
            );
        drawIcon(graphics, icon, bx + (size - iconSz) * 0.5f, by + (size - iconSz) * 0.5f, iconSz, iconTint);
    }

    public static void drawSwitch(
        GuiGraphicsExtractor graphics,
        float x, float y, float w, float h,
        float t, float hover, float alpha, NightTheme theme
    ) {
        int accent = theme.accentColor();
        int offTrack = NightColor.argb(Math.round((42f + 20f * hover) * alpha), 205, 216, 238);
        int onTrack = NightColor.multiplyAlpha(accent, alpha);
        int trackColor = NightColor.lerp(offTrack, onTrack, t);
        float r = h * 0.5f;

        drawRoundedRect(graphics, x, y, w, h, r, trackColor);

        float pad = 1.6f;
        float baseKnobD = h - pad * 2.0f;
        float midStretch = (1.0f - Math.abs(t * 2.0f - 1.0f)) * 2.0f;
        float knobW = baseKnobD + midStretch;
        float travel = Math.max(0.0f, w - pad * 2.0f - knobW);
        float knobX = x + pad + travel * t;
        float knobY = y + pad;

        drawRoundedShadow(
            graphics, knobX, knobY + 0.6f, knobW, baseKnobD, baseKnobD * 0.5f, 2.5f,
            NightColor.argb(Math.round(80f * alpha), 0, 0, 0)
        );
        drawRoundedRect(
            graphics, knobX, knobY, knobW, baseKnobD, baseKnobD * 0.5f,
            NightColor.argb(Math.round(255f * alpha), 255, 255, 255)
        );
    }

    public static void drawIcon(GuiGraphicsExtractor graphics, NightIcon icon, float x, float y, float size, int color) {
        if (icon == null || size <= 0.2f || NightColor.alpha(color) == 0) return;
        if (icon.isItemIcon()) {
            float alpha = NightColor.alpha(color) / 255.0f;
            BlockIconRenderer.drawItemStackIcon(graphics, icon.itemStack(), icon.blockOrItemId(), icon.fallbackColor(), x, y, size, alpha);
            return;
        }
        drawTexturedQuad(graphics, icon.texture(), x, y, size, size, 0f, 0f, 1f, 1f, color);
    }

    public static void drawTexturedQuad(
        GuiGraphicsExtractor graphics,
        Identifier textureId,
        float x, float y, float w, float h,
        float u0, float v0, float u1, float v1, int color
    ) {
        if (w <= 0.2f || h <= 0.2f || NightColor.alpha(color) == 0) return;
        AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(textureId);
        TextureSetup setup = TextureSetup.singleTexture(tex.getTextureView(), tex.getSampler());
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = computeBounds(x, y, x + w, y + h, pose, scissor);
        if (bounds == null) return;
        graphics.guiRenderState.addGuiElement(new SmoothTexturedQuadState(
            setup, pose, x, y, x + w, y + h, u0, v0, u1, v1, color, scissor, bounds
        ));
    }

    public static void drawCircularPlayerAvatar(
        GuiGraphicsExtractor graphics,
        Identifier skinTexture,
        float cx, float cy, float radius, int tintColor
    ) {
        if (radius <= 1.0f || NightColor.alpha(tintColor) == 0) return;
        AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(skinTexture);
        TextureSetup setup = TextureSetup.singleTexture(tex.getTextureView(), tex.getSampler());
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = computeBounds(cx - radius - 1f, cy - radius - 1f, cx + radius + 1f, cy + radius + 1f, pose, scissor);
        if (bounds == null) return;

        graphics.guiRenderState.addGuiElement(new CircularAvatarState(
            setup, pose, cx, cy, radius, 8f / 64f, 8f / 64f, 16f / 64f, 16f / 64f, tintColor, scissor, bounds
        ));
        graphics.guiRenderState.addGuiElement(new CircularAvatarState(
            setup, pose, cx, cy, radius, 40f / 64f, 8f / 64f, 48f / 64f, 16f / 64f, tintColor, scissor, bounds
        ));
    }

    public static void drawLine(
        GuiGraphicsExtractor graphics,
        float x0, float y0, float x1, float y1,
        float thickness, int color0, int color1, float glowAlpha
    ) {
        if (NightColor.alpha(color0) == 0 && NightColor.alpha(color1) == 0) return;
        float len = (float) Math.hypot(x1 - x0, y1 - y0);
        if (len < 0.15f) return;
        float px = screenPixelSize();
        float halfW = Math.max(0.35f * px, thickness * px * 0.5f);
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        float pad = halfW + 3.5f * px;
        ScreenRectangle bounds = computeBounds(
            Math.min(x0, x1) - pad, Math.min(y0, y1) - pad,
            Math.max(x0, x1) + pad, Math.max(y0, y1) + pad,
            pose, scissor
        );
        if (bounds == null) return;
        graphics.guiRenderState.addGuiElement(new SmoothLineState(
            pose, x0, y0, x1, y1, halfW, px, color0, color1, Math.clamp(glowAlpha, 0.0f, 1.0f), scissor, bounds
        ));
    }

    public static void drawCircleOutline(GuiGraphicsExtractor graphics, float cx, float cy, float radius, float thickness, int color) {
        if (radius <= 0.5f || thickness <= 0.05f || NightColor.alpha(color) == 0) return;
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        float pad = radius + thickness + 1.5f;
        ScreenRectangle bounds = computeBounds(cx - pad, cy - pad, cx + pad, cy + pad, pose, scissor);
        if (bounds == null) return;
        graphics.guiRenderState.addGuiElement(new CircleRingState(pose, cx, cy, radius, thickness, color, scissor, bounds));
    }

    public static void drawCircleFilled(GuiGraphicsExtractor graphics, float cx, float cy, float radius, int color) {
        if (radius <= 0.25f || NightColor.alpha(color) == 0) return;
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        float pad = radius + 1.5f;
        ScreenRectangle bounds = computeBounds(cx - pad, cy - pad, cx + pad, cy + pad, pose, scissor);
        if (bounds == null) return;
        graphics.guiRenderState.addGuiElement(new CircleFillState(pose, cx, cy, radius, color, scissor, bounds));
    }

    public static void drawArcRing(
        GuiGraphicsExtractor graphics,
        float cx, float cy, float radius, float thickness,
        float startAngleRad, float sweepAngleRad, int startColor, int endColor
    ) {
        if (radius <= 0.5f || thickness <= 0.05f || Math.abs(sweepAngleRad) < 0.01f) return;
        if (NightColor.alpha(startColor) == 0 && NightColor.alpha(endColor) == 0) return;
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        float pad = radius + thickness + 2.0f;
        ScreenRectangle bounds = computeBounds(cx - pad, cy - pad, cx + pad, cy + pad, pose, scissor);
        if (bounds == null) return;
        graphics.guiRenderState.addGuiElement(new ArcRingState(
            pose, cx, cy, radius, thickness, startAngleRad, sweepAngleRad, startColor, endColor, scissor, bounds
        ));
    }

    public static void drawFilledTriangle(
        GuiGraphicsExtractor graphics,
        float x0, float y0, float x1, float y1, float x2, float y2, int color
    ) {
        if (NightColor.alpha(color) == 0) return;
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        float minX = Math.min(x0, Math.min(x1, x2)) - 1.5f;
        float minY = Math.min(y0, Math.min(y1, y2)) - 1.5f;
        float maxX = Math.max(x0, Math.max(x1, x2)) + 1.5f;
        float maxY = Math.max(y0, Math.max(y1, y2)) + 1.5f;
        ScreenRectangle bounds = computeBounds(minX, minY, maxX, maxY, pose, scissor);
        if (bounds == null) return;
        graphics.guiRenderState.addGuiElement(new TriangleElementState(pose, x0, y0, x1, y1, x2, y2, color, scissor, bounds));
    }

    public static void drawDiamondMarker(GuiGraphicsExtractor graphics, float cx, float cy, float radiusPx, int color) {
        if (NightColor.alpha(color) == 0 || radiusPx <= 0.2f) return;
        float px = screenPixelSize();
        float r = radiusPx * px;
        float shadowR = r + 1.1f * px;
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = computeBounds(cx - shadowR - px, cy - shadowR - px, cx + shadowR + px, cy + shadowR + px, pose, scissor);
        if (bounds == null) return;
        graphics.guiRenderState.addGuiElement(new DiamondMarkerState(pose, cx, cy, r, px, color, scissor, bounds));
    }

    private static ScreenRectangle computeBounds(float x0, float y0, float x1, float y1, Matrix3x2fc pose, ScreenRectangle scissor) {
        int ix0 = (int) Math.floor(x0);
        int iy0 = (int) Math.floor(y0);
        int iw = Math.max(1, (int) Math.ceil(x1) - ix0);
        int ih = Math.max(1, (int) Math.ceil(y1) - iy0);
        ScreenRectangle transformed = new ScreenRectangle(ix0, iy0, iw, ih).transformMaxBounds(pose);
        return scissor != null ? scissor.intersection(transformed) : transformed;
    }

    static void emitQuad(
        VertexConsumer vc, Matrix3x2fc pose,
        float ax, float ay, int ac,
        float bx, float by, int bc,
        float cx, float cy, int cc,
        float dx, float dy, int dc
    ) {
        float cross1 = (bx - ax) * (dy - ay) - (by - ay) * (dx - ax);
        float cross2 = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
        boolean flip = Math.abs(cross1) > 1e-5f ? cross1 > 0.0f : cross2 > 0.0f;
        if (!flip) {
            vc.addVertexWith2DPose(pose, ax, ay).setColor(ac);
            vc.addVertexWith2DPose(pose, bx, by).setColor(bc);
            vc.addVertexWith2DPose(pose, cx, cy).setColor(cc);
            vc.addVertexWith2DPose(pose, dx, dy).setColor(dc);
        } else {
            vc.addVertexWith2DPose(pose, ax, ay).setColor(ac);
            vc.addVertexWith2DPose(pose, dx, dy).setColor(dc);
            vc.addVertexWith2DPose(pose, cx, cy).setColor(cc);
            vc.addVertexWith2DPose(pose, bx, by).setColor(bc);
        }
    }

    private record PerimeterSample(float x, float y, float nx, float ny) {}

    private static List<PerimeterSample> buildPerimeter(float x, float y, float w, float h, float r) {
        return buildPerimeter(x, y, w, h, r, r, r, r);
    }

    private static List<PerimeterSample> buildPerimeter(float x, float y, float w, float h, float rTR, float rBR, float rBL, float rTL) {
        List<PerimeterSample> out = new ArrayList<>((CORNER_SEGMENTS + 1) * 4);
        float[][] corners = {
            {x + w - rTR, y + rTR, rTR, -PI * 0.5f, 0.0f},
            {x + w - rBR, y + h - rBR, rBR, 0.0f, PI * 0.5f},
            {x + rBL, y + h - rBL, rBL, PI * 0.5f, PI},
            {x + rTL, y + rTL, rTL, PI, PI * 1.5f}
        };
        for (float[] corner : corners) {
            float cx = corner[0];
            float cy = corner[1];
            float cr = corner[2];
            float a0 = corner[3];
            float a1 = corner[4];
            for (int i = 0; i <= CORNER_SEGMENTS; i++) {
                float t = (float) i / (float) CORNER_SEGMENTS;
                float ang = a0 + (a1 - a0) * t;
                float nx = (float) Math.cos(ang);
                float ny = (float) Math.sin(ang);
                out.add(new PerimeterSample(cx + nx * cr, cy + ny * cr, nx, ny));
            }
        }
        return out;
    }

    private record SmoothRoundedQuadState(
        Matrix3x2fc pose,
        float x, float y, float w, float h, float radius,
        int topLeft, int topRight, int bottomLeft, int bottomRight,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

        private int sample(float px, float py) {
            float tx = Math.clamp((px - x) / Math.max(1.0f, w), 0.0f, 1.0f);
            float ty = Math.clamp((py - y) / Math.max(1.0f, h), 0.0f, 1.0f);
            int top = NightColor.lerp(topLeft, topRight, tx);
            int bot = NightColor.lerp(bottomLeft, bottomRight, tx);
            return NightColor.lerp(top, bot, ty);
        }

        @Override
        public void buildVertices(VertexConsumer vc) {
            float aa = 0.45f;
            float ix = x + aa;
            float iy = y + aa;
            float iw = Math.max(0.1f, w - aa * 2.0f);
            float ih = Math.max(0.1f, h - aa * 2.0f);
            float ir = Math.max(0.0f, Math.min(radius - aa, Math.min(iw, ih) * 0.5f));

            if (ir <= 0.1f) {
                emitQuad(
                    vc, pose,
                    ix, iy, sample(ix, iy),
                    ix, iy + ih, sample(ix, iy + ih),
                    ix + iw, iy + ih, sample(ix + iw, iy + ih),
                    ix + iw, iy, sample(ix + iw, iy)
                );
            } else {
                float prevY = iy;
                float prevInset = ir;
                for (int i = 1; i <= CORNER_SEGMENTS; i++) {
                    float theta = ((float) i / CORNER_SEGMENTS) * (PI * 0.5f);
                    float curY = iy + ir * (1.0f - (float) Math.cos(theta));
                    float curInset = ir * (1.0f - (float) Math.sin(theta));
                    float lx0 = ix + prevInset, rx0 = ix + iw - prevInset;
                    float lx1 = ix + curInset, rx1 = ix + iw - curInset;
                    emitQuad(
                        vc, pose,
                        lx0, prevY, sample(lx0, prevY),
                        lx1, curY, sample(lx1, curY),
                        rx1, curY, sample(rx1, curY),
                        rx0, prevY, sample(rx0, prevY)
                    );
                    prevY = curY;
                    prevInset = curInset;
                }
                float midTop = iy + ir;
                float midBot = iy + ih - ir;
                if (midBot > midTop + 0.05f) {
                    emitQuad(
                        vc, pose,
                        ix, midTop, sample(ix, midTop),
                        ix, midBot, sample(ix, midBot),
                        ix + iw, midBot, sample(ix + iw, midBot),
                        ix + iw, midTop, sample(ix + iw, midTop)
                    );
                }
                prevY = midBot;
                prevInset = 0.0f;
                for (int i = 1; i <= CORNER_SEGMENTS; i++) {
                    float theta = ((float) i / CORNER_SEGMENTS) * (PI * 0.5f);
                    float curY = midBot + ir * (float) Math.sin(theta);
                    float curInset = ir * (1.0f - (float) Math.cos(theta));
                    float lx0 = ix + prevInset, rx0 = ix + iw - prevInset;
                    float lx1 = ix + curInset, rx1 = ix + iw - curInset;
                    emitQuad(
                        vc, pose,
                        lx0, prevY, sample(lx0, prevY),
                        lx1, curY, sample(lx1, curY),
                        rx1, curY, sample(rx1, curY),
                        rx0, prevY, sample(rx0, prevY)
                    );
                    prevY = curY;
                    prevInset = curInset;
                }
            }

            List<PerimeterSample> ring = buildPerimeter(x, y, w, h, radius);
            int count = ring.size();
            for (int i = 0; i < count; i++) {
                PerimeterSample p0 = ring.get(i);
                PerimeterSample p1 = ring.get((i + 1) % count);
                int c0 = sample(p0.x, p0.y);
                int c1 = sample(p1.x, p1.y);
                emitQuad(
                    vc, pose,
                    p0.x - p0.nx * aa, p0.y - p0.ny * aa, c0,
                    p0.x + p0.nx * aa, p0.y + p0.ny * aa, NightColor.withAlpha(c0, 0),
                    p1.x + p1.nx * aa, p1.y + p1.ny * aa, NightColor.withAlpha(c1, 0),
                    p1.x - p1.nx * aa, p1.y - p1.ny * aa, c1
                );
            }
        }
    }

    private record SmoothRoundedBorderState(
        Matrix3x2fc pose,
        float x, float y, float w, float h, float radius, float thickness,
        int topColor, int bottomColor,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

        @Override
        public void buildVertices(VertexConsumer vc) {
            float aa = 0.55f;
            List<PerimeterSample> ring = buildPerimeter(x, y, w, h, radius);
            int count = ring.size();
            for (int i = 0; i < count; i++) {
                PerimeterSample p0 = ring.get(i);
                PerimeterSample p1 = ring.get((i + 1) % count);
                int c0 = NightColor.lerp(topColor, bottomColor, Math.clamp((p0.y - y) / Math.max(1f, h), 0f, 1f));
                int c1 = NightColor.lerp(topColor, bottomColor, Math.clamp((p1.y - y) / Math.max(1f, h), 0f, 1f));
                int c0Zero = NightColor.withAlpha(c0, 0);
                int c1Zero = NightColor.withAlpha(c1, 0);

                float out0x = p0.x + p0.nx * aa, out0y = p0.y + p0.ny * aa;
                float out1x = p1.x + p1.nx * aa, out1y = p1.y + p1.ny * aa;
                float in0x = p0.x - p0.nx * thickness, in0y = p0.y - p0.ny * thickness;
                float in1x = p1.x - p1.nx * thickness, in1y = p1.y - p1.ny * thickness;
                float inf0x = p0.x - p0.nx * (thickness + aa), inf0y = p0.y - p0.ny * (thickness + aa);
                float inf1x = p1.x - p1.nx * (thickness + aa), inf1y = p1.y - p1.ny * (thickness + aa);

                emitQuad(vc, pose, p0.x, p0.y, c0, out0x, out0y, c0Zero, out1x, out1y, c1Zero, p1.x, p1.y, c1);
                emitQuad(vc, pose, in0x, in0y, c0, p0.x, p0.y, c0, p1.x, p1.y, c1, in1x, in1y, c1);
                emitQuad(vc, pose, inf0x, inf0y, c0Zero, in0x, in0y, c0, in1x, in1y, c1, inf1x, inf1y, c1Zero);
            }
        }
    }

    private record SmoothRoundedShadowState(
        Matrix3x2fc pose,
        float x, float y, float w, float h, float radius, float spread, int shadowColor,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

        @Override
        public void buildVertices(VertexConsumer vc) {
            List<PerimeterSample> ring = buildPerimeter(x, y, w, h, radius);
            int count = ring.size();
            int midColor = NightColor.multiplyAlpha(shadowColor, 0.38f);
            int zeroColor = NightColor.withAlpha(shadowColor, 0);
            float midSpread = spread * 0.42f;
            for (int i = 0; i < count; i++) {
                PerimeterSample p0 = ring.get(i);
                PerimeterSample p1 = ring.get((i + 1) % count);
                float m0x = p0.x + p0.nx * midSpread, m0y = p0.y + p0.ny * midSpread;
                float m1x = p1.x + p1.nx * midSpread, m1y = p1.y + p1.ny * midSpread;
                float o0x = p0.x + p0.nx * spread, o0y = p0.y + p0.ny * spread;
                float o1x = p1.x + p1.nx * spread, o1y = p1.y + p1.ny * spread;
                emitQuad(vc, pose, p0.x, p0.y, shadowColor, m0x, m0y, midColor, m1x, m1y, midColor, p1.x, p1.y, shadowColor);
                emitQuad(vc, pose, m0x, m0y, midColor, o0x, o0y, zeroColor, o1x, o1y, zeroColor, m1x, m1y, midColor);
            }
        }
    }

    private record SmoothTexturedQuadState(
        TextureSetup textureSetup,
        Matrix3x2fc pose,
        float x0, float y0, float x1, float y1,
        float u0, float v0, float u1, float v1, int color,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI_TEXTURED; }

        @Override
        public void buildVertices(VertexConsumer vc) {
            vc.addVertexWith2DPose(pose, x0, y0).setUv(u0, v0).setColor(color);
            vc.addVertexWith2DPose(pose, x0, y1).setUv(u0, v1).setColor(color);
            vc.addVertexWith2DPose(pose, x1, y1).setUv(u1, v1).setColor(color);
            vc.addVertexWith2DPose(pose, x1, y0).setUv(u1, v0).setColor(color);
        }
    }

    private record CircularAvatarState(
        TextureSetup textureSetup,
        Matrix3x2fc pose,
        float cx, float cy, float radius,
        float u0, float v0, float u1, float v1, int color,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI_TEXTURED; }

        @Override
        public void buildVertices(VertexConsumer vc) {
            float uc = (u0 + u1) * 0.5f;
            float vcMid = (v0 + v1) * 0.5f;
            float ur = (u1 - u0) * 0.5f;
            float vr = (v1 - v0) * 0.5f;
            for (int i = 0; i < CIRCLE_SEGMENTS; i += 2) {
                float a0 = ((float) i / CIRCLE_SEGMENTS) * (PI * 2.0f);
                float a1 = ((float) (i + 1) / CIRCLE_SEGMENTS) * (PI * 2.0f);
                float a2 = ((float) Math.min(i + 2, CIRCLE_SEGMENTS) / CIRCLE_SEGMENTS) * (PI * 2.0f);
                float c0x = (float) Math.cos(a0), s0y = (float) Math.sin(a0);
                float c1x = (float) Math.cos(a1), s1y = (float) Math.sin(a1);
                float c2x = (float) Math.cos(a2), s2y = (float) Math.sin(a2);

                vc.addVertexWith2DPose(pose, cx, cy).setUv(uc, vcMid).setColor(color);
                vc.addVertexWith2DPose(pose, cx + c2x * radius, cy + s2y * radius).setUv(uc + c2x * ur, vcMid + s2y * vr).setColor(color);
                vc.addVertexWith2DPose(pose, cx + c1x * radius, cy + s1y * radius).setUv(uc + c1x * ur, vcMid + s1y * vr).setColor(color);
                vc.addVertexWith2DPose(pose, cx + c0x * radius, cy + s0y * radius).setUv(uc + c0x * ur, vcMid + s0y * vr).setColor(color);
            }
        }
    }

    private record SmoothLineState(
        Matrix3x2fc pose,
        float x0, float y0, float x1, float y1,
        float halfWidth, float pxSize, int color0, int color1, float glowAlpha,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

        @Override
        public void buildVertices(VertexConsumer vc) {
            float dx = x1 - x0;
            float dy = y1 - y0;
            float len = Math.max(0.001f, (float) Math.hypot(dx, dy));
            float nx = -dy / len;
            float ny = dx / len;

            if (glowAlpha > 0.02f) {
                float glowW = halfWidth + 2.0f * pxSize;
                int gc0 = NightColor.multiplyAlpha(color0, glowAlpha * 0.36f);
                int gc1 = NightColor.multiplyAlpha(color1, glowAlpha * 0.36f);
                int z0 = NightColor.withAlpha(color0, 0);
                int z1 = NightColor.withAlpha(color1, 0);
                emitQuad(vc, pose, x0 - nx * halfWidth, y0 - ny * halfWidth, gc0, x0 - nx * glowW, y0 - ny * glowW, z0, x1 - nx * glowW, y1 - ny * glowW, z1, x1 - nx * halfWidth, y1 - ny * halfWidth, gc1);
                emitQuad(vc, pose, x0 + nx * halfWidth, y0 + ny * halfWidth, gc0, x1 + nx * halfWidth, y1 + ny * halfWidth, gc1, x1 + nx * glowW, y1 + ny * glowW, z1, x0 + nx * glowW, y0 + ny * glowW, z0);
            }

            float aa = 0.72f * pxSize;
            float outer = halfWidth + aa;
            int z0 = NightColor.withAlpha(color0, 0);
            int z1 = NightColor.withAlpha(color1, 0);
            emitQuad(vc, pose, x0 - nx * outer, y0 - ny * outer, z0, x0 - nx * halfWidth, y0 - ny * halfWidth, color0, x1 - nx * halfWidth, y1 - ny * halfWidth, color1, x1 - nx * outer, y1 - ny * outer, z1);
            emitQuad(vc, pose, x0 - nx * halfWidth, y0 - ny * halfWidth, color0, x0 + nx * halfWidth, y0 + ny * halfWidth, color0, x1 + nx * halfWidth, y1 + ny * halfWidth, color1, x1 - nx * halfWidth, y1 - ny * halfWidth, color1);
            emitQuad(vc, pose, x0 + nx * halfWidth, y0 + ny * halfWidth, color0, x0 + nx * outer, y0 + ny * outer, z0, x1 + nx * outer, y1 + ny * outer, z1, x1 + nx * halfWidth, y1 + ny * halfWidth, color1);
        }
    }

    private record CircleRingState(
        Matrix3x2fc pose, float cx, float cy, float radius, float thickness, int color,
        ScreenRectangle scissorArea, ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

        @Override
        public void buildVertices(VertexConsumer vc) {
            float aa = 0.55f;
            float rIn0 = Math.max(0.0f, radius - thickness * 0.5f - aa);
            float rIn1 = Math.max(0.0f, radius - thickness * 0.5f);
            float rOut1 = radius + thickness * 0.5f;
            float rOut0 = rOut1 + aa;
            int zero = NightColor.withAlpha(color, 0);
            for (int i = 0; i < CIRCLE_SEGMENTS; i++) {
                float a0 = ((float) i / CIRCLE_SEGMENTS) * (PI * 2.0f);
                float a1 = ((float) (i + 1) / CIRCLE_SEGMENTS) * (PI * 2.0f);
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                emitQuad(vc, pose, cx + c0 * rIn0, cy + s0 * rIn0, zero, cx + c0 * rIn1, cy + s0 * rIn1, color, cx + c1 * rIn1, cy + s1 * rIn1, color, cx + c1 * rIn0, cy + s1 * rIn0, zero);
                emitQuad(vc, pose, cx + c0 * rIn1, cy + s0 * rIn1, color, cx + c0 * rOut1, cy + s0 * rOut1, color, cx + c1 * rOut1, cy + s1 * rOut1, color, cx + c1 * rIn1, cy + s1 * rIn1, color);
                emitQuad(vc, pose, cx + c0 * rOut1, cy + s0 * rOut1, color, cx + c0 * rOut0, cy + s0 * rOut0, zero, cx + c1 * rOut0, cy + s1 * rOut0, zero, cx + c1 * rOut1, cy + s1 * rOut1, color);
            }
        }
    }

    private record ArcRingState(
        Matrix3x2fc pose, float cx, float cy, float radius, float thickness,
        float startAngleRad, float sweepAngleRad, int startColor, int endColor,
        ScreenRectangle scissorArea, ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

        @Override
        public void buildVertices(VertexConsumer vc) {
            float aa = 0.55f;
            float rIn0 = Math.max(0.0f, radius - thickness * 0.5f - aa);
            float rIn1 = Math.max(0.0f, radius - thickness * 0.5f);
            float rOut1 = radius + thickness * 0.5f;
            float rOut0 = rOut1 + aa;
            int segs = Math.max(8, Math.round(CIRCLE_SEGMENTS * (Math.abs(sweepAngleRad) / (PI * 2.0f))));
            for (int i = 0; i < segs; i++) {
                float t0 = (float) i / segs;
                float t1 = (float) (i + 1) / segs;
                float a0 = startAngleRad + sweepAngleRad * t0;
                float a1 = startAngleRad + sweepAngleRad * t1;
                int col0 = NightColor.lerp(startColor, endColor, t0);
                int col1 = NightColor.lerp(startColor, endColor, t1);
                int z0 = NightColor.withAlpha(col0, 0);
                int z1 = NightColor.withAlpha(col1, 0);
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                emitQuad(vc, pose, cx + c0 * rIn0, cy + s0 * rIn0, z0, cx + c0 * rIn1, cy + s0 * rIn1, col0, cx + c1 * rIn1, cy + s1 * rIn1, col1, cx + c1 * rIn0, cy + s1 * rIn0, z1);
                emitQuad(vc, pose, cx + c0 * rIn1, cy + s0 * rIn1, col0, cx + c0 * rOut1, cy + s0 * rOut1, col0, cx + c1 * rOut1, cy + s1 * rOut1, col1, cx + c1 * rIn1, cy + s1 * rIn1, col1);
                emitQuad(vc, pose, cx + c0 * rOut1, cy + s0 * rOut1, col0, cx + c0 * rOut0, cy + s0 * rOut0, z0, cx + c1 * rOut0, cy + s1 * rOut0, z1, cx + c1 * rOut1, cy + s1 * rOut1, col1);
            }
        }
    }

    private record CircleFillState(
        Matrix3x2fc pose, float cx, float cy, float radius, int color,
        ScreenRectangle scissorArea, ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

        @Override
        public void buildVertices(VertexConsumer vc) {
            float aa = 0.6f;
            float rCore = Math.max(0.1f, radius - aa * 0.5f);
            float rOuter = radius + aa;
            int zero = NightColor.withAlpha(color, 0);
            for (int i = 0; i < CIRCLE_SEGMENTS; i++) {
                float a0 = ((float) i / CIRCLE_SEGMENTS) * (PI * 2.0f);
                float a1 = ((float) (i + 1) / CIRCLE_SEGMENTS) * (PI * 2.0f);
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                emitQuad(vc, pose, cx, cy, color, cx + c0 * rCore, cy + s0 * rCore, color, cx + c1 * rCore, cy + s1 * rCore, color, cx, cy, color);
                emitQuad(vc, pose, cx + c0 * rCore, cy + s0 * rCore, color, cx + c0 * rOuter, cy + s0 * rOuter, zero, cx + c1 * rOuter, cy + s1 * rOuter, zero, cx + c1 * rCore, cy + s1 * rCore, color);
            }
        }
    }

    private record TriangleElementState(
        Matrix3x2fc pose, float x0, float y0, float x1, float y1, float x2, float y2, int color,
        ScreenRectangle scissorArea, ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
        @Override public void buildVertices(VertexConsumer vc) {
            emitQuad(vc, pose, x0, y0, color, x1, y1, color, x2, y2, color, x2, y2, color);
        }
    }

    private record DiamondMarkerState(
        Matrix3x2fc pose, float cx, float cy, float r, float pxSize, int color,
        ScreenRectangle scissorArea, ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
        @Override public void buildVertices(VertexConsumer vc) {
            float sr = r + 1.0f * pxSize;
            int shadowCol = NightColor.multiplyAlpha(0xFF080A0E, (NightColor.alpha(color) / 255.0f) * 0.55f);
            emitQuad(vc, pose, cx, cy - sr, shadowCol, cx + sr, cy, shadowCol, cx, cy + sr, shadowCol, cx - sr, cy, shadowCol);
            emitQuad(vc, pose, cx, cy - r, color, cx + r, cy, color, cx, cy + r, color, cx - r, cy, color);
        }
    }

    private record SmoothSelectiveRoundedQuadState(
        Matrix3x2fc pose,
        float x, float y, float w, float h,
        float topRadius, float bottomRadius,
        int topLeft, int topRight, int bottomLeft, int bottomRight,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

        private int sample(float px, float py) {
            float tx = Math.clamp((px - x) / Math.max(1.0f, w), 0.0f, 1.0f);
            float ty = Math.clamp((py - y) / Math.max(1.0f, h), 0.0f, 1.0f);
            int top = NightColor.lerp(topLeft, topRight, tx);
            int bot = NightColor.lerp(bottomLeft, bottomRight, tx);
            return NightColor.lerp(top, bot, ty);
        }

        @Override
        public void buildVertices(VertexConsumer vc) {
            float aa = 0.45f;
            float maxHalfW = w * 0.5f;
            float rTop = Math.max(aa, Math.min(topRadius, Math.min(maxHalfW, h - aa)));
            float rBot = Math.max(aa, Math.min(bottomRadius, Math.min(maxHalfW, h - rTop)));

            float ix = x + aa;
            float iy = y + aa;
            float iw = Math.max(0.1f, w - aa * 2.0f);
            float ih = Math.max(0.1f, h - aa * 2.0f);
            float irTop = Math.max(0.0f, rTop - aa);
            float irBot = Math.max(0.0f, rBot - aa);

            float midTop = iy + irTop;
            float midBot = iy + ih - irBot;

            if (irTop > 0.05f) {
                float prevY = iy;
                float prevInset = irTop;
                for (int i = 1; i <= CORNER_SEGMENTS; i++) {
                    float theta = ((float) i / CORNER_SEGMENTS) * (PI * 0.5f);
                    float curY = iy + irTop * (1.0f - (float) Math.cos(theta));
                    float curInset = irTop * (1.0f - (float) Math.sin(theta));
                    float lx0 = ix + prevInset, rx0 = ix + iw - prevInset;
                    float lx1 = ix + curInset, rx1 = ix + iw - curInset;
                    emitQuad(
                        vc, pose,
                        lx0, prevY, sample(lx0, prevY),
                        lx1, curY, sample(lx1, curY),
                        rx1, curY, sample(rx1, curY),
                        rx0, prevY, sample(rx0, prevY)
                    );
                    prevY = curY;
                    prevInset = curInset;
                }
            }

            if (midBot > midTop + 0.02f) {
                emitQuad(
                    vc, pose,
                    ix, midTop, sample(ix, midTop),
                    ix, midBot, sample(ix, midBot),
                    ix + iw, midBot, sample(ix + iw, midBot),
                    ix + iw, midTop, sample(ix + iw, midTop)
                );
            }

            if (irBot > 0.05f) {
                float prevY = midBot;
                float prevInset = 0.0f;
                for (int i = 1; i <= CORNER_SEGMENTS; i++) {
                    float theta = ((float) i / CORNER_SEGMENTS) * (PI * 0.5f);
                    float curY = midBot + irBot * (float) Math.sin(theta);
                    float curInset = irBot * (1.0f - (float) Math.cos(theta));
                    float lx0 = ix + prevInset, rx0 = ix + iw - prevInset;
                    float lx1 = ix + curInset, rx1 = ix + iw - curInset;
                    emitQuad(
                        vc, pose,
                        lx0, prevY, sample(lx0, prevY),
                        lx1, curY, sample(lx1, curY),
                        rx1, curY, sample(rx1, curY),
                        rx0, prevY, sample(rx0, prevY)
                    );
                    prevY = curY;
                    prevInset = curInset;
                }
            }

            List<PerimeterSample> ring = buildPerimeter(x, y, w, h, rTop, rBot, rBot, rTop);
            int count = ring.size();
            for (int i = 0; i < count; i++) {
                PerimeterSample p0 = ring.get(i);
                PerimeterSample p1 = ring.get((i + 1) % count);
                int c0 = sample(p0.x, p0.y);
                int c1 = sample(p1.x, p1.y);
                emitQuad(
                    vc, pose,
                    p0.x - p0.nx * aa, p0.y - p0.ny * aa, c0,
                    p0.x + p0.nx * aa, p0.y + p0.ny * aa, NightColor.withAlpha(c0, 0),
                    p1.x + p1.nx * aa, p1.y + p1.ny * aa, NightColor.withAlpha(c1, 0),
                    p1.x - p1.nx * aa, p1.y - p1.ny * aa, c1
                );
            }
        }
    }

    private static List<PerimeterSample> buildSubdividedPerimeter(
        float x, float y, float w, float h,
        float rTR, float rBR, float rBL, float rTL,
        int edgeSteps
    ) {
        int cornerSteps = 8;
        List<PerimeterSample> out = new ArrayList<>((cornerSteps + 1) * 4 + edgeSteps * 4);
        addCornerArc(out, x + w - rTR, y + rTR, rTR, -PI * 0.5f, 0.0f, cornerSteps);
        addStraightEdge(out, x + w, y + rTR, x + w, y + h - rBR, 1.0f, 0.0f, edgeSteps);
        addCornerArc(out, x + w - rBR, y + h - rBR, rBR, 0.0f, PI * 0.5f, cornerSteps);
        addStraightEdge(out, x + w - rBR, y + h, x + rBL, y + h, 0.0f, 1.0f, edgeSteps);
        addCornerArc(out, x + rBL, y + h - rBL, rBL, PI * 0.5f, PI, cornerSteps);
        addStraightEdge(out, x, y + h - rBL, x, y + rTL, -1.0f, 0.0f, edgeSteps);
        addCornerArc(out, x + rTL, y + rTL, rTL, PI, PI * 1.5f, cornerSteps);
        addStraightEdge(out, x + rTL, y, x + w - rTR, y, 0.0f, -1.0f, edgeSteps);
        return out;
    }

    private static void addCornerArc(List<PerimeterSample> out, float cx, float cy, float cr, float a0, float a1, int steps) {
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / (float) steps;
            float ang = a0 + (a1 - a0) * t;
            float nx = (float) Math.cos(ang);
            float ny = (float) Math.sin(ang);
            out.add(new PerimeterSample(cx + nx * cr, cy + ny * cr, nx, ny));
        }
    }

    private static void addStraightEdge(
        List<PerimeterSample> out,
        float x0, float y0, float x1, float y1,
        float nx, float ny, int steps
    ) {
        if (Math.hypot(x1 - x0, y1 - y0) <= 0.5f || steps <= 1) {
            return;
        }
        for (int k = 1; k < steps; k++) {
            float t = (float) k / (float) steps;
            out.add(new PerimeterSample(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, nx, ny));
        }
    }

    private static void emitSelectiveMesh(
        VertexConsumer vc,
        Matrix3x2fc pose,
        float x, float y, float w, float h,
        float topRadius, float bottomRadius,
        int cols, int midRows,
        PointColorSampler sampler
    ) {
        float aa = 0.45f;
        float maxHalfW = w * 0.5f;
        float rTop = Math.max(aa, Math.min(topRadius, Math.min(maxHalfW, h - aa)));
        float rBot = Math.max(aa, Math.min(bottomRadius, Math.min(maxHalfW, h - rTop)));

        float ix = x + aa;
        float iy = y + aa;
        float iw = Math.max(0.1f, w - aa * 2.0f);
        float ih = Math.max(0.1f, h - aa * 2.0f);
        float irTop = Math.max(0.0f, rTop - aa);
        float irBot = Math.max(0.0f, rBot - aa);

        float midTop = iy + irTop;
        float midBot = iy + ih - irBot;
        int capSteps = 7;

        if (irTop > 0.05f) {
            float prevY = iy;
            float prevInset = irTop;
            for (int i = 1; i <= capSteps; i++) {
                float theta = ((float) i / capSteps) * (PI * 0.5f);
                float curY = iy + irTop * (1.0f - (float) Math.cos(theta));
                float curInset = irTop * (1.0f - (float) Math.sin(theta));
                emitSubdividedStrip(vc, pose, ix + prevInset, ix + iw - prevInset, prevY, ix + curInset, ix + iw - curInset, curY, cols, sampler);
                prevY = curY;
                prevInset = curInset;
            }
        }

        if (midBot > midTop + 0.02f) {
            for (int r = 0; r < midRows; r++) {
                float y0 = midTop + (midBot - midTop) * ((float) r / (float) midRows);
                float y1 = midTop + (midBot - midTop) * ((float) (r + 1) / (float) midRows);
                emitSubdividedStrip(vc, pose, ix, ix + iw, y0, ix, ix + iw, y1, cols, sampler);
            }
        }

        if (irBot > 0.05f) {
            float prevY = midBot;
            float prevInset = 0.0f;
            for (int i = 1; i <= capSteps; i++) {
                float theta = ((float) i / capSteps) * (PI * 0.5f);
                float curY = midBot + irBot * (float) Math.sin(theta);
                float curInset = irBot * (1.0f - (float) Math.cos(theta));
                emitSubdividedStrip(vc, pose, ix + prevInset, ix + iw - prevInset, prevY, ix + curInset, ix + iw - curInset, curY, cols, sampler);
                prevY = curY;
                prevInset = curInset;
            }
        }

        List<PerimeterSample> ring = buildSubdividedPerimeter(x, y, w, h, rTop, rBot, rBot, rTop, cols);
        int count = ring.size();
        for (int i = 0; i < count; i++) {
            PerimeterSample p0 = ring.get(i);
            PerimeterSample p1 = ring.get((i + 1) % count);
            int c0 = sampler.sample(p0.x, p0.y);
            int c1 = sampler.sample(p1.x, p1.y);
            emitQuad(
                vc, pose,
                p0.x - p0.nx * aa, p0.y - p0.ny * aa, c0,
                p0.x + p0.nx * aa, p0.y + p0.ny * aa, NightColor.withAlpha(c0, 0),
                p1.x + p1.nx * aa, p1.y + p1.ny * aa, NightColor.withAlpha(c1, 0),
                p1.x - p1.nx * aa, p1.y - p1.ny * aa, c1
            );
        }
    }

    private static void emitSubdividedStrip(
        VertexConsumer vc,
        Matrix3x2fc pose,
        float lx0, float rx0, float y0,
        float lx1, float rx1, float y1,
        int cols,
        PointColorSampler sampler
    ) {
        float span0 = rx0 - lx0;
        float span1 = rx1 - lx1;
        if (span0 <= 0.01f && span1 <= 0.01f) {
            return;
        }
        for (int c = 0; c < cols; c++) {
            float u0 = (float) c / (float) cols;
            float u1 = (float) (c + 1) / (float) cols;
            float ax = lx0 + span0 * u0;
            float dx = lx0 + span0 * u1;
            float bx = lx1 + span1 * u0;
            float cx = lx1 + span1 * u1;
            emitQuad(
                vc, pose,
                ax, y0, sampler.sample(ax, y0),
                bx, y1, sampler.sample(bx, y1),
                cx, y1, sampler.sample(cx, y1),
                dx, y0, sampler.sample(dx, y0)
            );
        }
    }

    @FunctionalInterface
    private interface PointColorSampler {
        int sample(float px, float py);
    }

    private record DynamicHoverMeshState(
        Matrix3x2fc pose,
        float x, float y, float w, float h,
        float topRadius, float bottomRadius,
        float focusX, float focusY,
        float phase, float maxAlphaNorm,
        int primary, int secondary, int crest,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState, PointColorSampler {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

        @Override
        public int sample(float px, float py) {
            float nx = Math.clamp((px - x) / Math.max(1.0f, w), 0.0f, 1.0f);
            float ny = Math.clamp((py - y) / Math.max(1.0f, h), 0.0f, 1.0f);

            float aspect = Math.clamp(w / Math.max(1.0f, h), 0.65f, 2.5f);
            float dxF = (nx - focusX) * (aspect * 0.72f);
            float dyF = ny - focusY;
            float spot = (float) Math.exp(-(dxF * dxF + dyF * dyF) * 3.0f);

            float ax1 = 0.5f + 0.42f * (float) Math.cos(phase * 1.45f);
            float ay1 = 0.5f + 0.36f * (float) Math.sin(phase * 1.12f);
            float ax2 = 0.5f - 0.40f * (float) Math.cos(phase * 1.18f + 1.45f);
            float ay2 = 0.5f + 0.38f * (float) Math.sin(phase * 1.52f + 2.35f);

            float d1x = nx - ax1, d1y = ny - ay1;
            float d2x = nx - ax2, d2y = ny - ay2;
            float lobe1 = (float) Math.exp(-(d1x * d1x + d1y * d1y) * 2.35f);
            float lobe2 = (float) Math.exp(-(d2x * d2x + d2y * d2y) * 2.35f);

            float diagWave = 0.5f + 0.5f * (float) Math.sin(nx * 3.2f - ny * 2.2f - phase * 2.55f);

            float duoMix = Math.clamp((lobe2 / Math.max(0.001f, lobe1 + lobe2)) * 0.72f + diagWave * 0.28f, 0.0f, 1.0f);
            int baseRgb = NightColor.lerp(primary, secondary, duoMix);
            float crestMix = Math.clamp(spot * (0.42f + 0.28f * diagWave) + lobe1 * lobe2 * 0.26f, 0.0f, 0.76f);
            int rgb = NightColor.lerp(baseRgb, crest, crestMix);

            float auroraField = 0.22f + 0.46f * Math.max(lobe1, lobe2) + 0.16f * diagWave;
            float field = Math.clamp(auroraField * 0.56f + spot * 0.80f, 0.0f, 1.0f);
            int a = Math.clamp(Math.round(255.0f * maxAlphaNorm * field), 0, 255);
            return NightColor.withAlpha(rgb, a);
        }

        @Override
        public void buildVertices(VertexConsumer vc) {
            int midRows = h > 26.0f ? 5 : 2;
            emitSelectiveMesh(vc, pose, x, y, w, h, topRadius, bottomRadius, 8, midRows, this);
        }
    }

    private record DynamicActiveStripState(
        Matrix3x2fc pose,
        float x, float y, float w, float h,
        float topRadius, float bottomRadius,
        int restLeft, int restRight,
        float focusX, float phase,
        float hoverAmount, float alpha,
        int primary, int secondary, int crest,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState, PointColorSampler {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

        @Override
        public int sample(float px, float py) {
            float nx = Math.clamp((px - x) / Math.max(1.0f, w), 0.0f, 1.0f);
            float ny = Math.clamp((py - y) / Math.max(1.0f, h), 0.0f, 1.0f);

            int restCol = NightColor.lerp(restLeft, restRight, nx);

            float wave1 = 0.5f + 0.5f * (float) Math.sin(nx * 3.6f - phase * 2.85f + ny * 0.9f);
            float wave2 = 0.5f + 0.5f * (float) Math.cos(nx * 2.4f + phase * 1.95f - ny * 0.7f);
            float dxF = (nx - focusX) * 1.65f;
            float spotX = (float) Math.exp(-(dxF * dxF) * 2.9f);

            int dynRgb = NightColor.lerp(primary, secondary, Math.clamp(wave1 * 0.75f + (1.0f - wave2) * 0.25f, 0.0f, 1.0f));
            float shimmer = Math.clamp(spotX * 0.44f + (wave1 * wave2) * 0.34f, 0.0f, 0.68f);
            dynRgb = NightColor.lerp(dynRgb, crest, shimmer);

            int dynCol = NightColor.withAlpha(dynRgb, Math.clamp(Math.round(248.0f * alpha), 0, 255));
            return NightColor.lerp(restCol, dynCol, hoverAmount);
        }

        @Override
        public void buildVertices(VertexConsumer vc) {
            emitSelectiveMesh(vc, pose, x, y, w, h, topRadius, bottomRadius, 10, 2, this);
        }
    }

    private record DynamicHoverBorderState(
        Matrix3x2fc pose,
        float x, float y, float w, float h,
        float radius, float thickness,
        int baseTopRim, int baseBotRim,
        float focusX, float focusY, float phase,
        float hoverAmount, float rimAlphaScale,
        int primary, int secondary, int crest,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

        private int sampleRim(float px, float py) {
            float vy = Math.clamp((py - y) / Math.max(1.0f, h), 0.0f, 1.0f);
            int baseCol = NightColor.lerp(baseTopRim, baseBotRim, vy);

            float cx = x + w * 0.5f;
            float cy = y + h * 0.5f;
            float ang = (float) Math.atan2((py - cy) / Math.max(1.0f, h * 0.5f), (px - cx) / Math.max(1.0f, w * 0.5f));

            float orbit = 0.5f + 0.5f * (float) Math.cos(ang - phase * 2.35f);
            float twinArc = 0.5f + 0.5f * (float) Math.cos(ang * 2.0f - phase * 2.35f);
            float ribbon = twinArc * twinArc;

            float fx = x + focusX * w;
            float fy = y + focusY * h;
            float dx = px - fx;
            float dy = py - fy;
            float reachSq = Math.max(420.0f, (w * w + h * h) * 0.22f);
            float prox = (float) Math.exp(-(dx * dx + dy * dy) / reachSq);

            int dynRgb = NightColor.lerp(primary, secondary, 1.0f - orbit);
            float crestMix = Math.clamp(prox * 0.56f + ribbon * 0.36f, 0.0f, 0.78f);
            dynRgb = NightColor.lerp(dynRgb, crest, crestMix);

            float dynA = Math.clamp((0.40f + 0.34f * ribbon + 0.38f * prox) * rimAlphaScale, 0.0f, 0.98f);
            int dynCol = NightColor.withAlpha(dynRgb, Math.round(dynA * 255.0f));
            return NightColor.lerp(baseCol, dynCol, hoverAmount);
        }

        @Override
        public void buildVertices(VertexConsumer vc) {
            float aa = 0.55f;
            List<PerimeterSample> ring = buildSubdividedPerimeter(x, y, w, h, radius, radius, radius, radius, 10);
            int count = ring.size();
            for (int i = 0; i < count; i++) {
                PerimeterSample p0 = ring.get(i);
                PerimeterSample p1 = ring.get((i + 1) % count);
                int c0 = sampleRim(p0.x, p0.y);
                int c1 = sampleRim(p1.x, p1.y);
                int c0Zero = NightColor.withAlpha(c0, 0);
                int c1Zero = NightColor.withAlpha(c1, 0);

                float out0x = p0.x + p0.nx * aa, out0y = p0.y + p0.ny * aa;
                float out1x = p1.x + p1.nx * aa, out1y = p1.y + p1.ny * aa;
                float in0x = p0.x - p0.nx * thickness, in0y = p0.y - p0.ny * thickness;
                float in1x = p1.x - p1.nx * thickness, in1y = p1.y - p1.ny * thickness;
                float inf0x = p0.x - p0.nx * (thickness + aa), inf0y = p0.y - p0.ny * (thickness + aa);
                float inf1x = p1.x - p1.nx * (thickness + aa), inf1y = p1.y - p1.ny * (thickness + aa);

                emitQuad(vc, pose, p0.x, p0.y, c0, out0x, out0y, c0Zero, out1x, out1y, c1Zero, p1.x, p1.y, c1);
                emitQuad(vc, pose, in0x, in0y, c0, p0.x, p0.y, c0, p1.x, p1.y, c1, in1x, in1y, c1);
                emitQuad(vc, pose, inf0x, inf0y, c0Zero, in0x, in0y, c0, in1x, in1y, c1, inf1x, inf1y, c1Zero);
            }
        }
    }
}
