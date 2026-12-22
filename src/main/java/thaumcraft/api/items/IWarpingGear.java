package thaumcraft.api.items;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public interface IWarpingGear {
    /** The warp it adds while worn or held. The player is missing in some tooltips. */
    int getWarp(ItemStack stack, @Nullable Player player);
}
