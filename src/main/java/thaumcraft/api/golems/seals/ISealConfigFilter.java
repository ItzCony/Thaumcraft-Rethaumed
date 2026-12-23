package thaumcraft.api.golems.seals;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

/** Port of 1.12.2 ISealConfigFilter. */
public interface ISealConfigFilter {
    NonNullList<ItemStack> getInv();

    int getFilterSize();

    ItemStack getFilterSlot(int slot);

    /** How many of it, 0 for any number. Only for seals with {@link #hasStacksizeLimiters()}. */
    int getFilterSlotSize(int slot);

    void setFilterSlot(int slot, ItemStack stack);

    void setFilterSlotSize(int slot, int size);

    boolean isBlacklist();

    void setBlacklist(boolean black);

    boolean hasStacksizeLimiters();
}
