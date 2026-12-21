package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.tiles.crafting.TileCrucible;

/**
 * Port of 1.12.2 TileCrucibleRenderer: draws the water surface at {@link TileCrucible#getFluidHeight()}, shifting
 * towards purple as vis builds up in it. 1.12's water texture was blue; the modern one is grey and biome-tinted,
 * so the 1.12 colour factors are applied on top of the biome water colour.
 */
public class TileCrucibleRenderer implements BlockEntityRenderer<TileCrucible, TileCrucibleRenderer.State> {
    /** Vanilla default (river/plains) water colour. */
    private static final int DEFAULT_WATER_COLOR = 0x3F76E4;
    private final TextureAtlasSprite water;

    public TileCrucibleRenderer(BlockEntityRendererProvider.Context context) {
        this.water = context.sprites().get(Sheets.BLOCKS_MAPPER.defaultNamespaceApply("water_still"));
    }

    public static class State extends BlockEntityRenderState {
        boolean hasWater;
        float height;
        int color;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileCrucible tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.hasWater = tile.getWater() > 0;
        if (!state.hasWater || tile.getLevel() == null) {
            return;
        }
        state.height = tile.getFluidHeight();
        float recolor = tile.aspects.visSize() / 500.0F;
        if (recolor > 0.0F) {
            recolor = 0.5F + recolor / 2.0F;
        }
        recolor = Math.min(recolor, 1.0F);
        int tint = tile.getLevel() instanceof BlockAndTintGetter tintGetter
                ? BiomeColors.getAverageWaterColor(tintGetter, tile.getBlockPos()) : DEFAULT_WATER_COLOR;
        int r = (int) ((tint >> 16 & 0xFF) * (1.0F - recolor / 3.0F));
        int g = (int) ((tint >> 8 & 0xFF) * (1.0F - recolor));
        int b = (int) ((tint & 0xFF) * (1.0F - recolor / 2.0F));
        state.color = 0xFF000000 | r << 16 | g << 8 | b;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.hasWater) {
            return;
        }
        float y = state.height;
        float u0 = this.water.getU0(), u1 = this.water.getU1(), v0 = this.water.getV0(), v1 = this.water.getV1();
        int light = state.lightCoords;
        int color = state.color;
        collector.submitCustomGeometry(poseStack, Sheets.translucentBlockSheet(), (pose, buffer) -> {
            // one upward-facing quad over the whole block; the crucible walls hide its edges
            buffer.addVertex(pose, 0.0F, y, 0.0F).setColor(color).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
            buffer.addVertex(pose, 0.0F, y, 1.0F).setColor(color).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
            buffer.addVertex(pose, 1.0F, y, 1.0F).setColor(color).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
            buffer.addVertex(pose, 1.0F, y, 0.0F).setColor(color).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
        });
    }
}
