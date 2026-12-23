package thaumcraft.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.12 jumpTicks: above 0 while the jump key is held after a jump. */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor
    int getNoJumpDelay();

    /** 1.12 recentlyHit: above 0 while a kill counts for a player. */
    @Accessor
    int getLastHurtByPlayerMemoryTime();

    @Accessor
    void setLastHurtByPlayerMemoryTime(int ticks);
}
