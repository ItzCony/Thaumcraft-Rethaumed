package thaumcraft.common.blocks.basic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of 1.12.2 BlockSlabTC.Half / BlockSlabTC.Double.
 * Modern slabs carry the double state themselves (type=double), so the separate
 * slab_double_* blocks of 1.12.2 are gone.
 */
public class BlockSlabTC extends SlabBlock {
    private final boolean wood;

    public BlockSlabTC(boolean wood, Properties properties) {
        super(properties);
        this.wood = wood;
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return this.wood ? 20 : super.getFlammability(state, level, pos, direction);
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return this.wood ? 5 : super.getFireSpreadSpeed(state, level, pos, direction);
    }
}
