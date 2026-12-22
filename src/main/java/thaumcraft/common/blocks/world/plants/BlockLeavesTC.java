package thaumcraft.common.blocks.world.plants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.aura.AuraHelper;

/**
 * Port of 1.12.2 BlockLeavesTC: flammability 60 / spread 30.
 * Greatwood is tinted with biome foliage colour (see ThaumcraftClient), silverwood is untinted.
 * Growing silverwood leaves slowly refill the vis of a drained chunk.
 */
public class BlockLeavesTC extends TintedParticleLeavesBlock {
    private final boolean silverwood;

    public BlockLeavesTC(boolean silverwood, Properties properties) {
        super(0.01F, properties);
        this.silverwood = silverwood;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return this.silverwood && !state.getValue(PERSISTENT) || super.isRandomlyTicking(state);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (this.silverwood && !state.getValue(PERSISTENT) && AuraHelper.getVis(level, pos) < AuraHelper.getAuraBase(level, pos)) {
            AuraHelper.addVis(level, pos, 0.01F);
        }

        super.randomTick(state, level, pos, random);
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
