package thaumcraft.api.items;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 IArchitect: a held item, or an element of its focus, that outlines the blocks it is about to work on. */
public interface IArchitect {
    /** What the player points at with it, a miss or null when there is nothing. As far as the hand reaches. */
    default @Nullable HitResult getArchitectMOP(ItemStack stack, Level level, Player player) {
        return player.pick(player.blockInteractionRange(), 1.0F, false);
    }

    /** Whether the outline takes the place of the one around the block that the player points at. */
    default boolean useBlockHighlight(ItemStack stack) {
        return true;
    }

    /** @param pos the block the player points at */
    List<BlockPos> getArchitectBlocks(ItemStack stack, Level level, BlockPos pos, Direction side, Player player);

    /** Whether arrows show that its reach can be set along that axis. */
    default boolean showAxis(ItemStack stack, Level level, Player player, Direction side, Direction.Axis axis) {
        return false;
    }
}
