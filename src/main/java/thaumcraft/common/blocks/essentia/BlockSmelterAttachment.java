package thaumcraft.common.blocks.essentia;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Port of 1.12.2 BlockSmelterAux (slurry pump: carries essentia into alembics above it) and BlockSmelterVent (catches a
 * third of the flux). Both go on the side or back of a smeltery and face it; the smeltery does the work.
 */
public class BlockSmelterAttachment extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final Map<Direction, VoxelShape> shapes;

    /** @param shape for one that faces north */
    public BlockSmelterAttachment(VoxelShape shape, Properties properties) {
        super(properties);
        this.shapes = net.minecraft.world.phys.shapes.Shapes.rotateHorizontal(shape);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        BlockState smelter = context.getLevel().getBlockState(context.getClickedPos().relative(side.getOpposite()));
        return side.getAxis().isHorizontal() && smelter.getBlock() instanceof BlockSmelter && smelter.getValue(BlockSmelter.FACING) != side
                ? this.defaultBlockState().setValue(FACING, side.getOpposite()) : null;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes.get(state.getValue(FACING));
    }
}
