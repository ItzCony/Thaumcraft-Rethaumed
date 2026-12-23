package thaumcraft.common.golems.parts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.parts.GolemLeg;
import thaumcraft.common.golems.EntityThaumcraftGolem;

/** Port of 1.12.2 GolemLegWheels: the wheel turns with the way, and throws up dust. */
public class GolemLegWheels implements GolemLeg.ILegFunction {
    @Override
    public void onUpdateTick(IGolemAPI api) {
        if (!api.getGolemWorld().isClientSide() || !(api instanceof EntityThaumcraftGolem golem)) {
            return;
        }
        Vec3 way = golem.position().subtract(golem.xo, golem.yo, golem.zo);
        double distance = way.length();
        float travel = (float) (Mth.atan2(way.z, way.x) * 180.0 / Math.PI) - 90.0F;
        double turn = 360.0F - (golem.getYRot() - travel);
        golem.wheelTurn = (float) (golem.wheelTurn + distance / 1.571 * turn);
        if (golem.wheelTurn > 360.0F) {
            golem.wheelTurn -= 360.0F;
        }
        if (golem.onGround() && !golem.isInWater() && distance > 0.25) {
            BlockState state = golem.level().getBlockState(BlockPos.containing(golem.getX(), golem.getY() - 0.2F, golem.getZ()));
            if (state.getRenderShape() != RenderShape.INVISIBLE) {
                RandomSource random = golem.getRandom();
                golem.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state),
                        golem.getX() + (random.nextFloat() - 0.5) * golem.getBbWidth(), golem.getBoundingBox().minY + 0.1,
                        golem.getZ() + (random.nextFloat() - 0.5) * golem.getBbWidth(), -golem.getDeltaMovement().x * 4.0, 1.5,
                        -golem.getDeltaMovement().z * 4.0);
            }
        }
    }
}
