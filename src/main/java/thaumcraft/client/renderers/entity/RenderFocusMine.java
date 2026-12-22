package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import thaumcraft.Thaumcraft;
import thaumcraft.common.entities.projectile.EntityFocusMine;

/** Port of 1.12.2 RenderFocusMine and ModelGrappler: a small spiked ball that blinks red until it is ready. */
public class RenderFocusMine extends EntityRenderer<EntityFocusMine, RenderFocusMine.State> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/mine.png");
    private final ModelPart model = bake();

    public static class State extends EntityRenderState {
        float yRot;
        float xRot;
        float blink;
    }

    public RenderFocusMine(EntityRendererProvider.Context context) {
        super(context);
    }

    private static ModelPart bake() {
        MeshDefinition mesh = new MeshDefinition();
        CubeListBuilder prong = CubeListBuilder.create().texOffs(0, 10).addBox(-0.5F, -0.5F, -2.5F, 1.0F, 1.0F, 5.0F);
        mesh.getRoot().addOrReplaceChild("core", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("prong1", prong, PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("prong2", prong, PartPose.rotation(0.0F, Mth.HALF_PI, 0.0F));
        mesh.getRoot().addOrReplaceChild("prong3", prong, PartPose.rotation(Mth.HALF_PI, Mth.HALF_PI, 0.0F));
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityFocusMine mine, State state, float partialTicks) {
        super.extractRenderState(mine, state, partialTicks);
        state.yRot = mine.getYRot(partialTicks);
        state.xRot = mine.getXRot(partialTicks);
        state.blink = (mine.counter + partialTicks) % 8.0F / 8.0F;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(state.xRot));
        collector.submitModelPart(this.model, poseStack, RenderTypes.entityTranslucent(TEXTURE), LightCoordsUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, null, ARGB.colorFromFloat(1.0F, 1.0F, 1.0F - state.blink, 1.0F - state.blink), null);
        poseStack.popPose();
    }
}
