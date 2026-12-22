package thaumcraft.mixin;

import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Bellows push the progress of furnaces. */
@Mixin(AbstractFurnaceBlockEntity.class)
public interface AbstractFurnaceAccessor {
    @Accessor
    int getCookingTimer();

    @Accessor
    void setCookingTimer(int cookingTimer);

    @Accessor
    int getCookingTotalTime();
}
