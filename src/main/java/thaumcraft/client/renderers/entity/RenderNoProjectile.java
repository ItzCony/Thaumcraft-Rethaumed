package thaumcraft.client.renderers.entity;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import thaumcraft.common.entities.projectile.EntityFocusProjectile;

/** Port of 1.12.2 RenderNoProjectile: nothing but a shadow and the particles of the focus. */
public class RenderNoProjectile extends EntityRenderer<EntityFocusProjectile, EntityRenderState> {
    public RenderNoProjectile(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.1F;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void extractRenderState(EntityFocusProjectile entity, EntityRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        entity.renderParticle(partialTicks);
    }
}
