package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;

import thaumcraft.common.entities.projectile.EntityGolemOrb;

/** Port of 1.12.2 RenderElectricOrb: ball lightning, blue or red. */
public class RenderElectricOrb extends EntityRenderer<EntityGolemOrb, RenderElectricOrb.State> {
    public static class State extends EntityRenderState {
        int cell;
        float scale;
    }

    public RenderElectricOrb(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityGolemOrb orb, State state, float partialTicks) {
        super.extractRenderState(orb, state, partialTicks);
        state.cell = (orb.red ? 6 : 7) * 32 + 1 + orb.tickCount % 6;
        state.scale = 1.2F + Mth.sin(orb.tickCount / 5.0F) * 0.2F;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        poseStack.pushPose();
        poseStack.mulPose(camera.orientation);
        collector.submitCustomGeometry(poseStack, RenderWisp.PARTICLES,
                (pose, buffer) -> RenderWisp.cell(pose, buffer, 32, state.cell, state.scale / 2.0F, -1));
        poseStack.popPose();
    }
}
