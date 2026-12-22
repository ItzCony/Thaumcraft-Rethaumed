package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.tiles.TileSingleItem;

/** Port of 1.12.2 TilePedestalRenderer and TileRechargePedestalRenderer: the item turns above the pedestal like a dropped one. */
public class TilePedestalRenderer implements BlockEntityRenderer<TileSingleItem, TilePedestalRenderer.State> {
    private final ItemModelResolver itemModels;
    private final float scale;

    public TilePedestalRenderer(BlockEntityRendererProvider.Context context, float scale) {
        this.scale = scale;
        this.itemModels = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        float angle;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileSingleItem tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        this.itemModels.updateForTopItem(state.item, tile.getTheItem(), ItemDisplayContext.GROUND, tile.getLevel(), null, 0);
        state.angle = tile.getLevel() == null ? 0.0F : tile.getLevel().getGameTime() % 360 + partialTicks;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.75F, 0.5F);
        poseStack.scale(this.scale, this.scale, this.scale);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.angle));
        // as ItemEntityRenderer, without the bobbing
        poseStack.translate(0.0F, 0.1F + 0.0625F - (float) state.item.getModelBoundingBox().minY, 0.0F);
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(TileSingleItem tile) {
        return new AABB(tile.getBlockPos()).expandTowards(0.0, 1.0, 0.0);
    }
}
