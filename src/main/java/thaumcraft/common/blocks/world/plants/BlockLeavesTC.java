package thaumcraft.common.blocks.world.plants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of 1.12.2 BlockLeavesTC: flammability 60 / spread 30.
 * Greatwood is tinted with biome foliage colour (see ThaumcraftClient), silverwood is untinted.
 * TODO(aura): silverwood leaves add 0.01 vis while chunk vis is below base (needs AuraHandler port).
 */
public class BlockLeavesTC extends TintedParticleLeavesBlock {
    public BlockLeavesTC(Properties properties) {
        super(0.01F, properties);
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 60;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 30;
    }
}
