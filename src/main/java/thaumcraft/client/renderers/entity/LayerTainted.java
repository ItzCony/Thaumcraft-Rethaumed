package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import thaumcraft.Thaumcraft;
import thaumcraft.client.lib.ChampionLook;
import thaumcraft.common.entities.monster.mods.ChampionModifier;

/** Port of 1.12.2 LayerTainted: the fibres over a tainted creature, each a little elsewhere. */
public class LayerTainted<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/models/taint_fibres.png");
    /** The translucent entities of vanilla with a texture that can be moved. */
    public static final RenderPipeline PIPELINE = RenderPipelines.ENTITY_TRANSLUCENT.toBuilder()
            .withLocation(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "pipeline/tainted")).withShaderDefine("APPLY_TEXTURE_MATRIX").build();

    public LayerTainted(RenderLayerParent<S, M> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, S state, float yRot, float xRot) {
        ChampionLook look = state.getRenderData(ChampionLook.KEY);
        if (look == null || look.modifier() != ChampionModifier.TAINTED) {
            return;
        }
        Matrix4f place = new Matrix4f().scale(8.0F, 4.0F, 4.0F).translate(Mth.cos(look.id() * 2.5E-4F), look.id() * 0.001F, 0.0F);
        RenderType type = RenderType.create("thaumcraft_tainted", RenderSetup.builder(PIPELINE).withTexture("Sampler0", TEXTURE)
                .setTextureTransform(new TextureTransform("thaumcraft_tainted", () -> place)).useLightmap().useOverlay().sortOnUpload().createRenderSetup());
        collector.order(1).submitModel(this.getParentModel(), state, poseStack, type, lightCoords,
                LivingEntityRenderer.getOverlayCoords(state, 0.0F), ARGB.white(0.66F), null, state.outlineColor, null);
    }
}
