package thaumcraft.common.blocks.devices;

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.crafting.IInfusionStabiliser;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.tiles.devices.TileStabilizer;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 BlockInlay: carries the charge of a stabilizer to the pedestals, which pass it on as well. */
public class BlockInlay extends Block implements IInfusionStabiliser {
    /** 1.12 EnumAttachPosition: {@link #EXT} reaches under a stabilizer. */
    public enum Attachment implements StringRepresentable {
        SIDE("side"), NONE("none"), EXT("ext");

        private final String name;

        Attachment(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public static final Map<Direction, EnumProperty<Attachment>> SIDES = ImmutableMap.of(
            Direction.NORTH, EnumProperty.create("north", Attachment.class),
            Direction.EAST, EnumProperty.create("east", Attachment.class),
            Direction.SOUTH, EnumProperty.create("south", Attachment.class),
            Direction.WEST, EnumProperty.create("west", Attachment.class));
    public static final IntegerProperty CHARGE = IntegerProperty.create("charge", 0, 15);

    private final Function<BlockState, VoxelShape> shapes;

    public BlockInlay(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(CHARGE, 0);
        for (EnumProperty<Attachment> side : SIDES.values()) {
            state = state.setValue(side, Attachment.NONE);
        }
        this.registerDefaultState(state);
        this.shapes = this.getShapeForEachState(BlockInlay::shape);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        SIDES.values().forEach(builder::add);
        builder.add(CHARGE);
    }

    private static VoxelShape shape(BlockState state) {
        return Block.box(reaches(state, Direction.WEST) ? 0 : 3, 0, reaches(state, Direction.NORTH) ? 0 : 3,
                reaches(state, Direction.EAST) ? 16 : 13, 1, reaches(state, Direction.SOUTH) ? 16 : 13);
    }

    /** A single connection makes a straight line. */
    private static boolean reaches(BlockState state, Direction side) {
        if (state.getValue(SIDES.get(side)) != Attachment.NONE) {
            return true;
        }
        return state.getValue(SIDES.get(side.getOpposite())) != Attachment.NONE
                && state.getValue(SIDES.get(side.getClockWise())) == Attachment.NONE
                && state.getValue(SIDES.get(side.getCounterClockWise())) == Attachment.NONE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes.apply(state);
    }

    // ---- connections

    private static boolean isCharged(BlockState state) {
        return state.getBlock() instanceof BlockInlay || state.getBlock() instanceof BlockPedestal;
    }

    private static Attachment attachment(BlockState neighbour) {
        return isCharged(neighbour) ? Attachment.SIDE : neighbour.is(ModBlocks.STABILIZER) ? Attachment.EXT : Attachment.NONE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            state = state.setValue(SIDES.get(side), attachment(context.getLevel().getBlockState(context.getClickedPos().relative(side))));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
            BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        return direction.getAxis().isVertical() ? state : state.setValue(SIDES.get(direction), attachment(neighbourState));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState rotated = state;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            rotated = rotated.setValue(SIDES.get(rotation.rotate(side)), state.getValue(SIDES.get(side)));
        }
        return rotated;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState mirrored = state;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            mirrored = mirrored.setValue(SIDES.get(mirror.mirror(side)), state.getValue(SIDES.get(side)));
        }
        return mirrored;
    }

