package thaumcraft.api.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Port of 1.12.2 IInfusionStabiliserExt: a block that matters for the symmetry around an infusion altar. */
public interface IInfusionStabiliser {
    /** Stability per cycle gained by a symmetrical pair, and lost by a block without its counterpart. */
    default float getStabilizationAmount(Level level, BlockPos pos) {
        return 0.1F;
    }

    /** Whether two of these blocks across the altar still do not match. */
    default boolean hasSymmetryPenalty(Level level, BlockPos pos1, BlockPos pos2) {
        return false;
    }

    default float getSymmetryPenalty(Level level, BlockPos pos) {
        return 0.0F;
    }
}
