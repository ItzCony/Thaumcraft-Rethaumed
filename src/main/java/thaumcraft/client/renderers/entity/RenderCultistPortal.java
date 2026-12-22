package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

import thaumcraft.client.fx.ParticleEngine;
import thaumcraft.common.entities.monster.cult.EntityCultistPortal;
import thaumcraft.common.entities.monster.cult.EntityCultistPortalLesser;

/** Port of 1.12.2 RenderCultistPortalGreater and RenderCultistPortalLesser: the weaker the portal, the more it wobbles. */
public class RenderCultistPortal extends EntityRenderer<EntityCultistPortal, RenderCultistPortal.State> {
    private static final RenderType PORTAL = ParticleEngine.litTranslucent("thaumcraft_cultist_portal", "textures/misc/cultist_portal.png");
    private static final int FRAMES = 16;

    private final float width;
    private final float height;

    public static class State extends EntityRenderState {
        boolean open;
        float width;
        float height;
        float middle;
        float alpha;
    }

    public RenderCultistPortal(EntityRendererProvider.Context context, float width, float height, float shadow) {
        super(context);
        this.width = width;
        this.height = height;
        this.shadowRadius = shadow;
        this.shadowStrength = 0.5F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityCultistPortal portal, State state, float partialTicks) {
        super.extractRenderState(portal, state, partialTicks);
        EntityCultistPortalLesser lesser = portal instanceof EntityCultistPortalLesser small ? small : null;
        state.open = lesser == null || lesser.isActive();
        int age = lesser == null ? portal.tickCount : lesser.activeCounter;
        float height = this.height;
        int open = (int) Math.min(50.0F, age + partialTicks);
        if (portal.hurtTime > 0) {
            double shake = Math.sin(portal.hurtTime * 72 * Math.PI / 180.0);
            height = (float) (height - shake / 4.0);
            open = (int) (open + 6.0 * shake);
        }
        if (portal.pulse > 0) {
            double shake = Math.sin(portal.pulse * 36 * Math.PI / 180.0);
            height = (float) (height + shake / 4.0);
            open = (int) (open + 12.0 * shake);
        }
        float hurt = (1.0F - portal.getHealth() / portal.getMaxHealth()) / 3.0F;
        float bob = Mth.sin(age / (5.0F - 12.0F * hurt)) * hurt + hurt;
        float bob2 = Mth.sin(age / (6.0F - 15.0F * hurt)) * hurt + hurt;
        state.alpha = 1.0F - bob;
        state.height = height - bob / 4.0F;
        state.width = open / 50.0F * this.width - bob2 / 3.0F;
        state.middle = portal.getBbHeight() / 2.0F;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        if (!state.open) {
            return;
        }
        float u0 = (FRAMES - 1 - (int) (System.nanoTime() / 50000000L % FRAMES)) / (float) FRAMES;
        float u1 = u0 + 1.0F / FRAMES;
        int color = ARGB.white(Mth.clamp(state.alpha, 0.0F, 1.0F));
        poseStack.pushPose();
        poseStack.translate(0.0F, state.middle, 0.0F);
        poseStack.scale(state.width, state.height, state.width);
        poseStack.mulPose(camera.orientation);
        collector.submitCustomGeometry(poseStack, PORTAL, (pose, buffer) -> {
            // sic: the picture stands on its head
            buffer.addVertex(pose, 1.0F, -1.0F, 0.0F).setUv(u1, 0.0F).setColor(color).setLight(RenderWisp.LIGHT);
            buffer.addVertex(pose, 1.0F, 1.0F, 0.0F).setUv(u1, 1.0F).setColor(color).setLight(RenderWisp.LIGHT);
            buffer.addVertex(pose, -1.0F, 1.0F, 0.0F).setUv(u0, 1.0F).setColor(color).setLight(RenderWisp.LIGHT);
            buffer.addVertex(pose, -1.0F, -1.0F, 0.0F).setUv(u0, 0.0F).setColor(color).setLight(RenderWisp.LIGHT);
        });
        poseStack.popPose();
    }
}