    /** 1.12 isTopSolid. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.isFaceSturdy(level, pos.below(), Direction.UP) || below.is(Blocks.HOPPER);
    }

    // ---- charge

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) {
            onAdded(level, pos, state);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        onRemoved(level, pos, state);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.isClientSide()) {
            return;
        }
        if (this.canSurvive(state, level, pos)) {
            updateCharge(level, pos, state);
        } else {
            dropResources(state, level, pos);
            level.removeBlock(pos, false);
        }
    }

    static void onAdded(Level level, BlockPos pos, BlockState state) {
        if (!level.isClientSide()) {
            updateCharge(level, pos, state);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                notifyAround(level, pos.relative(side));
            }
        }
    }

    static void onRemoved(Level level, BlockPos pos, BlockState state) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            level.updateNeighborsAt(pos.relative(side), state.getBlock());
        }
        onAdded(level, pos, state);
    }

    private static void notifyAround(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (isCharged(state)) {
            level.updateNeighborsAt(pos, state.getBlock());
            for (Direction side : Direction.Plane.HORIZONTAL) {
                level.updateNeighborsAt(pos.relative(side), state.getBlock());
            }
        }
    }

    /** 1.12 updateSurroundingInlay: like redstone dust, the charge is that of the strongest neighbour less one, or that of a stabilizer. */
    static void updateCharge(Level level, BlockPos pos, BlockState state) {
        int source = 0;
        int neighbour = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            source = source > 0 ? source : energyAt(level, pos.relative(side));
            neighbour = Math.max(neighbour, chargeAt(level, pos.relative(side)));
        }
        int charge = Math.max(chargeAt(level, pos), source);
        charge = Math.max(source, neighbour > charge ? neighbour - 1 : Math.max(0, charge - 1));
        if (charge == state.getValue(CHARGE)) {
            return;
        }
        if (level.getBlockState(pos) == state) {
            level.setBlock(pos, state.setValue(CHARGE, charge), Block.UPDATE_CLIENTS);
        }
        Block block = level.getBlockState(pos).getBlock();
        level.updateNeighborsAt(pos, block);
        for (Direction side : Direction.values()) {
            level.updateNeighborsAt(pos.relative(side), block);
        }
    }

    private static int chargeAt(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).getValueOrElse(CHARGE, 0);
    }

    /** 1.12 getSourceStrengthAt. */
    private static int energyAt(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TileStabilizer stabilizer ? stabilizer.getEnergy() : 0;
    }

    /** 1.12 TilePedestal.seekSourceRecursive: follows the rising charge to a stabilizer that has at least 5 left. */
    public static @Nullable BlockPos findStabilizer(BlockGetter level, BlockPos pos) {
        int charge = chargeAt(level, pos);
        for (int i = 0; charge > 0 && i < 4; i++) {
            BlockPos next = pos.relative(Direction.from2DDataValue(i));
            if (energyAt(level, next) >= 5) {
                return next;
            }
            BlockPos found = chargeAt(level, next) > charge ? findStabilizer(level, next) : null;
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    // ---- infusion

    @Override
    public float getStabilizationAmount(Level level, BlockPos pos) {
        return 0.025F;
    }

    // ---- client

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int charge = state.getValue(CHARGE);
        if (charge > 0 && random.nextInt(20 - charge) == 0) {
            Direction side = Direction.from2DDataValue(random.nextInt(4));
            if (state.getValue(SIDES.get(side)) != Attachment.NONE) {
                double speedX = side.getStepX() / 70.0 * (1.0 - random.nextFloat() * 0.1);
                double speedZ = side.getStepZ() / 70.0 * (1.0 - random.nextFloat() * 0.1);
                float red = Mth.nextInt(random, 150, 200) / 255.0F;
                float green = Mth.nextInt(random, 0, 200) / 255.0F;
                FXDispatcher.INSTANCE.drawLineSparkle(random, pos.getX() + 0.5 + random.nextGaussian() * 0.08, pos.getY() + 0.025F,
                        pos.getZ() + 0.5 + random.nextGaussian() * 0.08, speedX, 0.0, speedZ, 0.33F, red, green, green / 2.0F, 0, 1.0F, 0.0F, 16);
            }
        }
    }

    /** 1.12 colorMultiplier, also that of the stabilizer. */
    public static int color(int charge) {
        int shade = (int) ((charge == 0 ? 0.3F : charge / 15.0F * 0.5F + 0.5F) * 255.0F);
        return ARGB.color(shade, shade, shade);
    }
}
