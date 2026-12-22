package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelFireBat;
import thaumcraft.common.entities.monster.EntitySpellBat;

/** Port of 1.12.2 RenderSpellBat: half there, in the colour of its effects. */
public class RenderSpellBat extends MobRenderer<EntitySpellBat, RenderSpellBat.State, ModelFireBat> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/spellbat.png");

    public static class State extends ModelFireBat.State {
        int color;
    }

    public RenderSpellBat(EntityRendererProvider.Context context) {
        super(context, new ModelFireBat(), 0.25F);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntitySpellBat bat, State state, float partialTicks) {
        super.extractRenderState(bat, state, partialTicks);
        state.color = ARGB.color(128, bat.color);
    }

    @Override
    protected void setupRotations(State state, PoseStack poseStack, float bodyRot, float entityScale) {
        poseStack.translate(0.0F, -0.1F, 0.0F);
        super.setupRotations(state, poseStack, bodyRot, entityScale);
    }

    @Override
    protected void scale(State state, PoseStack poseStack) {
        poseStack.scale(0.35F, 0.35F, 0.35F);
    }

    @Override
    protected int getModelTint(State state) {
        return state.color;
    }

    @Override
    protected RenderType getRenderType(State state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing) {
        return RenderTypes.entityTranslucent(TEXTURE);
    }

    /** It glows. */
    @Override
    protected int getBlockLightLevel(EntitySpellBat bat, BlockPos pos) {
        return 15;
    }

    @Override
    protected int getSkyLightLevel(EntitySpellBat bat, BlockPos pos) {
        return 15;
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return TEXTURE;
    }
}
