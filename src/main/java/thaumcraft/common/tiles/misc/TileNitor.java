package thaumcraft.common.tiles.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.misc.BlockNitor;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileNitor: only makes the flame. */
public class TileNitor extends BlockEntity {
    private int count;

    public TileNitor(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NITOR.get(), pos, state);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TileNitor tile) {
        RandomSource rand = level.getRandom();
        FXDispatcher.INSTANCE.drawNitorFlames(pos.getX() + 0.5F + rand.nextGaussian() * 0.025, pos.getY() + 0.45F + rand.nextGaussian() * 0.025,
                pos.getZ() + 0.5F + rand.nextGaussian() * 0.025, rand.nextGaussian() * 0.0025, rand.nextFloat() * 0.06, rand.nextGaussian() * 0.0025,
                ((BlockNitor) state.getBlock()).dye.getMapColor().col, 0);
        if (tile.count++ % 10 == 0) {
            FXDispatcher.INSTANCE.drawNitorCore(pos.getX() + 0.5F, pos.getY() + 0.49F, pos.getZ() + 0.5F, 0.0, 0.0, 0.0);
        }
    }
}
