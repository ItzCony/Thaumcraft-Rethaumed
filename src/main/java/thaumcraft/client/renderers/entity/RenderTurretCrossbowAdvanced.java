package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.phys.Vec3;
import thaumcraft.Thaumcraft;
import thaumcraft.client.lib.ObjModel;
import thaumcraft.common.entities.construct.EntityTurretCrossbowAdvanced;

/** Port of 1.12.2 RenderTurretCrossbowAdvanced: the OBJ model, part by part. */
public class RenderTurretCrossbowAdvanced extends EntityRenderer<EntityTurretCrossbowAdvanced, RenderTurretCrossbowAdvanced.State> {
    private static final Identifier MODEL = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "models/obj/crossbow_advanced.obj");
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/crossbow_advanced.png");
    private static final int HURT = ARGB.colorFromFloat(1.0F, 1.0F, 0.5F, 0.5F);

    public static class State extends EntityRenderState {
        private float yaw;
        private float pitch;
        private float swing;
        private float load;
        private boolean inCart;
        private boolean hurt;
        /** Where being hurt throws it. */
        private Vec3 jiggle = Vec3.ZERO;
    }

    public RenderTurretCrossbowAdvanced(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityTurretCrossbowAdvanced turret, State state, float partialTicks) {
        super.extractRenderState(turret, state, partialTicks);
        state.yaw = Mth.rotLerp(partialTicks, turret.yHeadRotO, turret.yHeadRot);
        state.pitch = turret.getXRot(partialTicks);
        state.swing = wave(turret.getAttackAnim(partialTicks)) * 20.0F;
        state.load = wave(turret.getLoadProgress(partialTicks)) / 12.0F;
        state.inCart = turret.getVehicle() instanceof AbstractMinecart;
        state.hurt = turret.hurtTime > 0;
        state.jiggle = new Vec3(turret.getRandom().nextGaussian(), turret.getRandom().nextGaussian(), turret.getRandom().nextGaussian()).scale(turret.hurtTime / 500.0F);
    }

    private static float wave(float progress) {
        return Mth.sin(Mth.sqrt(progress) * Mth.TWO_PI);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        if (state.isInvisible) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.75F, 0.0F);
        poseStack.pushPose();
        if (state.inCart) {
            poseStack.scale(0.66F, 0.75F, 0.66F);
        }
        part(state, poseStack, collector, "legs", -1);
        poseStack.popPose();
        int color = state.hurt ? HURT : -1;
        poseStack.translate(state.jiggle);
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(state.pitch));
        for (String name : new String[] {"mech", "box", "shield", "brain"}) {
            part(state, poseStack, collector, name, color);
        }
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, state.load);
        part(state, poseStack, collector, "loader", color);
        poseStack.popPose();
        poseStack.translate(0.0F, 0.0F, 0.375F);
        for (int side = 1; side <= 2; side++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(side == 1 ? state.swing : -state.swing));
            part(state, poseStack, collector, "bow" + side, color);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private static void part(State state, PoseStack poseStack, SubmitNodeCollector collector, String name, int color) {
        ObjModel model = ObjModel.get(MODEL);
        int light = state.lightCoords;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TEXTURE), (pose, buffer) -> model.render(name, pose, buffer, light, OverlayTexture.NO_OVERLAY, color));
        if (state.appearsGlowing()) {
            int outline = state.outlineColor;
            collector.submitCustomGeometry(poseStack, RenderTypes.outline(TEXTURE), (pose, buffer) -> model.render(name, pose, buffer, light, OverlayTexture.NO_OVERLAY, outline));
        }
    }
}
