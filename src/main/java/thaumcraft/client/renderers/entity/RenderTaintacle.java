package thaumcraft.client.renderers.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelTaintacle;
import thaumcraft.client.renderers.models.entity.TaintRenderState;
import thaumcraft.common.entities.monster.tainted.EntityTaintacle;

/** Port of 1.12.2 RenderTaintacle. */
public class RenderTaintacle extends MobRenderer<EntityTaintacle, TaintRenderState, ModelTaintacle> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/taintacle.png");

    public RenderTaintacle(EntityRendererProvider.Context context, float shadow, int length) {
        super(context, new ModelTaintacle(length), shadow);
    }

    @Override
    public TaintRenderState createRenderState() {
        return new TaintRenderState();
    }

    @Override
    public void extractRenderState(EntityTaintacle entity, TaintRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.hurtTime = entity.hurtTime;
        state.swing = entity.flailIntensity;
    }

    @Override
    public Identifier getTextureLocation(TaintRenderState state) {
        return TEXTURE;
    }
}
