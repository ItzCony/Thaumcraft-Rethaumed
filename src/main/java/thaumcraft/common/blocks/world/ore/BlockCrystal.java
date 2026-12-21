package thaumcraft.common.blocks.world.ore;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Port of 1.12.2 BlockCrystal (vis crystal clusters). SIZE = number of spikes - 1, GENERATION = spread generation.
 * The six face flags were 1.12 unlisted (render-only) properties; here they are real state properties so the
 * multipart model can draw a cluster on every adjacent solid stone face.
 */
public class BlockCrystal extends Block {
    public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, 3);
    public static final IntegerProperty GENERATION = IntegerProperty.create("gen", 1, 4);
    private static final Map<Direction, BooleanProperty> FACES = PipeBlock.PROPERTY_BY_DIRECTION;
    private static final Map<Direction, VoxelShape> HALF = Map.of(
            Direction.UP, Block.box(0, 8, 0, 16, 16, 16),
            Direction.DOWN, Block.box(0, 0, 0, 16, 8, 16),
            Direction.NORTH, Block.box(0, 0, 0, 16, 16, 8),
            Direction.SOUTH, Block.box(0, 0, 8, 16, 16, 16),
            Direction.EAST, Block.box(8, 0, 0, 16, 16, 16),
            Direction.WEST, Block.box(0, 0, 0, 8, 16, 16));

    /** Aspect colour (RGB). TODO(aspects): replace with the Aspect once the aspect system is ported. */
    private final int color;

    public BlockCrystal(int color, Properties properties) {
        super(properties);
        this.color = color;
        BlockState def = stateDefinition.any().setValue(SIZE, 0).setValue(GENERATION, 1);
        for (BooleanProperty p : FACES.values()) {
            def = def.setValue(p, false);
        }
        registerDefaultState(def);
    }

    public int getColor() {
        return color;
    }

    public int getGrowth(BlockState state) {
        return state.getValue(SIZE);
    }

    public int getGeneration(BlockState state) {
        return state.getValue(GENERATION);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SIZE, GENERATION);
        FACES.values().forEach(builder::add);
    }

    /** 1.12 drawAt / BlockUtils.isBlockTouching(Material.ROCK, solid): a sturdy, pickaxe-mineable neighbour face. */
    private static boolean drawAt(BlockGetter level, BlockPos pos, Direction side) {
        BlockPos np = pos.relative(side);
        BlockState ns = level.getBlockState(np);
        return ns.is(BlockTags.MINEABLE_WITH_PICKAXE) && ns.isFaceSturdy(level, np, side.getOpposite());
    }

    private static BlockState withFaces(BlockState state, BlockGetter level, BlockPos pos) {
        for (Map.Entry<Direction, BooleanProperty> e : FACES.entrySet()) {
            state = state.setValue(e.getValue(), drawAt(level, pos, e.getKey()));
        }
        return state;
    }

    private static boolean attached(BlockState state) {
        for (BooleanProperty p : FACES.values()) {
            if (state.getValue(p)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = withFaces(defaultBlockState(), context.getLevel(), context.getClickedPos());
        return attached(state) ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (drawAt(level, pos, d)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        // all faces at once: /setblock and features start from a state with no face set and update one side at a time
        BlockState updated = withFaces(state, level, pos);
        // 1.12 neighborChanged: no longer touching rock -> break (updateOrDestroy drops the loot)
        return attached(updated) ? updated : Blocks.AIR.defaultBlockState();
    }

    /** 1.12 getBoundingBox: half block towards the single attached face, full block otherwise. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction only = null;
        for (Map.Entry<Direction, BooleanProperty> e : FACES.entrySet()) {
            if (state.getValue(e.getValue())) {
                if (only != null) {
                    return Shapes.block();
                }
                only = e.getKey();
            }
        }
        return only == null ? Shapes.block() : HALF.get(only);
    }

    // TODO(aura): 1.12 updateTick grew/spread crystals and drained/polluted the aura chunk.
    // TODO(aspects): drops were (SIZE + 1) vis crystals of this aspect (ThaumcraftApiHelper.makeCrystal).
}
