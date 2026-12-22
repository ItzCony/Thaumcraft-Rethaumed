package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.common.blocks.devices.BlockHungryChest;
import thaumcraft.common.tiles.devices.TileHungryChest;

/** Port of 1.12.2 TileHungryChestRenderer, with the chest of 1.12, which the texture is made for. */
public class TileHungryChestRenderer implements BlockEntityRenderer<TileHungryChest, TileHungryChestRenderer.State> {
    private static final RenderType TYPE = RenderTypes.entityCutout(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/block/chesthungry.png"));

    private final ModelPart bottom;
    /** With the knob; turns around its own origin. */
    private final ModelPart lid;

    public static class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        float open;
    }

    public TileHungryChestRenderer(BlockEntityRendererProvider.Context context) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("bottom", CubeListBuilder.create().texOffs(0, 19).addBox(0.0F, 0.0F, 0.0F, 14.0F, 10.0F, 14.0F),
                PartPose.offset(1.0F, 6.0F, 1.0F));
        root.addOrReplaceChild("lid", CubeListBuilder.create().texOffs(0, 0).addBox(1.0F, -5.0F, -14.0F, 14.0F, 5.0F, 14.0F)
                .texOffs(0, 0).addBox(7.0F, -2.0F, -15.0F, 2.0F, 4.0F, 1.0F), PartPose.ZERO);
        ModelPart baked = LayerDefinition.create(mesh, 64, 64).bakeRoot();
        this.bottom = baked.getChild("bottom");
        this.lid = baked.getChild("lid");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileHungryChest tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.facing = tile.getBlockState().getValue(BlockHungryChest.FACING);
        float closed = 1.0F - tile.getOpenNess(partialTicks);
        state.open = 1.0F - closed * closed * closed;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 1.0F, 1.0F);
        poseStack.scale(1.0F, -1.0F, -1.0F);
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.facing.toYRot()));
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        this.part(this.bottom, state, poseStack, collector);
        poseStack.translate(0.0F, 7.0F / 16.0F, 15.0F / 16.0F);
        poseStack.mulPose(Axis.XP.rotation(-state.open * Mth.HALF_PI));
        this.part(this.lid, state, poseStack, collector);
        poseStack.popPose();
    }

    private void part(ModelPart part, State state, PoseStack poseStack, SubmitNodeCollector collector) {
        collector.submitModelPart(part, poseStack, TYPE, state.lightCoords, OverlayTexture.NO_OVERLAY, null, -1, state.breakProgress);
    }
}
