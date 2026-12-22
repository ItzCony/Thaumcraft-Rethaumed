package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.renderer.entity.layers.SpiderEyesLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.entities.monster.EntityMindSpider;

/** Port of 1.12.2 RenderMindSpider: hardly more than a pair of eyes, and only for who is meant to see it. */
public class RenderMindSpider extends SpiderRenderer<EntityMindSpider> {
    public RenderMindSpider(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
        this.addLayer(new SpiderEyesLayer<>(this)); // sic: twice, they shine more
    }

    @Override
    public boolean shouldRender(EntityMindSpider spider, Frustum culler, double camX, double camY, double camZ) {
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        return (spider.getViewer().isEmpty() || viewer != null && spider.getViewer().equals(viewer.getScoreboardName()))
                && super.shouldRender(spider, culler, camX, camY, camZ);
    }

    @Override
    protected void scale(LivingEntityRenderState state, PoseStack poseStack) {
        poseStack.scale(0.6F, 0.6F, 0.6F);
    }

    @Override
    protected int getModelTint(LivingEntityRenderState state) {
        return ARGB.white(Math.min(0.1F, state.ageInTicks / 100.0F));
    }

    @Override
    protected @Nullable RenderType getRenderType(LivingEntityRenderState state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        return isBodyVisible ? RenderTypes.entityTranslucent(this.getTextureLocation(state)) : super.getRenderType(state, false, forceTransparent, appearGlowing);
    }
}
