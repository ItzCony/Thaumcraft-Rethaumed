package thaumcraft.common.tiles.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.common.blocks.devices.BlockBellows;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.mixin.AbstractFurnaceAccessor;

/** Port of 1.12.2 TileBellows: speeds a furnace up by half; smelteries and buffers count the bellows around them. */
public class TileBellows extends TileThaumcraft {
    /** Client: how far the bag is open, 0.35 to 1. */
    public float inflation = 1.0F;
    private boolean inflating;
    private boolean firstRun = true;
    private int delay;

    public TileBellows(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BELLOWS.get(), pos, state);
    }

    /** Runs on both sides. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileBellows tile) {
        if (!state.getValue(BlockBellows.ENABLED)) {
            return;
        }
        if (level.isClientSide()) {
            tile.pump(level.getRandom());
        } else if (++tile.delay >= 2) {
            tile.delay = 0;
            if (level.getBlockEntity(pos.relative(state.getValue(BlockBellows.FACING))) instanceof AbstractFurnaceBlockEntity furnace) {
                AbstractFurnaceAccessor timer = (AbstractFurnaceAccessor) furnace;
                if (timer.getCookingTimer() > 0 && timer.getCookingTimer() < timer.getCookingTotalTime() - 1) {
                    timer.setCookingTimer(timer.getCookingTimer() + 1);
                }
            }
        }
    }

    private void pump(RandomSource random) {
        if (this.firstRun) {
            this.inflation = 0.35F + random.nextFloat() * 0.55F;
            this.firstRun = false;
        }
        if (this.inflation > 0.35F && !this.inflating) {
            this.inflation -= 0.075F;
        }
        if (this.inflation <= 0.35F && !this.inflating) {
            this.inflating = true;
        }
        if (this.inflation < 1.0F && this.inflating) {
            this.inflation += 0.025F;
        }
        if (this.inflation >= 1.0F && this.inflating) {
            this.inflating = false;
            this.level.playLocalSound(this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ(), SoundEvents.GHAST_SHOOT,
                    SoundSource.BLOCKS, 0.01F, 0.5F + (random.nextFloat() - random.nextFloat()) * 0.2F, false);
        }
    }

    /** How many working bellows blow at the block from the given sides. */
    public static int getBellows(Level level, BlockPos pos, Direction... directions) {
        return getBellows(level, pos, 1, directions);
    }

    /** @param distance how far the bellows are, for a device larger than a block */
    public static int getBellows(Level level, BlockPos pos, int distance, Direction... directions) {
        int bellows = 0;
        for (Direction dir : directions) {
            BlockState state = level.getBlockState(pos.relative(dir, distance));
            if (state.getBlock() instanceof BlockBellows && state.getValue(BlockBellows.FACING) == dir.getOpposite() && state.getValue(BlockBellows.ENABLED)) {
                bellows++;
            }
        }
        return bellows;
    }
}
