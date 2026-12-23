package thaumcraft.common.blocks.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbility;
import org.jspecify.annotations.Nullable;
import thaumcraft.client.fx.FXDispatcher;

/** Port of 1.12.2 BlockGrassAmbient: grass that lets motes rise around it in the dark. All that it spreads is plain grass. */
public class BlockGrassAmbient extends GrassBlock {
    public BlockGrassAmbient(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        float sun = level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, pos) * Mth.DEG_TO_RAD;
        sun += ((sun < Mth.PI ? 0.0F : Mth.TWO_PI) - sun) * 0.2F;
        int light = Mth.clamp(Math.round(level.getEffectiveSkyBrightness(pos.above()) * Mth.cos(sun)), 0, 15);
        if (4 + light * 2 >= 1 + random.nextInt(13)) {
            return;
        }

        BlockPos near = pos.offset(random.nextIntBetweenInclusive(-8, 8), 5, random.nextIntBetweenInclusive(-8, 8));
        for (int i = 0; i < 10 && near.getY() > 50 && !level.getBlockState(near).is(Blocks.GRASS_BLOCK); i++) {
            near = near.below();
        }
        if (level.getBlockState(near).is(Blocks.GRASS_BLOCK)) {
            FXDispatcher.INSTANCE.drawWispyMotesOnBlock(near.above(), 400, -0.01F);
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Blocks.GRASS_BLOCK.defaultBlockState().randomTick(level, pos, random);
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        ((BonemealableBlock) Blocks.GRASS_BLOCK).performBonemeal(level, random, pos, Blocks.GRASS_BLOCK.defaultBlockState());
    }

    /** Hoes and shovels of 1.12 did not know it. */
    @Override
    public @Nullable BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
        return Blocks.GRASS_BLOCK.defaultBlockState().getToolModifiedState(context, ability, simulate);
    }
}
