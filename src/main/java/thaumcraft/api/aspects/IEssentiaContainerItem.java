package thaumcraft.api.aspects;

import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.init.ModDataComponents;

/** Port of 1.12.2 IEssentiaContainerItem. The aspects are a data component on the stack (1.12: NBT). */
public interface IEssentiaContainerItem {
    /** A copy, or null when empty. */
    default @Nullable AspectList getAspects(ItemStack stack) {
        AspectList aspects = stack.get(ModDataComponents.ASPECTS.get());
        return aspects != null && aspects.size() > 0 ? aspects.copy() : null;
    }

    default void setAspects(ItemStack stack, AspectList aspects) {
        stack.set(ModDataComponents.ASPECTS.get(), aspects.copy());
    }

    boolean ignoreContainedAspects();
}
