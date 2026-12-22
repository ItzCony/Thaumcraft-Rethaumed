package thaumcraft.common.tiles.devices;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.lib.events.ServerTasks;
import thaumcraft.common.lib.network.fx.BlockMistPayload;
import thaumcraft.common.lib.utils.CropUtils;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileLampGrowth: one herba gives the plants around it twenty extra ticks to grow. */
public class TileLampGrowth extends TileLampEssentia {
    private static final int MAX_CHARGES = 20;
    private static final int RANGE = 6;
    private static final int MIST = 0x40FF40;

    /** One herba in store. */
    private boolean reserve;
    /** The columns still to look at, by their top. */
    private final List<BlockPos> checklist = new ArrayList<>();
    private @Nullable BlockPos last;
    private @Nullable BlockState lastState;

    public TileLampGrowth(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAMP_GROWTH.get(), Aspect.PLANT, -1, pos, state);
    }

    @Override
    protected int suction() {
        return this.reserve && this.charges > 0 ? 0 : 128;
    }

    @Override
    public void tick(ServerLevel level) {
        boolean powered = level.hasNeighborSignal(this.worldPosition);
        if (this.charges <= 0) {
            if (this.reserve || this.drawEssentia()) {
                this.reserve = false;
                this.charges = MAX_CHARGES;
                this.sync();
            }
            if (this.charges <= 0) {
                this.setLit(false);
            } else if (!powered) {
                this.setLit(true);
            }
        }
        if (!this.reserve && this.drawEssentia()) {
            this.reserve = true;
            this.setChanged();
        }
        if (this.charges == 0) {
            this.charges = -1;
            this.sync();
        }
        if (!powered && this.charges > 0) {
            this.updatePlant(level);
        }
    }

    /** Looks down one column a tick, and gives the first plant in it a tick to grow. */
    private void updatePlant(ServerLevel level) {
        if (this.last != null && level.getBlockState(this.last) != this.lastState) {
            PacketDistributor.sendToPlayersNear(level, null, this.last.getX(), this.last.getY(), this.last.getZ(), 32.0,
                    new BlockMistPayload(this.last, MIST));
            this.lastState = level.getBlockState(this.last);
        }
        if (this.checklist.isEmpty()) {
            for (int x = -RANGE; x <= RANGE; x++) {
                for (int z = -RANGE; z <= RANGE; z++) {
                    this.checklist.add(this.worldPosition.offset(x, RANGE, z));
                }
            }
            Util.shuffle(this.checklist, level.getRandom());
        }
        BlockPos top = this.checklist.removeFirst();
        for (int y = 0; y <= RANGE * 2; y++) {
            BlockPos pos = top.below(y);
            if (!level.isEmptyBlock(pos) && CropUtils.isPlant(level, pos) && this.worldPosition.distSqr(pos) < RANGE * RANGE
                    && !CropUtils.isGrownCrop(level, pos) && CropUtils.doesLampGrow(level, pos)) {
                this.charges--;
                this.setChanged();
                this.last = pos;
                this.lastState = level.getBlockState(pos);
                BlockState plant = this.lastState;
                // 1.12 scheduled a block update, which was the same as a random tick
                ServerTasks.schedule(level, 1, () -> {
                    BlockState state = level.getBlockState(pos);
                    if (state.is(plant.getBlock()) && state.isRandomlyTicking()) {
                        state.randomTick(level, pos, level.getRandom());
                    }
                });
                return;
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("reserve", this.reserve);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.reserve = input.getBooleanOr("reserve", false);
    }
}
