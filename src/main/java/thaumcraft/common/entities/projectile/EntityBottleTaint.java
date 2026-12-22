package thaumcraft.common.entities.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModMobEffects;

/** Port of 1.12.2 EntityBottleTaint: splashes flux goo about, and taints who is near. */
public class EntityBottleTaint extends ThrowableItemProjectile {
    private static final byte BREAK = 3;

    public EntityBottleTaint(EntityType<? extends EntityBottleTaint> type, Level level) {
        super(type, level);
    }

    public EntityBottleTaint(Level level, LivingEntity owner, ItemStack stack) {
        super(ModEntities.BOTTLE_TAINT.get(), owner, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.BOTTLE_TAINT.get();
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        Level level = this.level();
        if (level.isClientSide()) {
            return;
        }
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(this.position(), 10.0, 10.0, 10.0))) {
            if (!(near instanceof ITaintedMob) && !near.isInvertedHealAndHarm()) {
                near.addEffect(new MobEffectInstance(ModMobEffects.FLUX_TAINT, 100, 0, false, true));
            }
        }
        for (int i = 0; i < 10; i++) {
            BlockPos pos = this.blockPosition().offset((int) ((this.random.nextFloat() - this.random.nextFloat()) * 4.0F), 0,
                    (int) ((this.random.nextFloat() - this.random.nextFloat()) * 4.0F));
            if (this.random.nextBoolean()) {
                pos = pos.below();
            }
            BlockState below = level.getBlockState(pos.below());
            if (below.isRedstoneConductor(level, pos.below()) && TaintHelper.isReplaceable(level.getBlockState(pos))) {
                level.setBlockAndUpdate(pos, ModBlocks.FLUX_GOO.get().defaultBlockState());
            }
        }
        level.broadcastEntityEvent(this, BREAK);
        this.discard();
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == BREAK) {
            for (int i = 0; i < 100; i++) {
                FXDispatcher.INSTANCE.taintsplosionFX(this);
            }
            FXDispatcher.INSTANCE.bottleTaintBreak(this.getX(), this.getY(), this.getZ());
        } else {
            super.handleEntityEvent(id);
        }
    }
}
