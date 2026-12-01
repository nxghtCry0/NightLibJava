// src/main/java/dev/nightlib/render/BlockIconRenderer.java
package dev.nightlib.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.textures.FilterMode;
import dev.nightlib.asset.LucideIcon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

import java.util.Locale;
import java.util.Set;

public final class BlockIconRenderer {
    private static volatile boolean pipRegistered = false;
    private static long currentFrameId = 1L;
    private static long lastAtlasFrameId = 0L;
    private static GuiItemAtlas sharedAtlas;
    private static int sharedSlotSize = 0;
    private static Object lastResourceManager;

    private BlockIconRenderer() {
    }

    public static void markPipRegistered() {
        pipRegistered = true;
    }

    public static void beginGuiFrame() {
        currentFrameId++;
    }

    public static void invalidateAtlas() {
        if (sharedAtlas != null) {
            sharedAtlas.close();
            sharedAtlas = null;
        }
        sharedSlotSize = 0;
    }

    public static void drawBlockIcon(
        GuiGraphicsExtractor graphics,
        String blockId,
        int fallbackColor,
        float x,
        float y,
        float size,
        float alpha
    ) {
        float a = Math.clamp(alpha, 0.0f, 1.0f);
        if (a <= 0.01f) {
            return;
        }
        String trimmed = blockId.trim().toLowerCase(Locale.ROOT);
        String normalized = trimmed.indexOf(':') >= 0 ? trimmed : "minecraft:" + trimmed;
        Identifier id = Identifier.tryParse(normalized);
        if (id == null) {
            id = Identifier.withDefaultNamespace("stone");
        }
        Block block = BuiltInRegistries.BLOCK.getOptional(id).orElse(Blocks.AIR);
        drawBlockIcon(graphics, block, id, fallbackColor, x, y, size, a);
    }

    public static void drawBlockIcon(
        GuiGraphicsExtractor graphics,
        Block block,
        Identifier blockId,
        int fallbackColor,
        float x,
        float y,
        float size,
        float alpha
    ) {
        Item item = block != Blocks.AIR ? block.asItem() : Items.AIR;
        ItemStack stack = item != Items.AIR ? new ItemStack(item) : ItemStack.EMPTY;
        drawItemStackIcon(graphics, stack, blockId, fallbackColor, x, y, size, alpha);
    }

    public static void drawItemStackIcon(
        GuiGraphicsExtractor graphics,
        ItemStack stack,
        Identifier resourceId,
        int fallbackColor,
        float x,
        float y,
        float size,
        float alpha
    ) {
        float a = Math.clamp(alpha, 0.0f, 1.0f);
        if (a <= 0.01f || size <= 0.5f) {
            return;
        }

        if (stack != null && !stack.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (pipRegistered && mc != null && mc.getItemModelResolver() != null) {
                Matrix3x2f pose = new Matrix3x2f(graphics.pose());
                ScreenRectangle scissor = graphics.scissorStack.peek();
                int ix0 = (int) Math.floor(x - 1.0f);
                int iy0 = (int) Math.floor(y - 1.0f);
                int iw = Math.max(1, (int) Math.ceil(x + size + 1.0f) - ix0);
                int ih = Math.max(1, (int) Math.ceil(y + size + 1.0f) - iy0);
                ScreenRectangle transformed = new ScreenRectangle(ix0, iy0, iw, ih).transformMaxBounds(pose);
                ScreenRectangle bounds = scissor != null ? scissor.intersection(transformed) : transformed;
                if (bounds == null) {
                    return;
                }

                TrackingItemStackRenderState itemState = new TrackingItemStackRenderState();
                mc.getItemModelResolver().updateForTopItem(
                    itemState, stack, ItemDisplayContext.GUI, mc.level, mc.player, 0
                );
                graphics.guiRenderState.addPicturesInPictureState(new NightItemPipState(
                    pose, itemState, x, y, size, a,
                    ix0, iy0, ix0 + iw, iy0 + ih,
                    scissor, bounds
                ));
                return;
            }

            if (a > 0.15f) {
                float scale = Math.max(0.1f, size / 16.0f);
                var pose = graphics.pose();
                pose.pushMatrix();
                pose.translate(x, y);
                pose.scale(scale, scale);
                graphics.item(stack, 0, 0);
                pose.popMatrix();
                return;
            }
        }

        int tintFill = NightColor.multiplyAlpha(fallbackColor | 0xFF000000, 0.28f * a);
        int tintRim = NightColor.multiplyAlpha(fallbackColor | 0xFF000000, 0.85f * a);
        float r = Math.max(2.5f, size * 0.26f);
        NightRender.drawRoundedRect(graphics, x, y, size, size, r, tintFill);
        NightRender.drawRoundedBorder(graphics, x, y, size, size, r, 0.9f, tintRim, tintRim);
        float inner = size * 0.68f;
        float pad = (size - inner) * 0.5f;
        NightRender.drawIcon(
            graphics,
            LucideIcon.CUBOID,
            x + pad,
            y + pad,
            inner,
            NightColor.argb(Math.round(235.0f * a), 255, 255, 255)
        );
    }

