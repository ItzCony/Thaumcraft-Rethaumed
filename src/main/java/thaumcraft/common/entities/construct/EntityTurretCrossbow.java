package thaumcraft.common.entities.construct;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.blocks.misc.BlockArcaneRail;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 EntityTurretCrossbow: shoots at monsters with the arrows it was given, and takes more from a dispenser
 * below that points up. Its goal to look at the target is gone: the one that shoots does so and never let it run.
 */
public class EntityTurretCrossbow extends EntityPlacedConstruct implements RangedAttackMob {
    private static final byte SHOOT = 16;
    private static final byte LOAD = 17;
    private static final int LOAD_TIME = 10;

    /** Client: how far it is with loading, none when below 0. */
    private int loadTicks = -1;
    private float load;
    private float loadO;

    public EntityTurretCrossbow(EntityType<? extends EntityTurretCrossbow> type, Level level) {
        this(type, level, ModItems.TURRET_BASIC, 20.0);
    }

    protected EntityTurretCrossbow(EntityType<? extends EntityTurretCrossbow> type, Level level, Supplier<? extends Item> placer, double weight) {
        super(type, level, placer, weight, 80);
    }

    public static AttributeSupplier.Builder createAttributes(double health) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.FOLLOW_RANGE, 24.0).add(Attributes.STEP_HEIGHT, 0.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new RangedAttackGoal(this, 0.0, 20, 60, 24.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestValidTargetGoal<>(this, Mob.class, (target, _) -> target instanceof Enemy));
    }

    @Override
    public boolean canHold(ItemStack stack) {
        return stack.getItem() instanceof ArrowItem;
    }

    @Override
    public int getArmorValue() {
        return 2;
    }

    @Override
    public void baseTick() {
        if (this.level() instanceof ServerLevel level && this.getMainHandItem().isEmpty()) {
            this.reload(level, this.getPlace().below());
        }
        super.baseTick();
    }

    private void reload(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DispenserBlock) || state.getValue(DispenserBlock.FACING) != Direction.UP
                || !(level.getBlockEntity(pos) instanceof DispenserBlockEntity dispenser)) {
            return;
        }
        for (int slot = 0; slot < dispenser.getContainerSize(); slot++) {
            if (this.canHold(dispenser.getItem(slot))) {
                this.setItemSlot(EquipmentSlot.MAINHAND, dispenser.removeItem(slot, dispenser.getItem(slot).getCount()));
                this.playSound(ModSounds.TICKS.get(), 1.0F, 1.0F);
                level.broadcastEntityEvent(this, LOAD);
                return;
            }
        }
    }

    @Override
    protected void serverTick(ServerLevel level, @Nullable BlockState rail) {
        if (rail != null && rail.is(ModBlocks.ACTIVATOR_RAIL)) {
            this.setNoAi(rail.getValue(BlockArcaneRail.POWERED));
        }
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        ItemStack ammo = this.getMainHandItem();
        if (!(ammo.getItem() instanceof ArrowItem item)) {
            return;
        }
        // 1.12 made plain arrows of the spectral ones
        AbstractArrow arrow = item.createArrow(this.level(), ammo.copyWithCount(1), this, null);
        arrow.setBaseDamage(2.25 + power * 2.0F + this.random.nextGaussian() * 0.25);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        Vec3 start = arrow.position().add(this.getViewVector(1.0F).scale(this.isPassenger() ? 1.75 : -0.9));
        // 1.12 shot into the wall that it stood against
        if (this.level().clip(new ClipContext(arrow.position(), start, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
            arrow.setPos(start);
        }
        arrow.shoot(target.getX() - this.getX(), target.getEyeY() + power * power * 3.0F - arrow.getY(), target.getZ() - this.getZ(), 2.0F, 2.0F);
        this.level().addFreshEntity(arrow);
        this.level().broadcastEntityEvent(this, SHOOT);
        this.playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.0F / (this.random.nextFloat() * 0.4F + 0.8F));
        ammo.shrink(1);
    }

    // ------------------------------------------------------------------ client

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case SHOOT -> {
                if (!this.swinging) {
                    this.swingTime = -1;
                    this.swinging = true;
                }
            }
            case LOAD -> this.loadTicks = Math.max(0, this.loadTicks);
            default -> super.handleEntityEvent(id);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.updateSwingTime();
            this.loadO = this.load;
            this.load = Math.max(0, this.loadTicks) / (float) LOAD_TIME;
            if (this.loadTicks >= 0 && ++this.loadTicks == LOAD_TIME) {
                this.loadTicks = -1;
            }
        }
    }

    public float getLoadProgress(float partialTicks) {
        float step = this.load - this.loadO;
        return this.loadO + (step < 0.0F ? step + 1.0F : step) * partialTicks;
    }

    /** 1.12 EntityAINearestValidTarget: looks far, but only four blocks up and down. */
    protected static class NearestValidTargetGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {
        public NearestValidTargetGoal(EntityTurretCrossbow turret, Class<T> type, TargetingConditions.@Nullable Selector selector) {
            super(turret, type, 5, true, false, selector);
        }

        @Override
        protected AABB getTargetSearchArea(double range) {
            return this.mob.getBoundingBox().inflate(range, 4.0, range);
        }
    }
}
