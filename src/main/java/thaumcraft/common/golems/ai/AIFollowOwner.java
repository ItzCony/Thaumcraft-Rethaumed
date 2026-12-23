package thaumcraft.common.golems.ai;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.entities.construct.EntityOwnedConstruct;

/** Port of 1.12.2 AIFollowOwner: whoever is left behind turns up beside its owner. */
public class AIFollowOwner extends Goal {
    private final EntityOwnedConstruct pet;
    private final double speed;
    private final float start;
    private final float stop;
    private @Nullable LivingEntity owner;
    private int timeToRecalcPath;
    private float oldWaterCost;

    public AIFollowOwner(EntityOwnedConstruct pet, double speed, float start, float stop) {
        this.pet = pet;
        this.speed = speed;
        this.start = start;
        this.stop = stop;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity owner = this.pet.getOwner();
        if (owner == null || this.pet.distanceToSqr(owner) < this.start * this.start) {
            return false;
        }
        this.owner = owner;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !this.pet.getNavigation().isDone() && this.pet.distanceToSqr(this.owner) > this.stop * this.stop;
    }

    @Override
    public void start() {
        this.timeToRecalcPath = 0;
        this.oldWaterCost = this.pet.getPathfindingMalus(PathType.WATER);
        this.pet.setPathfindingMalus(PathType.WATER, 0.0F);
    }

    @Override
    public void stop() {
        this.owner = null;
        this.pet.getNavigation().stop();
        this.pet.setPathfindingMalus(PathType.WATER, this.oldWaterCost);
    }

    @Override
    public void tick() {
        this.pet.getLookControl().setLookAt(this.owner, 10.0F, this.pet.getMaxHeadXRot());
        if (--this.timeToRecalcPath > 0) {
            return;
        }
        this.timeToRecalcPath = this.adjustedTickDelay(10);
        if (!this.pet.getNavigation().moveTo(this.owner, this.speed) && !this.pet.isLeashed() && this.pet.distanceToSqr(this.owner) >= 144.0) {
            this.teleport();
        }
    }

    /** Somewhere at the edge of the 5x5 blocks around the owner. */
    private void teleport() {
        BlockPos corner = BlockPos.containing(this.owner.getX(), this.owner.getBoundingBox().minY, this.owner.getZ()).offset(-2, 0, -2);
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                BlockPos pos = corner.offset(x, 0, z);
                if ((x < 1 || z < 1 || x > 3 || z > 3) && !this.isFree(pos.below()) && this.isFree(pos) && this.isFree(pos.above())) {
                    this.pet.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, this.pet.getYRot(), this.pet.getXRot());
                    this.pet.getNavigation().stop();
                    return;
                }
            }
        }
    }

    private boolean isFree(BlockPos pos) {
        BlockState state = this.pet.level().getBlockState(pos);
        return !state.isCollisionShapeFullBlock(this.pet.level(), pos);
    }
}
