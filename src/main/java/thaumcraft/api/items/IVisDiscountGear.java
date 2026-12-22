package thaumcraft.api.items;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public interface IVisDiscountGear {
    /** Percent off the cost of vis. The player is missing in some tooltips. */
    int getVisDiscount(ItemStack stack, @Nullable Player player);
}
