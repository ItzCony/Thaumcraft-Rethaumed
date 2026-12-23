package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.client.fx.ParticleEngine;
import thaumcraft.common.entities.monster.EntityWisp;

/** Port of 1.12.2 RenderWisp: a spark in a halo, in a node of its colour. */
public class RenderWisp extends EntityRenderer<EntityWisp, RenderWisp.State> {
    public static final RenderType PARTICLES = type("thaumcraft_wisp", "textures/misc/particles.png");
    static final RenderType NODES = type("thaumcraft_wisp_node", "textures/misc/auranodes.png");
    static final int LIGHT = 220;

    public static class State extends EntityRenderState {
        boolean alive;
        int color;
        int frame;
    }

    public RenderWisp(EntityRendererProvider.Context context) {
        super(context);
    }

    static RenderType type(String name, String texture) {
        return RenderType.create(name, RenderSetup.builder(ParticleEngine.LIT_ADDITIVE)
                .withTexture("Sampler0", Identifier.fromNamespaceAndPath(Thaumcraft.MODID, texture)).useLightmap().createRenderSetup());
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityWisp wisp, State state, float partialTicks) {
        super.extractRenderState(wisp, state, partialTicks);
        Aspect aspect = wisp.getAspect();
        state.alive = wisp.getHealth() > 0.0F;
        state.color = aspect == null ? 0 : aspect.getColor();
        state.frame = wisp.tickCount % 16;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        if (!state.alive) {
            return;
        }
        poseStack.pushPose();
        poseStack.mulPose(camera.orientation);
        collector.submitCustomGeometry(poseStack, PARTICLES, (pose, buffer) -> {
            cell(pose, buffer, 64, 512 + state.frame, 0.4F, ARGB.colorFromFloat(1.0F, 1.0F, 1.0F, 1.0F));
            cell(pose, buffer, 64, 320 + state.frame, 0.75F, ARGB.colorFromFloat(0.25F, 1.0F, 1.0F, 1.0F));
        });
        collector.submitCustomGeometry(poseStack, NODES, (pose, buffer) -> cell(pose, buffer, 32, 800 + state.frame, 0.75F, ARGB.color(128, state.color)));
        poseStack.popPose();
    }

    /** 1.12 UtilsFX.renderFacingQuad: one cell of a sheet of so many times so many. */
    public static void cell(PoseStack.Pose pose, VertexConsumer buffer, int cells, int cell, float half, int color) {
        cell(pose, buffer, cells, cell, half, color, LIGHT);
    }

    static void cell(PoseStack.Pose pose, VertexConsumer buffer, int cells, int cell, float half, int color, int light) {
        float size = 1.0F / cells;
        float u = cell % cells * size;
        float v = cell / cells * size;
        buffer.addVertex(pose, -half, -half, 0.0F).setUv(u, v + size).setColor(color).setLight(light);
        buffer.addVertex(pose, half, -half, 0.0F).setUv(u + size, v + size).setColor(color).setLight(light);
        buffer.addVertex(pose, half, half, 0.0F).setUv(u + size, v).setColor(color).setLight(light);
        buffer.addVertex(pose, -half, half, 0.0F).setUv(u, v).setColor(color).setLight(light);
    }
}
