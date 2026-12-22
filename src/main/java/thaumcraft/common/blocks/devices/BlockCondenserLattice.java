package thaumcraft.common.blocks.devices;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.tiles.devices.TileCondenser;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 BlockCondenserLattice, clean or clogged: falls off when nothing leads to a condenser. */
public class BlockCondenserLattice extends Block {
    private final Function<BlockState, VoxelShape> shapes;

    public BlockCondenserLattice(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any();
        for (Direction side : Direction.values()) {
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), false);
        }
        this.registerDefaultState(state);
        this.shapes = this.getShapeForEachState(BlockCondenserLattice::shape);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        PipeBlock.PROPERTY_BY_DIRECTION.values().forEach(builder::add);
    }

    private static VoxelShape shape(BlockState state) {
        return Block.box(low(state, Direction.WEST), low(state, Direction.DOWN), low(state, Direction.NORTH),
                16 - low(state, Direction.EAST), 16 - low(state, Direction.UP), 16 - low(state, Direction.SOUTH));
    }

    private static int low(BlockState state, Direction side) {
        return state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side)) ? 0 : 5;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes.apply(state);
    }

    // ---- connections

    private static boolean connects(BlockState neighbour, Direction side) {
        return neighbour.getBlock() instanceof BlockCondenserLattice || side == Direction.DOWN && neighbour.is(ModBlocks.CONDENSER);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState();
        for (Direction side : Direction.values()) {
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side),
                    connects(context.getLevel().getBlockState(context.getClickedPos().relative(side)), side));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
            BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        return state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction), connects(neighbourState, direction));
    }

    // ---- the way to the condenser

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) {
            this.triggerUpdate(level, pos);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (block instanceof BlockCondenserLattice || block == ModBlocks.CONDENSER.get()) {
            this.triggerUpdate(level, pos);
        }
    }

    /** Before the block is gone; the condenser looks at the lattice in its next tick. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            findCondenser(level, pos, new HashSet<>());
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    private void triggerUpdate(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return;
        }
        BlockPos condenser = findCondenser(level, pos, new HashSet<>());
        if (condenser == null || condenser.distSqr(pos) > TileCondenser.RANGE_SQR) {
            dropResources(this.defaultBlockState(), level, pos);
            level.removeBlock(pos, false);
        }
    }

    /** 1.12 processUpdate: the first condenser on the way, which then has to count its lattice again. */
    private static @Nullable BlockPos findCondenser(Level level, BlockPos pos, Set<BlockPos> history) {
        history.add(pos);
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            if (history.contains(next)) {
                continue;
            }
            BlockState state = level.getBlockState(next);
            if (state.getBlock() instanceof BlockCondenserLattice) {
                BlockPos found = findCondenser(level, next, history);
                if (found != null) {
                    return found;
                }
            } else if (connects(state, side)) {
                if (level.getBlockEntity(next) instanceof TileCondenser condenser) {
                    condenser.recount();
                }
                return next;
            }
        }
        return null;
    }

    // ---- cleaning

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!state.is(ModBlocks.CONDENSER_LATTICE_DIRTY) || !stack.is(ModItems.FILTER)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            RandomSource random = level.getRandom();
            stack.shrink(1);
            if (random.nextBoolean()) {
                Direction side = hit.getDirection();
                level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5F + side.getStepX() / 3.0F, pos.getY() + 0.5F,
                        pos.getZ() + 0.5F + side.getStepZ() / 3.0F, ModItems.CRYSTAL_ESSENCE.get().makeStack(Aspect.FLUX)));
            }
            BlockPedestal.playPickup(level, pos, 1.6F);
            level.setBlock(pos, ModBlocks.CONDENSER_LATTICE.get().withPropertiesOf(state), Block.UPDATE_ALL);
        }
        return InteractionResult.SUCCESS;
    }
}
