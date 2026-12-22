package thaumcraft.api.baubles;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Port of IBauble of Baubles 1.5.2: an item for the bauble slots. */
public interface IBauble {
    BaubleType getBaubleType(ItemStack stack);

    /** Once per tick on both sides while it is worn. */
    default void onWornTick(ItemStack stack, Player player) {}

    /** Whether others hear of a change of its components, not only of another item. */
    default boolean willAutoSync(ItemStack stack, Player player) {
        return false;
    }
}
