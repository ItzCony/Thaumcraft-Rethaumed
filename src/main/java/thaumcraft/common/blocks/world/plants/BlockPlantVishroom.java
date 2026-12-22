package thaumcraft.common.blocks.world.plants;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.client.fx.FXDispatcher;

/**
 * Port of 1.12.2 BlockPlantVishroom: a mushroom that makes whoever walks through it dizzy.
 * TODO(worldgen): grows only in magical forests, which are not ported yet.
 */
public class BlockPlantVishroom extends BlockPlantTC {
    private static final MapCodec<BlockPlantVishroom> CODEC = simpleCodec(BlockPlantVishroom::new);

    public BlockPlantVishroom(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<BlockPlantVishroom> codec() {
        return CODEC;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.isFaceSturdy(level, pos, Direction.UP);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        if (!level.isClientSide() && entity instanceof LivingEntity living && level.getRandom().nextInt(5) == 0) {
            living.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0));
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            FXDispatcher.INSTANCE.drawWispyMotes(pos.getX() + 0.5F + (random.nextFloat() - random.nextFloat()) * 0.4F, pos.getY() + 0.3F,
                    pos.getZ() + 0.5F + (random.nextFloat() - random.nextFloat()) * 0.4F, 0.0, 0.0, 0.0, 10, 0.5F, 0.3F, 0.8F, 0.001F);
        }
    }
}
