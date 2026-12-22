package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelFireBat;
import thaumcraft.common.entities.monster.EntityFireBat;

/** Port of 1.12.2 RenderFireBat. */
public class RenderFireBat extends MobRenderer<EntityFireBat, ModelFireBat.State, ModelFireBat> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/firebat.png");

    public RenderFireBat(EntityRendererProvider.Context context) {
        super(context, new ModelFireBat(), 0.25F);
    }

    @Override
    public ModelFireBat.State createRenderState() {
        return new ModelFireBat.State();
    }

    @Override
    public void extractRenderState(EntityFireBat bat, ModelFireBat.State state, float partialTicks) {
        super.extractRenderState(bat, state, partialTicks);
        state.hanging = bat.isHanging();
    }

    @Override
    protected void setupRotations(ModelFireBat.State state, PoseStack poseStack, float bodyRot, float entityScale) {
        poseStack.translate(0.0F, state.hanging ? -0.1F : Mth.cos(state.ageInTicks * 0.3F) * 0.1F, 0.0F);
        super.setupRotations(state, poseStack, bodyRot, entityScale);
    }

    @Override
    protected void scale(ModelFireBat.State state, PoseStack poseStack) {
        poseStack.scale(0.35F, 0.35F, 0.35F);
    }

    /** It burns. */
    @Override
    protected int getBlockLightLevel(EntityFireBat bat, BlockPos pos) {
        return 15;
    }

    @Override
    protected int getSkyLightLevel(EntityFireBat bat, BlockPos pos) {
        return 15;
    }

    @Override
    public Identifier getTextureLocation(ModelFireBat.State state) {
        return TEXTURE;
    }
}
