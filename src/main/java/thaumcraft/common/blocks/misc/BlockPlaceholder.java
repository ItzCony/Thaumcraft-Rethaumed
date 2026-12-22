package thaumcraft.common.blocks.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.common.blocks.devices.BlockInfernalFurnace;

/**
 * Port of 1.12.2 BlockPlaceholder: an unseen part of an infernal furnace, which falls apart with it.
 * TODO(golems): the parts of the golem press.
 */
public class BlockPlaceholder extends Block {
    public BlockPlaceholder(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            BlockState part = level.getBlockState(p);
            if (part.getBlock() instanceof BlockInfernalFurnace) {
                BlockInfernalFurnace.destroyFurnace(level, p.immutable(), part);
                break;
            }
        }
    }
}
