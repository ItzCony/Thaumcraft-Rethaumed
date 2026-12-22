package thaumcraft.common.tiles.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.common.blocks.devices.BlockLamp;
import thaumcraft.common.tiles.TileThaumcraft;

/** What the three lamps of {@link BlockLamp} share. */
public abstract class TileLamp extends TileThaumcraft {
    protected TileLamp(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Runs on the server. */
    public abstract void tick(ServerLevel level);

    /** Without fuel redstone does not matter, the lamp is off. */
    public boolean isFuelled() {
        return true;
    }

    protected final Direction facing() {
        return this.getBlockState().getValue(BlockLamp.FACING);
    }

    protected final void setLit(boolean lit) {
        if (this.getBlockState().getValue(BlockLamp.ENABLED) != lit) {
            this.level.setBlock(this.worldPosition, this.getBlockState().setValue(BlockLamp.ENABLED, lit), Block.UPDATE_ALL);
        }
    }
}
