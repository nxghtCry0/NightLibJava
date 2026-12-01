// src/main/java/dev/nightlib/render/BlockIconRenderer.java
package dev.nightlib.render;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.nightlib.asset.LucideIcon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.BlitRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.CachedOrthoProjectionMatrixBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix3x2f;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class BlockIconRenderer {
    private static volatile boolean pipRegistered = false;
    private static long currentFrameId = 1L;
    private static NightItemAtlas sharedAtlas;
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
        GuiGraphics graphics,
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
        GuiGraphics graphics,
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
        GuiGraphics graphics,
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
                graphics.guiRenderState.submitPicturesInPictureState(new NightItemPipState(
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
                graphics.renderItem(stack, 0, 0);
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

    private static NightItemAtlas ensureAtlas(int guiScale) {
        Minecraft mc = Minecraft.getInstance();
        Object resMgr = mc != null ? mc.getResourceManager() : null;
        int desiredSlot = Math.clamp(Math.max(1, guiScale) * 32, 64, 160);

        if (sharedAtlas == null || sharedSlotSize != desiredSlot || resMgr != lastResourceManager) {
            if (sharedAtlas != null) {
                sharedAtlas.close();
            }
            sharedAtlas = new NightItemAtlas(desiredSlot);
            sharedSlotSize = desiredSlot;
            lastResourceManager = resMgr;
        }
        return sharedAtlas;
    }

    private static final class SlotEntry {
        final int sx;
        final int sy;
        final float u0;
        final float u1;
        final float v0;
        final float v1;
        long lastRenderedFrame = -1L;

        SlotEntry(int sx, int sy, float u0, float u1, float v0, float v1) {
            this.sx = sx;
            this.sy = sy;
            this.u0 = u0;
            this.u1 = u1;
            this.v0 = v0;
            this.v1 = v1;
        }
    }

    private static final class NightItemAtlas implements AutoCloseable {
        private final int slotSize;
        private final int gridCols;
        private final int texSize;
        private final GpuTexture colorTex;
        private final GpuTextureView colorView;
        private final GpuTexture depthTex;
        private final GpuTextureView depthView;
        private final CachedOrthoProjectionMatrixBuffer orthoProj;
        private final Map<Object, SlotEntry> slots = new HashMap<>(128);
        private final SlotEntry scratchSlot;
        private int nextSlotIndex = 1;

        NightItemAtlas(int slotSize) {
            this.slotSize = slotSize;
            GpuDevice device = RenderSystem.getDevice();
            int maxTex = Math.max(slotSize * 2, device.getMaxTextureSize());
            this.gridCols = Math.clamp(maxTex / slotSize, 2, 10);
            this.texSize = this.gridCols * slotSize;

            this.colorTex = device.createTexture(
                "NightLib item atlas",
                GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT,
                TextureFormat.RGBA8,
                this.texSize,
                this.texSize,
                1,
                1
            );
            this.colorView = device.createTextureView(this.colorTex);
            this.depthTex = device.createTexture(
                "NightLib item atlas depth",
                GpuTexture.USAGE_RENDER_ATTACHMENT,
                TextureFormat.DEPTH32,
                this.texSize,
                this.texSize,
                1,
                1
            );
            this.depthView = device.createTextureView(this.depthTex);
            device.createCommandEncoder().clearColorAndDepthTextures(this.colorTex, 0, this.depthTex, 1.0);

            this.orthoProj = new CachedOrthoProjectionMatrixBuffer("nightlib_item_atlas", -1000.0f, 1000.0f, true);
            this.scratchSlot = buildSlot(0);
        }

        private SlotEntry buildSlot(int idx) {
            int col = idx % gridCols;
            int row = idx / gridCols;
            int sx = col * slotSize;
            int sy = row * slotSize;
            float u0 = (float) sx / (float) texSize;
            float u1 = (float) (sx + slotSize) / (float) texSize;
            float v0 = (float) (texSize - sy) / (float) texSize;
            float v1 = (float) (texSize - sy - slotSize) / (float) texSize;
            return new SlotEntry(sx, sy, u0, u1, v0, v1);
        }

        int textureSize() {
            return texSize;
        }

        GpuTextureView textureView() {
            return colorView;
        }

        SlotEntry getOrUpdate(TrackingItemStackRenderState itemState, MultiBufferSource.BufferSource bufferSource, long frameId) {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.gameRenderer == null) {
                return null;
            }
            Object identity = itemState.getModelIdentity();
            SlotEntry slot;
            boolean clearSlotFirst = false;

            if (identity == null) {
                slot = scratchSlot;
                clearSlotFirst = true;
            } else {
                slot = slots.get(identity);
                if (slot != null) {
                    if (!itemState.isAnimated() || slot.lastRenderedFrame == frameId) {
                        return slot;
                    }
                    clearSlotFirst = true;
                } else {
                    int capacity = gridCols * gridCols;
                    if (nextSlotIndex >= capacity) {
                        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(colorTex, 0, depthTex, 1.0);
                        slots.clear();
                        nextSlotIndex = 1;
                    }
                    slot = buildSlot(nextSlotIndex++);
                    slots.put(identity, slot);
                }
            }

            int glScissorY = texSize - slot.sy - slotSize;
            if (clearSlotFirst) {
                RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(
                    colorTex, 0, depthTex, 1.0, slot.sx, glScissorY, slotSize, slotSize
                );
            }

            GpuTextureView prevColor = RenderSystem.outputColorTextureOverride;
            GpuTextureView prevDepth = RenderSystem.outputDepthTextureOverride;
            RenderSystem.outputColorTextureOverride = colorView;
            RenderSystem.outputDepthTextureOverride = depthView;
            try {
                RenderSystem.setProjectionMatrix(orthoProj.getBuffer((float) texSize, (float) texSize), ProjectionType.ORTHOGRAPHIC);
                mc.gameRenderer.getLighting().setupFor(
                    itemState.usesBlockLight() ? Lighting.Entry.ITEMS_3D : Lighting.Entry.ITEMS_FLAT
                );
                RenderSystem.enableScissorForRenderTypeDraws(slot.sx, glScissorY, slotSize, slotSize);
                try {
                    PoseStack poseStack = new PoseStack();
                    poseStack.translate(slot.sx + slotSize * 0.5f, slot.sy + slotSize * 0.5f, 0.0f);
                    poseStack.scale((float) slotSize, (float) -slotSize, (float) slotSize);

                    FeatureRenderDispatcher dispatcher = mc.gameRenderer.getFeatureRenderDispatcher();
                    itemState.submit(poseStack, dispatcher.getSubmitNodeStorage(), 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
                    dispatcher.renderAllFeatures();
                    bufferSource.endBatch();
                } finally {
                    RenderSystem.disableScissorForRenderTypeDraws();
                }
            } finally {
                RenderSystem.outputColorTextureOverride = prevColor;
                RenderSystem.outputDepthTextureOverride = prevDepth;
            }

            slot.lastRenderedFrame = frameId;
            return slot;
        }

        @Override
        public void close() {
            colorView.close();
            colorTex.close();
            depthView.close();
            depthTex.close();
            orthoProj.close();
            slots.clear();
        }
    }

    public record NightItemPipState(
        Matrix3x2f pose,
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
        public NightItemPipRenderer(MultiBufferSource.BufferSource bufferSource) {
            super(bufferSource);
        }

        @Override
        public Class<NightItemPipState> getRenderStateClass() {
            return NightItemPipState.class;
        }

        @Override
        protected String getTextureLabel() {
            return "nightlib_hires_item";
        }

        @Override
        protected void renderToTexture(NightItemPipState state, PoseStack poseStack) {
        }

        @Override
        public void prepare(
            NightItemPipState state,
            GuiRenderState guiRenderState,
            int guiScale
        ) {
            NightItemAtlas atlas = ensureAtlas(guiScale);
            SlotEntry slot = atlas.getOrUpdate(state.itemState(), this.bufferSource, currentFrameId);
            if (slot == null) {
                return;
            }

            float eps = 0.5f / Math.max(512.0f, (float) atlas.textureSize());
            float uSign = slot.u1 >= slot.u0 ? 1.0f : -1.0f;
            float vSign = slot.v1 >= slot.v0 ? 1.0f : -1.0f;
            float u0 = slot.u0 + eps * uSign;
            float u1 = slot.u1 - eps * uSign;
            float v0 = slot.v0 + eps * vSign;
            float v1 = slot.v1 - eps * vSign;

            Matrix3x2f itemPose = new Matrix3x2f(state.pose())
                .translate(state.drawX(), state.drawY())
                .scale(state.size() / 16.0f, state.size() / 16.0f);

            int a = Math.clamp(Math.round(state.alpha() * 255.0f), 1, 255);
            int premulColor = NightColor.argb(a, a, a, a);

            TextureSetup setup = TextureSetup.singleTexture(
                atlas.textureView(),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
            );
            guiRenderState.submitBlitToCurrentLayer(new BlitRenderState(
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
