// src/main/java/dev/nightlib/render/SatoshiFont.java
package dev.nightlib.render;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.nightlib.asset.NightAssets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SatoshiFont {
    public record PlacedGlyph(
        float x0, float y0, float x1, float y1,
        float u0, float v0, float u1, float v1,
        int cTopLeft, int cBotLeft, int cBotRight, int cTopRight
    ) {}

    private record GlyphInfo(
        float advance, boolean empty,
        float xOff, float yOff, float w, float h,
        float u0, float v0, float u1, float v1
    ) {
        static GlyphInfo emptyGlyph(float adv) {
            return new GlyphInfo(adv, true, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f);
        }
    }

    private record WeightData(
        float lineHeight,
        Map<Integer, GlyphInfo> glyphs,
        Map<Long, Float> kerning
    ) {}

    private static volatile Map<SatoshiWeight, WeightData> cachedWeights;

    private SatoshiFont() {
    }

    public static void reloadMetrics() {
        cachedWeights = loadMetrics();
    }

    private static Map<SatoshiWeight, WeightData> weights() {
        Map<SatoshiWeight, WeightData> local = cachedWeights;
        if (local == null) {
            synchronized (SatoshiFont.class) {
                local = cachedWeights;
                if (local == null) {
                    local = loadMetrics();
                    cachedWeights = local;
                }
            }
        }
        return local;
    }

    private static Map<SatoshiWeight, WeightData> loadMetrics() {
        Map<SatoshiWeight, WeightData> out = new EnumMap<>(SatoshiWeight.class);
        InputStream stream = SatoshiFont.class.getResourceAsStream(NightAssets.fontMetricsClasspath());
        if (stream == null) {
            return out;
        }
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            JsonObject weightsObj = root.getAsJsonObject("weights");
            if (weightsObj == null) {
                return out;
            }
            for (SatoshiWeight w : SatoshiWeight.values()) {
                JsonObject wObj = weightsObj.getAsJsonObject(w.key());
                if (wObj == null) {
                    continue;
                }
                float lineHeight = wObj.get("lineHeight").getAsFloat();
                Map<Integer, GlyphInfo> glyphMap = new HashMap<>(160);
                JsonObject gObj = wObj.getAsJsonObject("glyphs");
                for (Map.Entry<String, JsonElement> entry : gObj.entrySet()) {
                    int code;
                    try {
                        code = Integer.parseInt(entry.getKey());
                    } catch (NumberFormatException ignored) {
                        continue;
                    }
                    JsonObject obj = entry.getValue().getAsJsonObject();
                    float adv = obj.get("adv").getAsFloat();
                    boolean isEmpty = obj.has("empty") && obj.get("empty").getAsBoolean();
                    if (isEmpty) {
                        glyphMap.put(code, GlyphInfo.emptyGlyph(adv));
                    } else {
                        glyphMap.put(code, new GlyphInfo(
                            adv,
                            false,
                            obj.get("x").getAsFloat(),
                            obj.get("y").getAsFloat(),
                            obj.get("w").getAsFloat(),
                            obj.get("h").getAsFloat(),
                            obj.get("u0").getAsFloat(),
                            obj.get("v0").getAsFloat(),
                            obj.get("u1").getAsFloat(),
                            obj.get("v1").getAsFloat()
                        ));
                    }
                }
                Map<Long, Float> kernMap = new HashMap<>(512);
                JsonObject kObj = wObj.getAsJsonObject("kerning");
                if (kObj != null) {
                    for (Map.Entry<String, JsonElement> entry : kObj.entrySet()) {
                        String pairKey = entry.getKey();
                        int sep = pairKey.indexOf(':');
                        if (sep <= 0) {
                            continue;
                        }
                        try {
                            int left = Integer.parseInt(pairKey.substring(0, sep));
                            int right = Integer.parseInt(pairKey.substring(sep + 1));
                            kernMap.put(packPair(left, right), entry.getValue().getAsFloat());
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
                out.put(w, new WeightData(lineHeight, glyphMap, kernMap));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static long packPair(int a, int b) {
        return (((long) a) << 32) | (((long) b) & 0xFFFFFFFFL);
    }

    public static float width(String text, float sizePx) {
        return width(text, sizePx, SatoshiWeight.MEDIUM);
    }

    public static float width(String text, float sizePx, SatoshiWeight weight) {
        if (text == null || text.isEmpty() || sizePx <= 0.0f) {
            return 0.0f;
        }
        WeightData data = weights().get(weight);
        if (data == null) {
            return text.length() * sizePx * 0.55f;
        }
        float advSum = 0.0f;
        int prevCode = -1;
        Font vanillaFont = Minecraft.getInstance() != null ? Minecraft.getInstance().font : null;
        for (int i = 0, len = text.length(); i < len; i++) {
            int code = text.charAt(i);
            if (prevCode >= 0) {
                Float kern = data.kerning.get(packPair(prevCode, code));
                if (kern != null) {
                    advSum += kern * sizePx;
                }
            }
            GlyphInfo g = data.glyphs.get(code);
            if (g != null) {
                advSum += g.advance * sizePx;
            } else if (vanillaFont != null) {
                advSum += vanillaFont.width(String.valueOf((char) code)) * (sizePx / 8.0f);
            } else {
                advSum += 0.62f * sizePx;
            }
            prevCode = code;
        }
        return advSum;
    }

    public static String ellipsize(String text, float maxWidthPx, float sizePx, SatoshiWeight weight) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (width(text, sizePx, weight) <= maxWidthPx) {
            return text;
        }
        String suffix = "...";
        int end = text.length();
        while (end > 0 && width(text.substring(0, end) + suffix, sizePx, weight) > maxWidthPx) {
            end--;
        }
        return text.substring(0, end).stripTrailing() + suffix;
    }

    public static String trimTailToWidth(String text, float maxWidthPx, float sizePx, SatoshiWeight weight) {
        if (text == null || text.isEmpty() || width(text, sizePx, weight) <= maxWidthPx) {
            return text != null ? text : "";
        }
        int start = text.length();
        while (start > 0 && width(text.substring(start - 1), sizePx, weight) <= maxWidthPx) {
            start--;
        }
        return text.substring(start);
    }

    public static List<String> wrapLines(String text, float maxWidthPx, float sizePx, SatoshiWeight weight) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String[] words = text.trim().split("\\s+");
        List<String> lines = new ArrayList<>(3);
        String current = "";
        for (String word : words) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (current.isEmpty() || width(candidate, sizePx, weight) <= maxWidthPx) {
                current = candidate;
            } else {
                lines.add(current);
                current = word;
            }
        }
        if (!current.isEmpty()) {
            lines.add(current);
        }
        return lines;
    }

    public static void draw(
        GuiGraphicsExtractor graphics,
        String text,
        float x,
        float y,
        float sizePx,
        TextGradient gradient,
        SatoshiWeight weight
    ) {
        if (text == null || text.isEmpty() || sizePx <= 0.5f) {
            return;
        }
        int maxAlpha = Math.max(
            Math.max(NightColor.alpha(gradient.topLeft()), NightColor.alpha(gradient.topRight())),
            Math.max(NightColor.alpha(gradient.bottomLeft()), NightColor.alpha(gradient.bottomRight()))
        );
        if (maxAlpha < 3) {
            return;
        }

        WeightData data = weights().get(weight);
        if (data == null) {
            return;
        }

        float totalW = Math.max(1.0f, width(text, sizePx, weight));
        List<PlacedGlyph> quads = new ArrayList<>(text.length());
        float penX = x;
        float minX = x;
        float minY = y;
        float maxX = x + totalW;
        float maxY = y + sizePx;
        int prevCode = -1;
        Font vanillaFont = Minecraft.getInstance().font;

        for (int i = 0, len = text.length(); i < len; i++) {
            char ch = text.charAt(i);
            int code = ch;
            if (prevCode >= 0) {
                Float kern = data.kerning.get(packPair(prevCode, code));
                if (kern != null) {
                    penX += kern * sizePx;
                }
            }
            GlyphInfo g = data.glyphs.get(code);
            if (g != null) {
                if (!g.empty) {
                    float gx0 = penX + g.xOff * sizePx;
                    float gy0 = y + g.yOff * sizePx;
                    float gx1 = gx0 + g.w * sizePx;
                    float gy1 = gy0 + g.h * sizePx;

                    if (gx0 < minX) minX = gx0;
                    if (gy0 < minY) minY = gy0;
                    if (gx1 > maxX) maxX = gx1;
                    if (gy1 > maxY) maxY = gy1;

                    float hx0 = Math.clamp((gx0 - x) / totalW, 0.0f, 1.0f);
                    float hx1 = Math.clamp((gx1 - x) / totalW, 0.0f, 1.0f);
                    float vy0 = Math.clamp((gy0 - y) / sizePx, 0.0f, 1.0f);
                    float vy1 = Math.clamp((gy1 - y) / sizePx, 0.0f, 1.0f);

                    quads.add(new PlacedGlyph(
                        gx0, gy0, gx1, gy1,
                        g.u0, g.v0, g.u1, g.v1,
                        gradient.sample(hx0, vy0),
                        gradient.sample(hx0, vy1),
                        gradient.sample(hx1, vy1),
                        gradient.sample(hx1, vy0)
                    ));
                }
                penX += g.advance * sizePx;
            } else if (vanillaFont != null) {
                float vScale = sizePx / 8.0f;
                String s = String.valueOf(ch);
                int col = gradient.sample(Math.clamp((penX - x) / totalW, 0.0f, 1.0f), 0.5f);
                var pose = graphics.pose();
                pose.pushMatrix();
                pose.translate(penX, y);
                pose.scale(vScale, vScale);
                graphics.text(vanillaFont, s, 0, 0, col, false);
                pose.popMatrix();
                penX += vanillaFont.width(s) * vScale;
            } else {
                GlyphInfo fb = data.glyphs.get((int) '?');
                penX += (fb != null ? fb.advance : 0.6f) * sizePx;
            }
            prevCode = code;
        }

        if (quads.isEmpty()) {
            return;
        }

        AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(NightAssets.fontAtlasTexture());
        TextureSetup setup = TextureSetup.singleTexture(tex.getTextureView(), tex.getSampler());
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        int ix0 = (int) Math.floor(minX);
        int iy0 = (int) Math.floor(minY);
        int iw = Math.max(1, (int) Math.ceil(maxX) - ix0);
        int ih = Math.max(1, (int) Math.ceil(maxY) - iy0);
        ScreenRectangle transformed = new ScreenRectangle(ix0, iy0, iw, ih).transformMaxBounds(pose);
        ScreenRectangle bounds = scissor != null ? scissor.intersection(transformed) : transformed;
        if (bounds == null) {
            return;
        }

        graphics.guiRenderState.addGuiElement(new SatoshiTextRunState(setup, pose, quads, scissor, bounds));
    }

    public static void drawCentered(
        GuiGraphicsExtractor graphics,
        String text,
        float centerX,
        float y,
        float sizePx,
        TextGradient gradient,
        SatoshiWeight weight
    ) {
        float w = width(text, sizePx, weight);
        draw(graphics, text, centerX - w * 0.5f, y, sizePx, gradient, weight);
    }

    public static void drawRight(
        GuiGraphicsExtractor graphics,
        String text,
        float rightX,
        float y,
        float sizePx,
        TextGradient gradient,
        SatoshiWeight weight
    ) {
        float w = width(text, sizePx, weight);
        draw(graphics, text, rightX - w, y, sizePx, gradient, weight);
    }

    private record SatoshiTextRunState(
        TextureSetup textureSetup,
        Matrix3x2fc pose,
        List<PlacedGlyph> glyphs,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements GuiElementRenderState {
        @Override
        public RenderPipeline pipeline() {
            return RenderPipelines.GUI_TEXTURED;
        }

        @Override
        public void buildVertices(VertexConsumer vc) {
            for (int i = 0, n = glyphs.size(); i < n; i++) {
                PlacedGlyph g = glyphs.get(i);
                vc.addVertexWith2DPose(pose, g.x0, g.y0).setUv(g.u0, g.v0).setColor(g.cTopLeft);
                vc.addVertexWith2DPose(pose, g.x0, g.y1).setUv(g.u0, g.v1).setColor(g.cBotLeft);
                vc.addVertexWith2DPose(pose, g.x1, g.y1).setUv(g.u1, g.v1).setColor(g.cBotRight);
                vc.addVertexWith2DPose(pose, g.x1, g.y0).setUv(g.u1, g.v0).setColor(g.cTopRight);
            }
        }
    }
}
