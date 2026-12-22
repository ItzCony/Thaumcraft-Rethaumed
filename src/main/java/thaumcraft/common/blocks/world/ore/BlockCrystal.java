package thaumcraft.common.blocks.world.ore;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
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
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aura.AuraHelper;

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

    public final Aspect aspect;

    public BlockCrystal(Aspect aspect, Properties properties) {
        super(properties);
        this.aspect = aspect;
        BlockState def = stateDefinition.any().setValue(SIZE, 0).setValue(GENERATION, 1);
        for (BooleanProperty p : FACES.values()) {
            def = def.setValue(p, false);
        }
        registerDefaultState(def);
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

    // ---------------------------------------------------------------- growth

    private static final int THRESHOLD = 10;

    /** The state for {@code pos} with a cluster on every rock face around it. */
    public BlockState stateFor(LevelReader level, BlockPos pos, int size, int generation) {
        return withFaces(defaultBlockState().setValue(SIZE, size).setValue(GENERATION, generation), level, pos);
    }

    /** 1.12 spreadCrystal / world generation: air or a replaceable block, no liquid, next to rock. */
    public boolean canGrowInto(LevelReader level, BlockPos pos) {
        BlockState there = level.getBlockState(pos);
        return there.canBeReplaced() && there.getFluidState().isEmpty() && canSurvive(defaultBlockState(), level, pos);
    }

    /** 1.12 updateTick: grows and spreads on a rich aura, feeds itself back into a drained one. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int generation = getGeneration(state);
        if (random.nextInt(3 + generation) != 0) return;
        int growth = getGrowth(state);
        float available = this.aspect == Aspect.FLUX ? AuraHelper.getFlux(level, pos) : AuraHelper.getVis(level, pos);
        if (available <= THRESHOLD) {
            if (growth > 0) {
                level.setBlockAndUpdate(pos, state.setValue(SIZE, growth - 1));
                giveBack(level, pos);
            } else if (touchesSameCrystal(level, pos)) {
                level.removeBlock(pos, false);
                giveBack(level, pos);
            }
        } else if (available > AuraHelper.getAuraBase(level, pos) + THRESHOLD) {
            if (growth < 3 && growth < 5 - generation + pos.asLong() % 3L) {
                if (drain(level, pos)) {
                    level.setBlockAndUpdate(pos, state.setValue(SIZE, growth + 1));
                }
            } else if (generation < 4) {
                BlockPos target = pos.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
                if (!target.equals(pos) && random.nextInt(16) == 0 && canGrowInto(level, target) && drain(level, pos)) {
                    int next = random.nextInt(6) == 0 ? generation : generation + 1;
                    level.setBlockAndUpdate(target, stateFor(level, target, 0, next));
                }
            }
        }
    }

    /** Vitium lives on flux, the six primal crystals on vis. */
    private boolean drain(ServerLevel level, BlockPos pos) {
        return (this.aspect == Aspect.FLUX ? AuraHelper.drainFlux(level, pos, THRESHOLD, false)
                : AuraHelper.drainVis(level, pos, THRESHOLD, false)) > 0.0F;
    }

    private void giveBack(ServerLevel level, BlockPos pos) {
        if (this.aspect == Aspect.FLUX) {
            AuraHelper.polluteAura(level, pos, THRESHOLD, false);
        } else {
            AuraHelper.addVis(level, pos, THRESHOLD);
        }
    }

    /** The last spike only dissolves next to another crystal of its kind, so a vein never dies out. */
    private boolean touchesSameCrystal(LevelReader level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (level.getBlockState(pos.relative(d)).is(this)) return true;
        }
        return false;
    }
}
