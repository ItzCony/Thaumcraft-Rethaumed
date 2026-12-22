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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.common.blocks.devices.BlockBellows;
import thaumcraft.common.tiles.devices.TileBellows;
import thaumcraft.common.tiles.essentia.TileTubeBuffer;

/** Port of 1.12.2 TileBellowsRenderer and ModelBellows: the planks move with the bag; a nozzle reaches into a buffer. */
public class TileBellowsRenderer implements BlockEntityRenderer<TileBellows, TileBellowsRenderer.State> {
    private static final RenderType TYPE = RenderTypes.entityCutout(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/block/bellows.png"));

    private final ModelPart bottomPlank;
    private final ModelPart topPlank;
    private final ModelPart bag;
    /** The middle plank and the nozzle. */
    private final ModelPart body;
    private final NozzleModel nozzle = new NozzleModel();

    public static class State extends BlockEntityRenderState {
        Direction facing = Direction.WEST;
        float inflation;
        boolean extension;
    }

    public TileBellowsRenderer(BlockEntityRendererProvider.Context context) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("bottom", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, 0.0F, -6.0F, 12.0F, 2.0F, 12.0F), PartPose.offset(0.0F, 22.0F, 0.0F));
        root.addOrReplaceChild("top", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, 0.0F, -6.0F, 12.0F, 2.0F, 12.0F), PartPose.offset(0.0F, 8.0F, 0.0F));
        root.addOrReplaceChild("bag", CubeListBuilder.create().texOffs(48, 0).addBox(-10.0F, -12.03333F, -10.0F, 20.0F, 24.0F, 20.0F), PartPose.offset(0.0F, 0.5F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        body.addOrReplaceChild("middle", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -1.0F, -6.0F, 12.0F, 2.0F, 12.0F), PartPose.offset(0.0F, 16.0F, 0.0F));
        body.addOrReplaceChild("nozzle", CubeListBuilder.create().texOffs(0, 36).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 2.0F), PartPose.offset(0.0F, 16.0F, 6.0F));
        ModelPart baked = LayerDefinition.create(mesh, 128, 128).bakeRoot();
        this.bottomPlank = baked.getChild("bottom");
        this.topPlank = baked.getChild("top");
        this.bag = baked.getChild("bag");
        this.body = baked.getChild("body");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileBellows tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.facing = tile.getBlockState().getValue(BlockBellows.FACING);
        state.inflation = tile.inflation;
        state.extension = tile.getLevel() != null
                && tile.getLevel().getBlockEntity(tile.getBlockPos().relative(state.facing)) instanceof TileTubeBuffer;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.extension) {
            poseStack.pushPose();
            poseStack.translate(state.facing.getStepX(), state.facing.getStepY(), state.facing.getStepZ());
            this.nozzle.submit(poseStack, collector, state.facing.getOpposite(), state.lightCoords);
            poseStack.popPose();
        }

        float spread = 0.125F + state.inflation * 0.875F;
        poseStack.pushPose();
        poseStack.translate(0.5F, -0.5F, 0.5F);
        switch (state.facing) {
            case DOWN -> {
                poseStack.translate(0.0F, 1.0F, -1.0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            }
            case UP -> {
                poseStack.translate(0.0F, 1.0F, 1.0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(270.0F));
            }
            case NORTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(270.0F));
            case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            case SOUTH -> {}
        }

        poseStack.pushPose();
        poseStack.translate(0.0F, 1.0F, 0.0F);
        poseStack.scale(0.5F, (state.inflation + 0.1F) / 2.0F, 0.5F);
        this.part(this.bag, state, poseStack, collector);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.translate(0.0F, -spread / 2.0F + 0.5F, 0.0F);
        this.part(this.topPlank, state, poseStack, collector);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.translate(0.0F, spread / 2.0F - 0.5F, 0.0F);
        this.part(this.bottomPlank, state, poseStack, collector);
        poseStack.popPose();
        this.part(this.body, state, poseStack, collector);
        poseStack.popPose();
    }

    private void part(ModelPart part, State state, PoseStack poseStack, SubmitNodeCollector collector) {
        collector.submitModelPart(part, poseStack, TYPE, state.lightCoords, OverlayTexture.NO_OVERLAY, null, -1, state.breakProgress);
    }

    @Override
    public AABB getRenderBoundingBox(TileBellows tile) {
        return new AABB(tile.getBlockPos()).inflate(0.3);
    }
}
