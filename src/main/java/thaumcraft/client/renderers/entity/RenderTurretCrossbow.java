package thaumcraft.client.renderers.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import thaumcraft.Thaumcraft;
import thaumcraft.client.renderers.models.entity.ModelCrossbow;
import thaumcraft.common.entities.construct.EntityTurretCrossbow;

/** Port of 1.12.2 RenderTurretCrossbow: the legs stay as they are, the crossbow turns. */
public class RenderTurretCrossbow extends MobRenderer<EntityTurretCrossbow, ModelCrossbow.State, ModelCrossbow> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/crossbow.png");

    public RenderTurretCrossbow(EntityRendererProvider.Context context) {
        super(context, new ModelCrossbow(), 0.5F);
    }

    @Override
    public ModelCrossbow.State createRenderState() {
        return new ModelCrossbow.State();
    }

    @Override
    public void extractRenderState(EntityTurretCrossbow turret, ModelCrossbow.State state, float partialTicks) {
        super.extractRenderState(turret, state, partialTicks);
        state.bodyRot = 0.0F;
        state.yRot = Mth.rotLerp(partialTicks, turret.yHeadRotO, turret.yHeadRot);
        state.swing = turret.getAttackAnim(partialTicks);
        state.load = turret.getLoadProgress(partialTicks);
        state.inCart = turret.getVehicle() instanceof AbstractMinecart;
    }

    @Override
    public Identifier getTextureLocation(ModelCrossbow.State state) {
        return TEXTURE;
    }
}
