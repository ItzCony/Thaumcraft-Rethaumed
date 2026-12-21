package thaumcraft.common.blocks.basic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of 1.12.2 BlockPavingStone (travel variant; barrier variant is {@link BlockPavingStoneBarrier}).
 * 15/16 tall like farmland. Walking on the travel stone grants Speed II + Jump Boost I for 2 s.
 */
public class BlockPavingStone extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 15, 16);
    private final boolean travel;

    public BlockPavingStone(boolean travel, Properties properties) {
        super(properties);
        this.travel = travel;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (travel && !level.isClientSide() && entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 1, false, false));
            living.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 40, 0, false, false));
        }
        super.stepOn(level, pos, state, entity);
    }

    // TODO(fx): 1.12 randomDisplayTick spawned FXDispatcher.blockRunes (travel: always; barrier: when unpowered).
}
