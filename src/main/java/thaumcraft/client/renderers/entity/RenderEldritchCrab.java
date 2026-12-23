package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelEldritchCrab;
import thaumcraft.common.entities.monster.EntityEldritchCrab;

/** Port of 1.12.2 RenderEldritchCrab. */
public class RenderEldritchCrab extends MobRenderer<EntityEldritchCrab, ModelEldritchCrab.State, ModelEldritchCrab> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/crab.png");

    public RenderEldritchCrab(EntityRendererProvider.Context context) {
        super(context, new ModelEldritchCrab(), 0.5F);
    }

    @Override
    public ModelEldritchCrab.State createRenderState() {
        return new ModelEldritchCrab.State();
    }

    @Override
    public void extractRenderState(EntityEldritchCrab crab, ModelEldritchCrab.State state, float partialTicks) {
        super.extractRenderState(crab, state, partialTicks);
        state.helm = crab.hasHelm();
    }

    @Override
    protected void scale(ModelEldritchCrab.State state, PoseStack poseStack) {
        poseStack.scale(0.8F, 0.8F, 0.8F);
    }

    @Override
    public Identifier getTextureLocation(ModelEldritchCrab.State state) {
        return TEXTURE;
    }
}