    private static GuiItemAtlas ensureAtlas(FeatureRenderDispatcher dispatcher, int guiScale) {
        Minecraft mc = Minecraft.getInstance();
        Object resMgr = mc != null ? mc.getResourceManager() : null;
        int desiredSlot = Math.clamp(Math.max(1, guiScale) * 32, 64, 160);

        if (sharedAtlas == null || sharedSlotSize != desiredSlot || resMgr != lastResourceManager) {
            if (sharedAtlas != null) {
                sharedAtlas.close();
            }
            int texSize = GuiItemAtlas.computeTextureSizeFor(desiredSlot, 96);
            sharedAtlas = new GuiItemAtlas(dispatcher, texSize, desiredSlot);
            sharedSlotSize = desiredSlot;
            lastResourceManager = resMgr;
            lastAtlasFrameId = currentFrameId;
        } else if (lastAtlasFrameId != currentFrameId) {
            sharedAtlas.endFrame();
            lastAtlasFrameId = currentFrameId;
        }
        return sharedAtlas;
    }

    public record NightItemPipState(
        Matrix3x2fc pose,
        TrackingItemStackRenderState itemState,
        float drawX,
        float drawY,
        float size,
        float alpha,
        int x0,
        int y0,
        int x1,
        int y1,
        ScreenRectangle scissorArea,
        ScreenRectangle bounds
    ) implements PictureInPictureRenderState {
        @Override
        public float scale() {
            return 16.0f;
        }
    }

    public static final class NightItemPipRenderer extends PictureInPictureRenderer<NightItemPipState> {
        @Override
        public Class<NightItemPipState> getRenderStateClass() {
            return NightItemPipState.class;
        }

        @Override
        protected String getTextureLabel() {
            return "nightlib_hires_item";
        }

        @Override
        protected void renderToTexture(NightItemPipState state, PoseStack poseStack, SubmitNodeCollector collector) {
        }

        @Override
        public void prepare(
            NightItemPipState state,
            GuiRenderState guiRenderState,
            FeatureRenderDispatcher dispatcher,
            int guiScale
        ) {
            GuiItemAtlas atlas = ensureAtlas(dispatcher, guiScale);
            GuiItemAtlas.SlotView slot = atlas.getOrUpdate(state.itemState());
            if (slot == null) {
                Object id = state.itemState().getModelIdentity();
                if (id != null && atlas.tryPrepareFor(Set.of(id))) {
                    slot = atlas.getOrUpdate(state.itemState());
                }
            }
            if (slot == null) {
                return;
            }

            float eps = 0.5f / Math.max(512.0f, (float) atlas.textureSize());
            float uSign = slot.u1() >= slot.u0() ? 1.0f : -1.0f;
            float vSign = slot.v1() >= slot.v0() ? 1.0f : -1.0f;
            float u0 = slot.u0() + eps * uSign;
            float u1 = slot.u1() - eps * uSign;
            float v0 = slot.v0() + eps * vSign;
            float v1 = slot.v1() - eps * vSign;

            Matrix3x2f itemPose = new Matrix3x2f(state.pose())
                .translate(state.drawX(), state.drawY())
                .scale(state.size() / 16.0f, state.size() / 16.0f);

            int a = Math.clamp(Math.round(state.alpha() * 255.0f), 1, 255);
            int premulColor = NightColor.argb(a, a, a, a);

            TextureSetup setup = TextureSetup.singleTexture(
                slot.textureView(),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
            );
            guiRenderState.addBlitToCurrentLayer(new BlitRenderState(
                RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA,
                setup,
                itemPose,
                0, 0, 16, 16,
                u0, u1, v0, v1,
                premulColor,
                state.scissorArea(),
                state.bounds()
            ));
        }
    }
}
