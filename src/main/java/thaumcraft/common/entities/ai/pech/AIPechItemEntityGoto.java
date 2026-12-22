package thaumcraft.common.entities.ai.pech;

import java.util.EnumSet;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.entities.monster.EntityPech;

/** Port of 1.12.2 AIPechItemEntityGoto: goes for what lies around, to put it into the pack or to be tamed by it. */
public class AIPechItemEntityGoto extends Goal {
    /** 1.12 marked with the name of the thrower what was left in the window of a pech, so that no pech takes it. */
    public static final String PECH_DROP = "PechDrop";
    private static final double RANGE = 16.0;
    private final EntityPech pech;
    private @Nullable ItemEntity target;
    private int count;
    private int failedPathFindingPenalty;

    public AIPechItemEntityGoto(EntityPech pech) {
        this.pech = pech;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (--this.count > 0) {
            return false;
        }
        double nearest = RANGE * RANGE;
        for (ItemEntity item : this.pech.level().getEntitiesOfClass(ItemEntity.class, this.pech.getBoundingBox().inflate(RANGE))) {
            double distance = item.distanceToSqr(this.pech);
            if (distance <= nearest && this.pech.canPickup(item.getItem()) && !item.getPersistentData().getBooleanOr(PECH_DROP, false)) {
                nearest = distance;
                this.target = item;
            }
        }
        return this.target != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.target != null && this.target.isAlive() && !this.pech.getNavigation().isDone() && this.target.distanceToSqr(this.pech) < RANGE * RANGE;
    }

    @Override
    public void stop() {
        this.target = null;
    }

    private double speed() {
        return this.pech.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.5;
    }

    @Override
    public void start() {
        this.pech.getNavigation().moveTo(this.target, this.speed());
        this.count = 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ItemEntity item = this.target;
        if (item == null) {
            return;
        }
        this.pech.getLookControl().setLookAt(item, 30.0F, 30.0F);
        if (this.pech.getSensing().hasLineOfSight(item) && --this.count <= 0) {
            this.count = this.failedPathFindingPenalty + 4 + this.pech.getRandom().nextInt(4);
            this.pech.getNavigation().moveTo(item, this.speed());
            Path path = this.pech.getNavigation().getPath();
            Node end = path == null ? null : path.getEndNode();
            if (end != null && item.distanceToSqr(end.x, end.y, end.z) < 1.0) {
                this.failedPathFindingPenalty = 0;
            } else {
                this.failedPathFindingPenalty += 10;
            }
        }
        if (this.pech.distanceToSqr(item) <= 1.5) {
            this.count = 0;
            this.take(item);
        }
    }

    private void take(ItemEntity item) {
        int before = item.getItem().getCount();
        ItemStack left = this.pech.pickupItem(item.getItem().copy());
        if (left.isEmpty()) {
            item.discard();
        } else {
            item.setItem(left);
        }
        if (left.getCount() != before) {
            RandomSource random = item.level().getRandom();
            item.level().playSound(null, item.getX(), item.getY(), item.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.2F,
                    ((random.nextFloat() - random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
        }
    }
}
