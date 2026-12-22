package thaumcraft.client.renderers.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelTaintSeed;
import thaumcraft.client.renderers.models.entity.TaintRenderState;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeed;

/** Port of 1.12.2 RenderTaintSeed. */
public class RenderTaintSeed extends MobRenderer<EntityTaintSeed, TaintRenderState, ModelTaintSeed> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/taintseed.png");

    public RenderTaintSeed(EntityRendererProvider.Context context, float shadow) {
        super(context, new ModelTaintSeed(), shadow);
    }

    @Override
    public TaintRenderState createRenderState() {
        return new TaintRenderState();
    }

    @Override
    public void extractRenderState(EntityTaintSeed entity, TaintRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.hurtTime = entity.hurtTime;
        state.swing = entity.attackAnim;
    }

    @Override
    public Identifier getTextureLocation(TaintRenderState state) {
        return TEXTURE;
    }
}
