package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelEldritchGolem;
import thaumcraft.common.entities.monster.boss.EntityEldritchGolem;

/** Port of 1.12.2 RenderEldritchGolem. */
public class RenderEldritchGolem extends MobRenderer<EntityEldritchGolem, ModelEldritchGolem.State, ModelEldritchGolem> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/eldritch_golem.png");

    public RenderEldritchGolem(EntityRendererProvider.Context context) {
        super(context, new ModelEldritchGolem(), 0.5F);
    }

    @Override
    public ModelEldritchGolem.State createRenderState() {
        return new ModelEldritchGolem.State();
    }

    @Override
    public void extractRenderState(EntityEldritchGolem golem, ModelEldritchGolem.State state, float partialTicks) {
        super.extractRenderState(golem, state, partialTicks);
        state.headless = golem.isHeadless();
        if (golem.getSpawnTimer() > 0 && !state.headless) { // the model turns the head by half of it
            state.yRot = 0.0F;
            state.xRot = golem.getSpawnTimer();
        }
        state.attackTime = golem.getAttackTimer() > 0 ? golem.getAttackTimer() - partialTicks : 0.0F;
    }

    @Override
    protected void scale(ModelEldritchGolem.State state, PoseStack poseStack) {
        poseStack.scale(1.7F, 1.7F, 1.7F);
    }

    @Override
    protected @Nullable RenderType getRenderType(ModelEldritchGolem.State state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        return isBodyVisible && !forceTransparent ? RenderTypes.entityTranslucent(TEXTURE) : super.getRenderType(state, isBodyVisible, forceTransparent, appearGlowing);
    }

    @Override
    public Identifier getTextureLocation(ModelEldritchGolem.State state) {
        return TEXTURE;
    }
}
