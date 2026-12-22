package thaumcraft.common.blocks.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aura.AuraHelper;

/** Port of 1.12.2 BlockVisBattery: stores vis when the aura is full, gives it back when it is low or on a redstone signal. */
public class BlockVisBattery extends Block {
    public static final int CAPACITY = 10;
    public static final IntegerProperty CHARGE = IntegerProperty.create("charge", 0, CAPACITY);

    public BlockVisBattery(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(CHARGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHARGE);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        this.tick(state, level, pos, random);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int charge = state.getValue(CHARGE);
        if (level.hasNeighborSignal(pos)) {
            if (charge > 0) {
                this.release(state, level, pos, 5);
            }
            return;
        }
        float vis = AuraHelper.getVis(level, pos);
        int base = AuraHelper.getAuraBase(level, pos);
        if (charge < CAPACITY && vis > base * 0.9 && vis > 1.0F) {
            AuraHelper.drainVis(level, pos, 1.0F, false);
            level.setBlock(pos, state.setValue(CHARGE, charge + 1), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, 100 + random.nextInt(100));
        } else if (charge > 0 && vis < base * 0.75) {
            this.release(state, level, pos, 20 + random.nextInt(20));
        }
    }

    private void release(BlockState state, ServerLevel level, BlockPos pos, int delay) {
        AuraHelper.addVis(level, pos, 1.0F);
        level.setBlock(pos, state.setValue(CHARGE, state.getValue(CHARGE) - 1), Block.UPDATE_ALL);
        level.scheduleTick(pos, this, delay);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.hasNeighborSignal(pos)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return state.getValue(CHARGE);
    }
}
