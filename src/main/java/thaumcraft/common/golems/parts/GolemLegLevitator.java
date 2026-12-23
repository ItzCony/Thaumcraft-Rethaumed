package thaumcraft.common.golems.parts;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.parts.GolemLeg;
import thaumcraft.client.fx.FXDispatcher;

/** Port of 1.12.2 GolemLegLevitator. */
public class GolemLegLevitator implements GolemLeg.ILegFunction {
    @Override
    public void onUpdateTick(IGolemAPI golem) {
        PathfinderMob flyer = golem.getGolemEntity();
        if (golem.getGolemWorld().isClientSide() && (!flyer.onGround() || flyer.tickCount % 5 == 0)) {
            RandomSource random = flyer.getRandom();
            FXDispatcher.INSTANCE.drawGolemFlyParticles(flyer.getX(), flyer.getY() + 0.1, flyer.getZ(), random.nextGaussian() / 100.0, -0.1,
                    random.nextGaussian() / 100.0);
        }
    }
}
