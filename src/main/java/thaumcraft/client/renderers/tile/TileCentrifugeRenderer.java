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
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.common.tiles.essentia.TileCentrifuge;

/** Port of 1.12.2 TileCentrifugeRenderer and ModelCentrifuge. */
public class TileCentrifugeRenderer implements BlockEntityRenderer<TileCentrifuge, TileCentrifugeRenderer.State> {
    private static final RenderType TYPE = RenderTypes.entityCutout(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/centrifuge.png"));

    private final ModelPart boxes;
    private final ModelPart spinner;

    public static class State extends BlockEntityRenderState {
        float rotation;
    }

    public TileCentrifugeRenderer(BlockEntityRendererProvider.Context context) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("boxes", CubeListBuilder.create()
                .texOffs(20, 16).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 4.0F, 8.0F)
                .texOffs(20, 16).addBox(-4.0F, 4.0F, -4.0F, 8.0F, 4.0F, 8.0F), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("spinner", CubeListBuilder.create()
                .texOffs(16, 0).addBox(-4.0F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F)
                .texOffs(0, 16).addBox(4.0F, -3.0F, -2.0F, 4.0F, 6.0F, 4.0F)
                .texOffs(0, 16).addBox(-8.0F, -3.0F, -2.0F, 4.0F, 6.0F, 4.0F)
                .texOffs(0, 0).addBox(-1.5F, -4.0F, -1.5F, 3.0F, 8.0F, 3.0F), PartPose.ZERO);
        ModelPart root = LayerDefinition.create(mesh, 64, 32).bakeRoot();
        this.boxes = root.getChild("boxes");
        this.spinner = root.getChild("spinner");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileCentrifuge tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.rotation = tile.rotation;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        collector.submitModelPart(this.boxes, poseStack, TYPE, state.lightCoords, OverlayTexture.NO_OVERLAY, null, -1, state.breakProgress);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.rotation));
        collector.submitModelPart(this.spinner, poseStack, TYPE, state.lightCoords, OverlayTexture.NO_OVERLAY, null, -1, state.breakProgress);
        poseStack.popPose();
    }
}
