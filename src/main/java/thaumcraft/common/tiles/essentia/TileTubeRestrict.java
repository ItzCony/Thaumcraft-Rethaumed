package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileTubeRestrict: halves the suction that passes through. */
public class TileTubeRestrict extends TileTube {
    public TileTubeRestrict(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TUBE_RESTRICT.get(), pos, state);
    }

    @Override
    protected void calculateSuction(@Nullable Aspect filter, boolean restrict, boolean directional) {
        super.calculateSuction(filter, true, directional);
    }
}
