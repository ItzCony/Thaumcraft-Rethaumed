package thaumcraft.common.blocks.world.plants;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.client.fx.FXDispatcher;

/** Port of 1.12.2 BlockPlantShimmerleaf: grows around natural silverwoods, ground into quicksilver. */
public class BlockPlantShimmerleaf extends BlockPlantTC {
    private static final MapCodec<BlockPlantShimmerleaf> CODEC = simpleCodec(BlockPlantShimmerleaf::new);

    public BlockPlantShimmerleaf(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<BlockPlantShimmerleaf> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            FXDispatcher.INSTANCE.drawWispyMotes(pos.getX() + 0.5F + random.nextGaussian() * 0.1, pos.getY() + 0.4F + random.nextGaussian() * 0.1,
                    pos.getZ() + 0.5F + random.nextGaussian() * 0.1, random.nextGaussian() * 0.01, random.nextGaussian() * 0.01, random.nextGaussian() * 0.01,
                    10, 0.3F + random.nextFloat() * 0.3F, 0.7F + random.nextFloat() * 0.3F, 0.7F + random.nextFloat() * 0.3F, 0.0F);
        }
    }
}
