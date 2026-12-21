package thaumcraft.common.tiles.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.common.blocks.misc.BlockNitor;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModParticles;

/** Port of 1.12.2 TileNitor: only makes the flame. */
public class TileNitor extends BlockEntity {
    private int count;

    public TileNitor(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NITOR.get(), pos, state);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TileNitor tile) {
        RandomSource rand = level.getRandom();
        int color = ARGB.opaque(((BlockNitor) state.getBlock()).dye.getMapColor().col);
        level.addParticle(ColorParticleOption.create(ModParticles.NITOR_FLAME.get(), color),
                pos.getX() + 0.5 + rand.nextGaussian() * 0.025, pos.getY() + 0.45 + rand.nextGaussian() * 0.025,
                pos.getZ() + 0.5 + rand.nextGaussian() * 0.025,
                rand.nextGaussian() * 0.0025, rand.nextFloat() * 0.06, rand.nextGaussian() * 0.0025);
        if (tile.count++ % 10 == 0) {
            level.addParticle(ModParticles.NITOR_CORE.get(), pos.getX() + 0.5, pos.getY() + 0.49, pos.getZ() + 0.5, 0.0, 0.0, 0.0);
        }
    }
}
