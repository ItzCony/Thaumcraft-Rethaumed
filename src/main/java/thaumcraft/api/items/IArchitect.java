package thaumcraft.api.items;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A held item that outlines the blocks it is about to work on. TODO(casters): the axis arrows and the reach of foci. */
public interface IArchitect {
    /** @param pos the block the player points at */
    List<BlockPos> getArchitectBlocks(ItemStack stack, Level level, BlockPos pos, Direction side, Player player);
}
