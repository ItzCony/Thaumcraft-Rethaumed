package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.monster.zombie.BabyZombieModel;
import net.minecraft.client.model.monster.zombie.ZombieModel;
import net.minecraft.client.renderer.entity.AbstractZombieRenderer;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import thaumcraft.Thaumcraft;
import thaumcraft.common.entities.monster.EntityBrainyZombie;
import thaumcraft.common.entities.monster.EntityGiantBrainyZombie;

/** Port of 1.12.2 RenderBrainyZombie. The giant one gets bigger and redder with its anger. */
public class RenderBrainyZombie extends AbstractZombieRenderer<EntityBrainyZombie, RenderBrainyZombie.State, ZombieModel<RenderBrainyZombie.State>> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/bzombie.png");

    public static class State extends ZombieRenderState {
        float anger;
    }

    public RenderBrainyZombie(EntityRendererProvider.Context context) {
        super(context, new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), new ZombieModel<>(baby().bakeRoot()),
                ArmorModelSet.bake(ModelLayers.ZOMBIE_ARMOR, context.getModelSet(), ZombieModel<State>::new),
                ArmorModelSet.bake(ModelLayers.ZOMBIE_BABY_ARMOR, context.getModelSet(), BabyZombieModel<State>::new));
    }

    /** The small ones have a picture of their own in vanilla now; here they still share it with the big ones. */
    private static LayerDefinition baby() {
        return LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64).apply(HumanoidModel.BABY_TRANSFORMER);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityBrainyZombie zombie, State state, float partialTicks) {
        super.extractRenderState(zombie, state, partialTicks);
        state.anger = zombie instanceof EntityGiantBrainyZombie giant ? giant.getAnger() : 0.0F;
    }

    @Override
    protected void scale(State state, PoseStack poseStack) {
        super.scale(state, poseStack);
        poseStack.scale(1.0F + state.anger, 1.0F + state.anger, 1.0F + state.anger);
    }

    @Override
    protected int getModelTint(State state) {
        float pale = 1.0F - Math.min(1.0F, state.anger) / 2.0F;
        return ARGB.colorFromFloat(1.0F, 1.0F, pale, pale);
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return TEXTURE;
    }
}
