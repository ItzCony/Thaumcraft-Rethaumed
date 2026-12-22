package thaumcraft.client.renderers.tile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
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
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.common.tiles.devices.TileJarBrain;

/** Port of 1.12.2 TileJarRenderer.renderBrain and ModelBrain: the brain bobs in its brine and turns to the player. */
public class TileJarBrainRenderer implements BlockEntityRenderer<TileJarBrain, TileJarBrainRenderer.State> {
    private static final RenderType TYPE_BRAIN = RenderTypes.entityCutout(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/brain2.png"));
    private static final RenderType TYPE_BRINE = RenderTypes.entityTranslucent(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/jarbrine.png"));

    private final ModelPart brain;
    private final ModelPart brine;

    public static class State extends BlockEntityRenderState {
        float rotation;
        float bob;
    }

    public TileJarBrainRenderer(BlockEntityRendererProvider.Context context) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("shape1", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, 0.0F, 0.0F, 12.0F, 10.0F, 16.0F), PartPose.offset(-6.0F, 8.0F, -8.0F));
        mesh.getRoot().addOrReplaceChild("shape2", CubeListBuilder.create().texOffs(64, 0).addBox(0.0F, 0.0F, 0.0F, 8.0F, 3.0F, 7.0F), PartPose.offset(-4.0F, 18.0F, 0.0F));
        mesh.getRoot().addOrReplaceChild("shape3", CubeListBuilder.create().texOffs(0, 32).addBox(0.0F, 0.0F, 0.0F, 2.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(-1.0F, 18.0F, -2.0F, 0.4089647F, 0.0F, 0.0F));
        this.brain = LayerDefinition.create(mesh, 128, 64).bakeRoot();
        mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("brine", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -11.0F, -4.0F, 8.0F, 10.0F, 8.0F), PartPose.ZERO);
        this.brine = LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TileJarBrain tile, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
        state.rotation = tile.oldRotation + TileJarBrain.wrap(tile.rotation - tile.oldRotation) * partialTicks;
        state.bob = Mth.sin(Minecraft.getInstance().player.tickCount / 14.0F) * 0.03F + 0.03F;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.01F, 0.5F);
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
        poseStack.pushPose();
        poseStack.translate(0.0F, -0.8F + state.bob, 0.0F);
        poseStack.mulPose(Axis.YP.rotation(state.rotation));
        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
        poseStack.scale(0.4F, 0.4F, 0.4F);
        collector.submitModelPart(this.brain, poseStack, TYPE_BRAIN, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();
        collector.submitModelPart(this.brine, poseStack, TYPE_BRINE, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();
    }
}
