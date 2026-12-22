package thaumcraft.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.12 jumpTicks: above 0 while the jump key is held after a jump. */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor
    int getNoJumpDelay();
}
