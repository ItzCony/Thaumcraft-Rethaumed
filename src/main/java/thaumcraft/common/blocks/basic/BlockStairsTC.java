package thaumcraft.common.blocks.basic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Port of 1.12.2 BlockStairsTC: wooden stairs burn like planks (20 / 5). */
public class BlockStairsTC extends StairBlock {
    private final boolean wood;

    public BlockStairsTC(BlockState baseState, boolean wood, Properties properties) {
        super(baseState, properties);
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
