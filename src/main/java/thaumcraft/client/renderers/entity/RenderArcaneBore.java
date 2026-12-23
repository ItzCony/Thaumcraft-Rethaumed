package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelArcaneBore;
import thaumcraft.common.entities.construct.EntityArcaneBore;

/** Port of 1.12.2 RenderArcaneBore: with a beam out of its tip while it digs. */
public class RenderArcaneBore extends MobRenderer<EntityArcaneBore, ModelArcaneBore.State, ModelArcaneBore> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/arcanebore.png");
    private static final RenderType BEAM = RenderWisp.type("thaumcraft_bore_beam", "textures/misc/beam1.png");
    private static final float BEAM_LENGTH = 5.0F;
    private static final float BEAM_WIDTH = 0.15F;

    public RenderArcaneBore(EntityRendererProvider.Context context) {
        super(context, new ModelArcaneBore(), 0.5F);
    }

    @Override
    public ModelArcaneBore.State createRenderState() {
        return new ModelArcaneBore.State();
    }

    @Override
    public void extractRenderState(EntityArcaneBore bore, ModelArcaneBore.State state, float partialTicks) {
        super.extractRenderState(bore, state, partialTicks);
        state.bodyRot = 0.0F;
        state.yRot = Mth.rotLerp(partialTicks, bore.yHeadRotO, bore.yHeadRot);
        state.digging = bore.isDigging();
        state.eyeHeight = bore.getEyeHeight();
        state.beamTurn = bore.level().getGameTime() % 72L * 5L + 5.0F * partialTicks;
    }

    @Override
    protected @Nullable RenderType getRenderType(ModelArcaneBore.State state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        return isBodyVisible && !forceTransparent ? RenderTypes.entityTranslucent(TEXTURE) : super.getRenderType(state, isBodyVisible, forceTransparent, appearGlowing);
    }

    @Override
    public void submit(ModelArcaneBore.State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        if (!state.digging) {
            return;
        }
        Vec3 tip = new Vec3(0.5, 0.075, 0.0).zRot(state.xRot * Mth.DEG_TO_RAD).yRot(-(state.yRot + 90.0F) * Mth.DEG_TO_RAD).add(0.0, state.eyeHeight, 0.0);
        poseStack.pushPose();
        poseStack.translate(tip);
        poseStack.pushPose();
        poseStack.mulPose(camera.orientation);
        int frame = 96 + (int) state.ageInTicks % 32;
        collector.submitCustomGeometry(poseStack, RenderWisp.NODES,
                (pose, buffer) -> RenderWisp.cell(pose, buffer, 32, frame, 0.5F, ARGB.colorFromFloat(0.8F, 0.0F, 1.0F, 0.4F), 210));
        poseStack.popPose();
        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-180.0F - state.yRot));
        poseStack.mulPose(Axis.XP.rotationDegrees(-state.xRot));
        poseStack.mulPose(Axis.YP.rotationDegrees(state.beamTurn));
        float flow = state.ageInTicks * 0.2F - Mth.floor(state.ageInTicks * 0.1F);
        for (int i = 0; i < 3; i++) {
            poseStack.mulPose(Axis.YP.rotationDegrees(60.0F));
            float v = -1.0F + flow + i / 3.0F;
            collector.submitCustomGeometry(poseStack, BEAM, (pose, buffer) -> beam(pose, buffer, v));
        }
        poseStack.popPose();
    }

    /** Wide at the tip, and nothing at the end. */
    private static void beam(PoseStack.Pose pose, VertexConsumer buffer, float v) {
        int color = ARGB.colorFromFloat(0.4F, 0.0F, 1.0F, 0.4F);
        buffer.addVertex(pose, 0.0F, BEAM_LENGTH, 0.0F).setUv(1.0F, v + BEAM_LENGTH).setColor(color).setLight(200);
        buffer.addVertex(pose, -BEAM_WIDTH, 0.0F, 0.0F).setUv(1.0F, v).setColor(color).setLight(200);
        buffer.addVertex(pose, BEAM_WIDTH, 0.0F, 0.0F).setUv(0.0F, v).setColor(color).setLight(200);
        buffer.addVertex(pose, 0.0F, BEAM_LENGTH, 0.0F).setUv(0.0F, v + BEAM_LENGTH).setColor(color).setLight(200);
    }

    @Override
    public Identifier getTextureLocation(ModelArcaneBore.State state) {
        return TEXTURE;
    }
}
