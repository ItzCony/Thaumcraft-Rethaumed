package thaumcraft.api.aspects;

import net.minecraft.world.item.ItemStack;

/** Port of 1.12.2 IEssentiaContainerItem. getAspects returns a copy (or null when empty). */
public interface IEssentiaContainerItem {
    AspectList getAspects(ItemStack stack);

    void setAspects(ItemStack stack, AspectList aspects);

    boolean ignoreContainedAspects();
}
