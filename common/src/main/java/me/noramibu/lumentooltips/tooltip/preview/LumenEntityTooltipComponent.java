package me.noramibu.lumentooltips.tooltip.preview;

import com.mojang.logging.LogUtils;
import java.util.Arrays;
import java.util.Optional;
import me.noramibu.lumentooltips.config.LumenConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;
import net.minecraft.client.renderer.entity.state.DisplayEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PaintingRenderState;
import net.minecraft.client.renderer.entity.state.TntRenderState;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Bucketable;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.level.block.Blocks;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class LumenEntityTooltipComponent implements TooltipComponent, ClientTooltipComponent {
    private static final int PADDING = 6;
    private static final int VERTICAL_GAP = 4;
    private static final float MAX_SCALE = 48.0F;
    private static final float MODEL_MARGIN = 0.9F;
    private static final float HORSE_MODEL_MARGIN = 0.7F;
    private static final float HORSE_CENTER_Y_OFFSET = 0.3F;
    private static final float ANIMATION_SPEED = 0.5F;
    private static final GuiPipeline END_GATEWAY =
            GuiPipeline.of(() -> RenderPipelines.endPortal(new RenderPipelines.EndPortalParameters(true, true)));

    private final Entity entity;
    private final boolean fromMobBucket;
    private final int displayYaw;
    private final int displayPitch;
    private final int width;
    private final int height;
    private final boolean reducedMotion;
    private boolean renderFailed;

    private LumenEntityTooltipComponent(ItemStack stack, Entity entity, LumenConfig.PreviewConfig config) {
        this.entity = entity;
        this.fromMobBucket = entity instanceof Bucketable && stack.getItem() instanceof MobBucketItem;
        this.displayYaw = config.displayYaw;
        this.displayPitch = config.displayPitch;
        this.width = LumenPreviewStyle.entityWidth(config);
        this.height = LumenPreviewStyle.entityHeight(config);
        this.reducedMotion = config.reducedMotion;
    }

    static Optional<TooltipComponent> create(ItemStack stack, Entity entity, LumenConfig.PreviewConfig config) {
        if (entity instanceof AreaEffectCloud cloud) {
            return config.areaEffectClouds
                    ? Optional.of(new LumenAreaEffectCloudTooltipComponent(cloud, config))
                    : Optional.empty();
        }
        return entity instanceof Display && !config.displayEntities || entity instanceof ItemFrame && !config.itemFrames
                ? Optional.empty()
                : Optional.of(new LumenEntityTooltipComponent(stack, entity, config));
    }

    @Override
    public int getHeight(Font font) {
        return this.height + VERTICAL_GAP * 2;
    }

    @Override
    public int getWidth(Font font) {
        return this.width;
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || this.renderFailed) {
            return;
        }
        int renderX = x + (width - this.width) / 2;
        int renderY = y + VERTICAL_GAP;
        if (drawEndPortal(graphics, renderX, renderY)) {
            return;
        }
        if (this.entity.isInvisible() && this.entity.isCustomNameVisible()) {
            drawVisibleName(font, graphics, renderX, renderY);
            return;
        }
        long gameTime = minecraft.level.getGameTime();
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float animation = this.reducedMotion ? 0.0F : animationTime(gameTime, partialTick);
        this.entity.tickCount = (int) animation;
        EntityRenderState state;
        try {
            state = minecraft
                    .getEntityRenderDispatcher()
                    .getRenderer(this.entity)
                    .createRenderState(this.entity, animation - this.entity.tickCount);
        } catch (RuntimeException exception) {
            this.renderFailed = true;
            LogUtils.getLogger().warn("[Lumen Tooltips] Entity preview failed", exception);
            return;
        }

        state.lightCoords = 15728880;
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof TntRenderState tntState && this.entity instanceof PrimedTnt tnt) {
            tntState.fuseRemainingInTicks = loopingFuse(tnt.getFuse(), gameTime, partialTick);
        }
        float scale;
        float centerY;
        if (state instanceof LivingEntityRenderState livingState) {
            livingState.isInWater |= this.fromMobBucket;
            livingState.bodyRot = animation * 3.0F % 360.0F;
            livingState.yRot = 0.0F;
            livingState.xRot = 0.0F;
            livingState.boundingBoxWidth /= livingState.scale;
            livingState.boundingBoxHeight /= livingState.scale;
            livingState.scale = 1.0F;
            boolean horse = this.entity instanceof AbstractHorse;
            scale = scaleFor(
                    livingState.boundingBoxWidth,
                    livingState.boundingBoxHeight,
                    horse ? HORSE_MODEL_MARGIN : MODEL_MARGIN);
            centerY = livingState.boundingBoxHeight / 2.0F + (horse ? HORSE_CENTER_Y_OFFSET : 0.0625F);
        } else if (state instanceof DisplayEntityRenderState displayState) {
            fixDisplayOrientation(displayState, this.displayYaw, this.displayPitch);
            scale = this.entity instanceof Display.TextDisplay ? 24.0F : 36.0F;
            centerY = this.entity instanceof Display.TextDisplay ? 0.0F : 0.5F;
        } else if (state instanceof PaintingRenderState paintingState && paintingState.variant != null) {
            paintingState.direction = Direction.NORTH;
            Arrays.fill(paintingState.lightCoordsPerBlock, 15728880);
            scale = scaleFor(paintingState.variant.width(), paintingState.variant.height());
            centerY = 0.0F;
        } else if (state instanceof ItemFrameRenderState itemFrameState) {
            itemFrameState.direction = Direction.NORTH;
            scale = scaleFor(state.boundingBoxWidth, state.boundingBoxHeight);
            centerY = 0.25F;
        } else {
            scale = scaleFor(state.boundingBoxWidth, state.boundingBoxHeight);
            centerY = state.boundingBoxHeight / 2.0F;
        }
        graphics.entity(
                state,
                scale,
                new Vector3f(0.0F, centerY, 0.0F),
                new Quaternionf().rotateZ((float) Math.PI),
                null,
                renderX,
                renderY,
                renderX + this.width,
                renderY + this.height);
    }

    private boolean drawEndPortal(GuiGraphicsExtractor graphics, int x, int y) {
        if (!(this.entity instanceof FallingBlockEntity fallingBlock)) {
            return false;
        }
        var block = fallingBlock.getBlockState().getBlock();
        if (block != Blocks.END_PORTAL && block != Blocks.END_GATEWAY) {
            return false;
        }
        var textures = Minecraft.getInstance().getTextureManager();
        var sky = textures.getTexture(AbstractEndPortalRenderer.END_SKY_LOCATION);
        var portal = textures.getTexture(AbstractEndPortalRenderer.END_PORTAL_LOCATION);
        int inset = PADDING;
        graphics.fill(
                block == Blocks.END_GATEWAY ? END_GATEWAY : GuiPipeline.END_PORTAL,
                TextureSetup.doubleTexture(sky.textureView(), sky.sampler(), portal.textureView(), portal.sampler()),
                x + inset,
                y + inset,
                x + this.width - inset,
                y + this.height - inset);
        return true;
    }

    private void drawVisibleName(Font font, GuiGraphicsExtractor graphics, int x, int y) {
        var name = this.entity.getCustomName();
        if (name == null) {
            return;
        }
        var lines = font.split(name, this.width - PADDING * 2);
        int count = Math.min(lines.size(), (this.height - PADDING * 2) / font.lineHeight);
        int lineY = y + (this.height - count * font.lineHeight) / 2;
        for (int index = 0; index < count; index++) {
            graphics.centeredText(font, lines.get(index), x + this.width / 2, lineY, 0xFFFFFFFF);
            lineY += font.lineHeight;
        }
    }

    private static float animationTime(long gameTime, float partialTick) {
        return ((gameTime % 1_000_000L) + partialTick) * ANIMATION_SPEED;
    }

    private static float loopingFuse(int fuse, long gameTime, float partialTick) {
        int duration = Math.max(1, fuse);
        return duration - ((gameTime % duration) + partialTick) % duration;
    }

    private static void fixDisplayOrientation(DisplayEntityRenderState state, float yaw, float pitch) {
        Display.RenderState renderState = state.renderState;
        if (renderState == null) {
            return;
        }
        state.renderState = new Display.RenderState(
                renderState.transformation(),
                Display.BillboardConstraints.FIXED,
                renderState.brightnessOverride(),
                renderState.shadowRadius(),
                renderState.shadowStrength(),
                renderState.glowColorOverride());
        state.entityYRot = yaw;
        state.entityXRot = pitch;
    }

    private float scaleFor(float width, float height) {
        return scaleFor(width, height, MODEL_MARGIN);
    }

    private float scaleFor(float width, float height, float margin) {
        return margin
                * Math.min(
                        MAX_SCALE, Math.min((this.width - PADDING * 2) / width, (this.height - PADDING * 2) / height));
    }
}
