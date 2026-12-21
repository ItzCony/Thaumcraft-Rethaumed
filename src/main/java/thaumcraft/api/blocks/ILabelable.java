package thaumcraft.api.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Port of 1.12.2 ILabelable: a block essentia labels can be used on. */
public interface ILabelable {
    /** Called on the server. Return true to use up the label. */
    boolean applyLabel(Player player, BlockPos pos, Direction side, ItemStack labelstack);
}
