package thaumcraft.client.renderers.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelPech;
import thaumcraft.common.entities.monster.EntityPech;

/** Port of 1.12.2 RenderPech. */
public class RenderPech extends MobRenderer<EntityPech, ModelPech.State, ModelPech> {
    /** By the type of the pech. */
    private static final Identifier[] SKINS = {skin("forage"), skin("thaum"), skin("stalker")};

    public RenderPech(EntityRendererProvider.Context context) {
        super(context, new ModelPech(), 0.25F);
        this.addLayer(new ItemInHandLayer<>(this));
    }

    private static Identifier skin(String name) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/pech_" + name + ".png");
    }

    @Override
    public ModelPech.State createRenderState() {
        return new ModelPech.State();
    }

    @Override
    public void extractRenderState(EntityPech pech, ModelPech.State state, float partialTicks) {
        super.extractRenderState(pech, state, partialTicks);
        ArmedEntityRenderState.extractArmedEntityRenderState(pech, state, this.itemModelResolver, partialTicks);
        state.pechType = pech.getPechType();
        state.mumble = pech.mumble;
        state.riding = pech.isPassenger();
    }

    @Override
    public Identifier getTextureLocation(ModelPech.State state) {
        return SKINS[state.pechType];
    }
}
