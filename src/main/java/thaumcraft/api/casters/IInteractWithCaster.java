package thaumcraft.api.casters;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Port of 1.12.2 IInteractWithCaster: a block entity that reacts to a right click with a casting tool. */
public interface IInteractWithCaster {
    /** Called on both sides. Returns whether the click did something. */
    boolean onCasterRightClick(Level level, ItemStack caster, Player player, BlockPos pos, Direction side, InteractionHand hand);
}
