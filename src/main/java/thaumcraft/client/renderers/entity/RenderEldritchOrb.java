package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Random;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import thaumcraft.client.fx.ParticleEngine;
import thaumcraft.common.entities.projectile.EntityEldritchOrb;

/** Port of 1.12.2 RenderEldritchOrb: a dark wisp with rays that turn. */
public class RenderEldritchOrb extends EntityRenderer<EntityEldritchOrb, RenderEldritchOrb.State> {
    private static final RenderType WISP = ParticleEngine.litTranslucent("thaumcraft_eldritch_orb", "textures/misc/particles.png");
    private static final int RAYS = 12;
    /** sic: 1.12 meant 64 of 255, but wrote it where 1 is the most, and only the lowest byte was left. */
    private static final int TIP = ARGB.color(1, 192, 192, 192);

    public static class State extends EntityRenderState {
        int ticks;
    }

    public RenderEldritchOrb(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityEldritchOrb orb, State state, float partialTicks) {
        super.extractRenderState(orb, state, partialTicks);
        state.ticks = orb.tickCount;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        collector.submitCustomGeometry(poseStack, RenderTypes.dragonRays(), (pose, buffer) -> rays(pose, buffer, state.ticks));
        poseStack.pushPose();
        poseStack.mulPose(camera.orientation);
        collector.submitCustomGeometry(poseStack, WISP, (pose, buffer) -> {
            float u = state.ticks % 13 / 64.0F;
            float v = 3.0F / 64.0F;
            float cell = 1.0F / 64.0F;
            buffer.addVertex(pose, -0.375F, -0.375F, 0.0F).setUv(u, v + cell).setColor(-1).setLight(state.lightCoords);
            buffer.addVertex(pose, 0.375F, -0.375F, 0.0F).setUv(u + cell, v + cell).setColor(-1).setLight(state.lightCoords);
            buffer.addVertex(pose, 0.375F, 0.375F, 0.0F).setUv(u + cell, v).setColor(-1).setLight(state.lightCoords);
            buffer.addVertex(pose, -0.375F, 0.375F, 0.0F).setUv(u, v).setColor(-1).setLight(state.lightCoords);
        });
        poseStack.popPose();
    }

    private static void rays(PoseStack.Pose pose, VertexConsumer buffer, int ticks) {
        Random random = new Random(187L);
        float grown = Math.min(ticks, 10) / 10.0F / 30.0F;
        for (int i = 0; i < RAYS; i++) {
            pose.rotate(new Quaternionf().rotationXYZ(turn(random), turn(random), turn(random)).rotateXYZ(turn(random), turn(random), turn(random) + ticks / 80.0F * Mth.TWO_PI));
            float length = (random.nextFloat() * 20.0F + 5.0F) * grown;
            float width = (random.nextFloat() * 2.0F + 1.0F) * grown;
            float side = 0.866F * width;
            float back = -0.5F * width;
            ray(pose, buffer, length, -side, back, side, back);
            ray(pose, buffer, length, side, back, 0.0F, width);
            ray(pose, buffer, length, 0.0F, width, -side, back);
        }
    }

    private static float turn(Random random) {
        return random.nextFloat() * Mth.TWO_PI;
    }

    private static void ray(PoseStack.Pose pose, VertexConsumer buffer, float length, float x1, float z1, float x2, float z2) {
        buffer.addVertex(pose, 0.0F, 0.0F, 0.0F).setColor(-1);
        buffer.addVertex(pose, x1, length, z1).setColor(TIP);
        buffer.addVertex(pose, x2, length, z2).setColor(TIP);
    }
}
