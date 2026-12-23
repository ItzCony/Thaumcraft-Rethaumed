package thaumcraft.common.blocks.misc;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;

/**
 * 1.12.2 activatorRail, a BlockRailPowered. Carts knew the powered and the activator rail of vanilla by the block, so to
 * them this is a plain one; only the turrets and the bore on it care for its power. The rails of today are known by their
 * class, so it can not be one of those.
 */
public class BlockArcaneRail extends BaseRailBlock {
    public static final MapCodec<BlockArcaneRail> CODEC = simpleCodec(BlockArcaneRail::new);
    public static final EnumProperty<RailShape> SHAPE = BlockStateProperties.RAIL_SHAPE_STRAIGHT;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final int REACH = 8;

    public BlockArcaneRail(Properties properties) {
        super(true, properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(SHAPE, RailShape.NORTH_SOUTH).setValue(POWERED, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<BlockArcaneRail> codec() {
        return CODEC;
    }

    @Override
    protected void updateState(BlockState state, Level level, BlockPos pos, Block block) {
        boolean powered = level.hasNeighborSignal(pos) || this.isFed(level, pos, state, true) || this.isFed(level, pos, state, false);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_ALL);
            level.updateNeighborsAt(pos.below(), this);
            if (state.getValue(SHAPE).isSlope()) {
                level.updateNeighborsAt(pos.above(), this);
            }
        }
    }

    /** Whether one of the next rails in that direction gets a signal. */
    private boolean isFed(Level level, BlockPos pos, BlockState state, boolean forward) {
        for (int i = 0; i < REACH; i++) {
            RailShape shape = state.getValue(SHAPE);
            boolean alongX = isAlongX(shape);
            Direction way = alongX ? forward ? Direction.WEST : Direction.EAST : forward ? Direction.SOUTH : Direction.NORTH;
            pos = pos.relative(way);
            if (shape.getName().equals("ascending_" + way.getName())) {
                pos = pos.above();
            } else if (!level.getBlockState(pos).is(this)) {
                pos = pos.below();
            }
            state = level.getBlockState(pos);
            if (!state.is(this) || isAlongX(state.getValue(SHAPE)) != alongX) {
                return false;
            }
            if (level.hasNeighborSignal(pos)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isAlongX(RailShape shape) {
        return shape == RailShape.EAST_WEST || shape == RailShape.ASCENDING_EAST || shape == RailShape.ASCENDING_WEST;
    }

    @Override
    public Property<RailShape> getShapeProperty() {
        return SHAPE;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(SHAPE, this.rotate(state.getValue(SHAPE), rotation));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(SHAPE, this.mirror(state.getValue(SHAPE), mirror));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SHAPE, POWERED, WATERLOGGED);
    }
}
