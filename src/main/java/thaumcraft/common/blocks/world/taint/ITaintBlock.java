package thaumcraft.common.blocks.world.taint;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Port of 1.12.2 ITaintBlock. */
public interface ITaintBlock {
    /** What is left when no taint seed is near. */
    void die(Level level, BlockPos pos, BlockState state);
}
