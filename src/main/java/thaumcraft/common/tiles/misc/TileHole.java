package thaumcraft.common.tiles.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.items.casters.foci.FocusEffectRift;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 TileHole (and TileMemory): makes the hole 3x3 wide and deeper, and puts the old block back in the end. */
public class TileHole extends BlockEntity {
    private BlockState oldBlock = Blocks.AIR.defaultBlockState();
    private int countdown;
    private int countdownMax = 120;
    private int count;
    private @Nullable Direction direction;

    public TileHole(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOLE.get(), pos, state);
    }

    /** See {@link FocusEffectRift#createHole}. */
    public void open(BlockState oldBlock, @Nullable Direction direction, int count, int ticks) {
        this.oldBlock = oldBlock;
        this.direction = direction;
        this.count = count;
        this.countdownMax = ticks;
        this.setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileHole tile) {
        if (tile.countdown == 0 && tile.count > 1 && tile.direction != null) {
            Direction.Axis axis = tile.direction.getAxis();
            for (BlockPos beside : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (axis.choose(beside.getX() - pos.getX(), beside.getY() - pos.getY(), beside.getZ() - pos.getZ()) == 0 && !beside.equals(pos)) {
                    FocusEffectRift.createHole(level, beside.immutable(), null, 1, tile.countdownMax);
                }
            }
            FocusEffectRift.createHole(level, pos.relative(tile.direction.getOpposite()), tile.direction, tile.count - 1, tile.countdownMax);
        }
        if (++tile.countdown % 20 == 0) {
            tile.setChanged();
        }
        if (tile.countdown >= tile.countdownMax) {
            level.setBlock(pos, tile.oldBlock, Block.UPDATE_ALL);
            // the connections of a fence were not part of the state in 1.12
            BlockState connected = Block.updateFromNeighbourShapes(tile.oldBlock, level, pos);
            if (connected.is(tile.oldBlock.getBlock())) {
                level.setBlock(pos, connected, Block.UPDATE_ALL);
            }
        }
    }

    /** Sparkles along the edges of the hole. */
    public static void clientTick(Level level, BlockPos pos, BlockState state, TileHole tile) {
        for (int i = 0; i < 2; i++) {
            for (Direction open : Direction.values()) {
                BlockState beside = level.getBlockState(pos.relative(open));
                if (beside.is(ModBlocks.HOLE) || beside.isSolidRender()) {
                    continue;
                }
                for (Direction wall : Direction.values()) {
                    if (open.getAxis() != wall.getAxis() && (level.getBlockState(pos.relative(wall)).isSolidRender()
                            || level.getBlockState(pos.relative(open).relative(wall)).isSolidRender())) {
                        RandomSource random = level.getRandom();
                        FXDispatcher.INSTANCE.sparkle(pos.getX() + along(open.getStepX() + wall.getStepX(), random),
                                pos.getY() + along(open.getStepY() + wall.getStepY(), random),
                                pos.getZ() + along(open.getStepZ() + wall.getStepZ(), random), 0.25F, 0.25F, 1.0F);
                    }
                }
            }
        }
    }

    /** At one end of the block, or anywhere when neither side says which. */
    private static float along(int step, RandomSource random) {
        return step == 0 ? random.nextFloat() : 0.5F + 0.5F * step;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("oldblock", BlockState.CODEC, this.oldBlock);
        output.putInt("countdown", this.countdown);
        output.putInt("countdownmax", this.countdownMax);
        output.putInt("count", this.count);
        output.storeNullable("direction", Direction.CODEC, this.direction);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.oldBlock = input.read("oldblock", BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
        this.countdown = input.getIntOr("countdown", 0);
        this.countdownMax = input.getIntOr("countdownmax", 0);
        this.count = input.getIntOr("count", 0);
        this.direction = input.read("direction", Direction.CODEC).orElse(null);
    }
}
