package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileTubeOneway: suction only enters from the front, so essentia never flows back. */
public class TileTubeOneway extends TileTube {
    public TileTubeOneway(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TUBE_ONEWAY.get(), pos, state);
    }

    @Override
    protected void calculateSuction(@Nullable Aspect filter, boolean restrict, boolean directional) {
        super.calculateSuction(filter, restrict, true);
    }

    @Override
    protected void equalizeWithNeighbours(boolean directional) {
        super.equalizeWithNeighbours(true);
    }
}
