package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import thaumcraft.Thaumcraft;

/** Port of 1.12.2 RenderThaumicSlime: a slime in its own colours. */
public class RenderThaumicSlime extends SlimeRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/tslime.png");

    public RenderThaumicSlime(EntityRendererProvider.Context context) {
        super(context);
        this.layers.clear(); // the vanilla skin is always green
        SlimeModel skin = new SlimeModel(context.bakeLayer(ModelLayers.SLIME_OUTER));
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, SlimeRenderState state, float yRot, float xRot) {
                boolean outlined = state.appearsGlowing() && state.isInvisible;
                if (!state.isInvisible || outlined) {
                    collector.order(1).submitModel(skin, state, poseStack, outlined ? RenderTypes.outline(TEXTURE) : RenderTypes.entityTranslucent(TEXTURE),
                            light, LivingEntityRenderer.getOverlayCoords(state, 0.0F), state.outlineColor, null);
                }
            }
        });
    }

    @Override
    public Identifier getTextureLocation(SlimeRenderState state) {
        return TEXTURE;
    }
}
