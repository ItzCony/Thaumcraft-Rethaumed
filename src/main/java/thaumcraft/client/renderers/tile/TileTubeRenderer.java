package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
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
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.tiles.essentia.TileTube;
import thaumcraft.common.tiles.essentia.TileTubeBuffer;
import thaumcraft.common.tiles.essentia.TileTubeOneway;
import thaumcraft.common.tiles.essentia.TileTubeValve;

/**
 * Port of 1.12.2 TileTubeOnewayRenderer, TileTubeValveRenderer, TileTubeBufferRenderer and ModelTubeValve:
 * the arrow of a one-way tube, the handle of a valve and the chokes of a buffer.
 */
public class TileTubeRenderer<T extends TileTube> implements BlockEntityRenderer<T, TileTubeRenderer.State> {
    private static final RenderType TYPE = RenderTypes.entityCutout(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/valve.png"));
    private static final int ONEWAY_COLOR = ARGB.colorFromFloat(1.0F, 0.45F, 0.5F, 1.0F);
    private static final int WEAK_COLOR = ARGB.colorFromFloat(1.0F, 0.3F, 0.3F, 1.0F);
    private static final int CLOSED_COLOR = ARGB.colorFromFloat(1.0F, 1.0F, 0.3F, 0.3F);

    private final ModelPart rod;
    private final ModelPart ring;

    public static class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        boolean oneway;
        boolean valve;
        float rotation;
        /** Chokes of a buffer by side, 0 where nothing is drawn. */
        final int[] chokes = new int[6];
    }

    public TileTubeRenderer(BlockEntityRendererProvider.Context context) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("rod", CubeListBuilder.create().texOffs(0, 10).addBox(-1.0F, 2.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("ring", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, 4.0F, -2.0F, 4.0F, 1.0F, 4.0F), PartPose.ZERO);
        ModelPart root = LayerDefinition.create(mesh, 64, 32).bakeRoot();
        this.rod = root.getChild("rod");
        this.ring = root.getChild("ring");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.facing = tile.facing;
        state.oneway = tile instanceof TileTubeOneway
                && IEssentiaTransport.connectable(tile.getLevel(), tile.getBlockPos(), tile.facing.getOpposite()) != null;
        state.valve = tile instanceof TileTubeValve;
        state.rotation = tile instanceof TileTubeValve valve ? valve.rotation : 0.0F;
        for (Direction dir : Direction.values()) {
            int i = dir.ordinal();
            state.chokes[i] = tile instanceof TileTubeBuffer buffer && buffer.openSides[i]
                    && IEssentiaTransport.connectable(tile.getLevel(), tile.getBlockPos(), dir) != null ? buffer.chokedSides[i] : 0;
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.oneway) {
            poseStack.pushPose();
            this.face(poseStack, state.facing);
            poseStack.scale(2.0F, 2.0F, 2.0F);
            poseStack.translate(0.0F, -0.32F, 0.0F);
            this.part(this.rod, ONEWAY_COLOR, state, poseStack, collector);
            poseStack.popPose();
        }
        if (state.valve) {
            poseStack.pushPose();
            this.face(poseStack, state.facing);
            poseStack.mulPose(Axis.YP.rotationDegrees(-state.rotation * 1.5F));
            poseStack.translate(0.0F, -0.03F - state.rotation / 360.0F * 0.09F, 0.0F);
            this.part(this.ring, -1, state, poseStack, collector);
            poseStack.scale(0.75F, 1.0F, 0.75F);
            this.part(this.rod, -1, state, poseStack, collector);
            poseStack.popPose();
        }
        for (Direction dir : Direction.values()) {
            int choke = state.chokes[dir.ordinal()];
            if (choke != 0) {
                poseStack.pushPose();
                this.face(poseStack, dir.getOpposite());
                poseStack.scale(2.0F, 1.0F, 2.0F);
                poseStack.translate(0.0F, -0.5F, 0.0F);
                this.part(this.rod, choke == 2 ? CLOSED_COLOR : WEAK_COLOR, state, poseStack, collector);
                poseStack.popPose();
            }
        }
    }

    /** From the middle of the block, turns the Y axis of the model towards {@code dir}. */
    private void face(PoseStack poseStack, Direction dir) {
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(dir.getAxis().isHorizontal() ? Axis.YP.rotationDegrees(90.0F) : Axis.XP.rotationDegrees(dir == Direction.UP ? 0.0F : 180.0F));
        poseStack.mulPose(Axis.of(new Vector3f(dir.getStepX(), dir.getStepY(), dir.getStepZ())).rotationDegrees(90.0F));
    }

    private void part(ModelPart part, int color, State state, PoseStack poseStack, SubmitNodeCollector collector) {
        collector.submitModelPart(part, poseStack, TYPE, state.lightCoords, OverlayTexture.NO_OVERLAY, null, color, null);
    }
}
