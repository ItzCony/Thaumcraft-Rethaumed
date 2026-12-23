package thaumcraft.client.renderers.entity;

import java.util.Arrays;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3f;
import thaumcraft.Thaumcraft;
import thaumcraft.client.fx.ParticleEngine;
import thaumcraft.client.lib.PolyCone;
import thaumcraft.common.entities.projectile.EntityGrapple;

/** Port of 1.12.2 RenderGrapple: the globe, its glow and the rope to the thrower. */
public class RenderGrapple extends EntityRenderer<EntityGrapple, RenderGrapple.State> {
    private static final RenderType GLOBE = RenderTypes.entityCutout(id("textures/entity/grappler.png"));
    private static final RenderType ROPE = RenderTypes.entityCutout(id("textures/misc/rope.png"));
    private static final RenderType GLOW = RenderType.create("thaumcraft_grapple", RenderSetup.builder(ParticleEngine.LIT_ADDITIVE)
            .withTexture("Sampler0", ParticleEngine.TEXTURE).useLightmap().createRenderSetup());
    private static final int GLOW_LIGHT = 220;
    private static final int GLOW_COLOR = ARGB.white(0.21F);
    private static final float CELL = 1.0F / 32.0F;
    private static final int SIDES = 4;
    private static final double RADIUS = 0.025;
    /** How much of its picture each piece of the rope takes. */
    private static final float SLICE = 2.0F;

    private final ModelPart model = RenderFocusMine.bake();

    public static class State extends EntityRenderState {
        float yRot;
        float xRot;
        int ticks;
        Vector3d[] rope = {};
        float ropeStart;
    }

    public RenderGrapple(EntityRendererProvider.Context context) {
        super(context);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, path);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityGrapple grapple, State state, float partialTicks) {
        super.extractRenderState(grapple, state, partialTicks);
        state.yRot = grapple.getYRot(partialTicks);
        state.xRot = grapple.getXRot(partialTicks);
        state.ticks = grapple.tickCount;
        LivingEntity thrower = grapple.getThrower();
        state.rope = new Vector3d[0];
        if (thrower != null) {
            extractRope(grapple, thrower, state, partialTicks);
        }
    }

    /** 1.12 calcPoints. */
    private static void extractRope(EntityGrapple grapple, LivingEntity thrower, State state, float partialTicks) {
        Vec3 end = thrower.getPosition(partialTicks);
        if (Minecraft.getInstance().options.getCameraType().isFirstPerson() && thrower == Minecraft.getInstance().getCameraEntity()) {
            float turn = (thrower.getYRot(partialTicks) - 0.5F) * Mth.DEG_TO_RAD;
            float side = grapple.getHand() == InteractionHand.MAIN_HAND ? 0.1F : -0.1F;
            Vec3 look = thrower.getLookAngle().scale(0.2);
            end = end.add(look.x - Mth.cos(turn) * side, look.y + thrower.getEyeHeight() / 2.6, look.z - Mth.sin(turn) * side);
        }
        end = end.add(0.0, thrower.getBbHeight() / 2.0F, 0.0).subtract(grapple.getPosition(partialTicks));
        float length = (float) (end.length() * 5.0);
        int steps = (int) length;
        Vector3d[] rope = new Vector3d[Math.max(steps - 2, 0) + 3];
        rope[0] = new Vector3d();
        for (int i = 1; i < steps - 1; i++) {
            float way = i * (length / steps);
            float swing = grapple.slack * (1.0F - i / (steps * 1.25F));
            rope[i] = new Vector3d(end.x / steps * i + Mth.sin(way / 10.0F) * swing, end.y / steps * i + Mth.sin(way / 8.0F) * swing,
                    end.z / steps * i + Mth.sin(way / 6.0F) * swing);
        }
        rope[rope.length - 2] = rope[rope.length - 1] = new Vector3d(end.x, end.y, end.z);
        state.rope = rope;
        state.ropeStart = length - rope.length;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(state.xRot));
        collector.submitModelPart(this.model, poseStack, GLOBE, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.mulPose(camera.orientation);
        float size = 0.5F * (1.2F + Mth.sin(state.ticks / 5.0F) * 0.2F);
        collector.submitCustomGeometry(poseStack, GLOW, (pose, buffer) -> {
            float u = (1 + state.ticks % 6) * CELL;
            float v = 7 * CELL;
            glow(pose, buffer, -size, -size, u, v + CELL);
            glow(pose, buffer, size, -size, u + CELL, v + CELL);
            glow(pose, buffer, size, size, u + CELL, v);
            glow(pose, buffer, -size, size, u, v);
        });
        poseStack.popPose();

        if (state.rope.length > 0) {
            collector.submitCustomGeometry(poseStack, ROPE, (pose, buffer) -> rope(state, pose, buffer));
        }
    }

    private static void glow(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float u, float v) {
        buffer.addVertex(pose, x, y, 0.0F).setUv(u, v).setColor(GLOW_COLOR).setLight(GLOW_LIGHT);
    }

    private static void rope(State state, PoseStack.Pose pose, VertexConsumer buffer) {
        double[] radii = new double[state.rope.length];
        Arrays.fill(radii, RADIUS);
        PolyCone.draw(state.rope, radii, SIDES, new Vector3f(), state.ropeStart, SLICE, (at, u, v, point) -> {
            Vector3d middle = state.rope[point];
            Vector3f normal = new Vector3f((float) (at.x - middle.x), (float) (at.y - middle.y), (float) (at.z - middle.z)).normalize();
            buffer.addVertex(pose, at.x, at.y, at.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords)
                    .setNormal(pose, normal.x, normal.y, normal.z);
        });
    }
}
