package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import thaumcraft.common.entities.projectile.EntityGolemDart;

/** Port of 1.12.2 RenderDart: the arrow of vanilla, but smaller. */
public class RenderGolemDart extends ArrowRenderer<EntityGolemDart, ArrowRenderState> {
    private static final float SCALE = 0.033F / 0.05625F;

    public RenderGolemDart(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected Identifier getTextureLocation(ArrowRenderState state) {
        return TippableArrowRenderer.NORMAL_ARROW_LOCATION;
    }

    @Override
    public ArrowRenderState createRenderState() {
        return new ArrowRenderState();
    }

    @Override
    public void submit(ArrowRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.scale(SCALE, SCALE, SCALE);
        super.submit(state, poseStack, collector, camera);
        poseStack.popPose();
    }
}
