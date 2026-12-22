package thaumcraft.common.tiles.devices;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileWaterJug: makes water out of vis and pours it into the tanks and cauldrons within two blocks. */
public class TileWaterJug extends TileThaumcraft {
    public static final int CAPACITY = 1000;
    /** Also a third of a cauldron. */
    public static final int BOTTLE = 333;
    private static final int DROP = 25;
    /** 5x5 places on three levels. */
    private static final int ZONES = 75;
    private static final int WATER_COLOR = 2650102;

    public final FluidStacksResourceHandler tank = new FluidStacksResourceHandler(1, CAPACITY) {
        @Override
        public boolean isValid(int index, FluidResource resource) {
            return resource.is(Fluids.WATER);
        }

        /** The client only needs to know whether it is full. */
        @Override
        protected void onContentsChanged(int index, FluidStack previous) {
            TileWaterJug.this.setChanged();
            if (TileWaterJug.this.level != null && previous.getAmount() >= CAPACITY != TileWaterJug.this.isFull()) {
                TileWaterJug.this.sync();
            }
        }
    };
    /** The place looked at last. */
    private int zone;
    /** The places that take water. */
    private final List<Integer> handlers = new ArrayList<>();
    private int counter;
    /** Client only: where the water flows, and for how long. */
    private int target;
    private int flow;

    public TileWaterJug(BlockPos pos, BlockState state) {
        super(ModBlockEntities.EVERFULL_URN.get(), pos, state);
    }

    public int getWater() {
        return this.tank.getAmountAsInt(0);
    }

    public boolean isFull() {
        return this.getWater() >= CAPACITY;
    }

    private void setWater(int amount) {
        this.tank.set(0, amount <= 0 ? FluidResource.EMPTY : FluidResource.of(Fluids.WATER), Math.clamp(amount, 0, CAPACITY));
    }

    public void drain(int amount) {
        this.setWater(this.getWater() - amount);
    }

    private BlockPos at(int zone) {
        return this.worldPosition.offset(zone / 5 % 5 - 2, zone / 25 % 3 - 1, zone % 5 - 2);
    }

    private static boolean isCauldron(BlockState state) {
        return state.is(Blocks.CAULDRON) || state.is(Blocks.WATER_CAULDRON);
    }

    /** What takes water drop by drop; not another urn. */
    private static ResourceHandler<FluidResource> tankAt(Level level, BlockPos pos) {
        return isCauldron(level.getBlockState(pos)) || level.getBlockEntity(pos) instanceof TileWaterJug ? null
                : level.getCapability(Capabilities.Fluid.BLOCK, pos, Direction.UP);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TileWaterJug tile) {
        tile.counter++;
        if (tile.flow > 0) {
            if (tile.flow % 5 == 0) {
                FXDispatcher.INSTANCE.waterTrailFx(pos, tile.at(tile.target), tile.counter, WATER_COLOR, 0.1F);
            }
            tile.flow--;
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileWaterJug tile) {
        if (++tile.counter % 5 != 0) {
            return;
        }
        // 1.12 counted on and so listed the same places again and again
        tile.zone = (tile.zone + 1) % ZONES;
        BlockPos next = tile.at(tile.zone);
        if ((isCauldron(level.getBlockState(next)) || tankAt(level, next) != null) && !tile.handlers.contains(tile.zone)) {
            tile.handlers.add(tile.zone);
            tile.setChanged();
        }
        tile.pour(level);

        int missing = CAPACITY - tile.getWater();
        if (missing > 0) {
            float vis = AuraHelper.drainVis(level, pos, Math.min(missing / (float) CAPACITY, 0.1F), false);
            int made = (int) (CAPACITY * vis);
            if (made > 0) {
                tile.setWater(tile.getWater() + made);
            }
        }
    }

    /** A drop into the first tank that takes it, and a third into each cauldron on the way there. */
    private void pour(Level level) {
        int i = 0;
        while (i < this.handlers.size() && this.getWater() >= DROP) {
            int place = this.handlers.get(i);
            BlockPos pos = this.at(place);
            BlockState state = level.getBlockState(pos);
            ResourceHandler<FluidResource> other = tankAt(level, pos);
            if (other != null) {
                int poured;
                try (Transaction transaction = Transaction.openRoot()) {
                    poured = other.insert(FluidResource.of(Fluids.WATER), DROP, transaction);
                    transaction.commit();
                }
                if (poured > 0) {
                    this.drain(poured);
                    this.showFlow(level, place);
                    break;
                }
            } else if (!isCauldron(state) || this.getWater() < BOTTLE) {
                this.handlers.remove(i);
                this.setChanged();
                continue;
            } else if (state.is(Blocks.CAULDRON) || state.getValue(LayeredCauldronBlock.LEVEL) < LayeredCauldronBlock.MAX_FILL_LEVEL) {
                level.setBlock(pos, state.is(Blocks.CAULDRON) ? Blocks.WATER_CAULDRON.defaultBlockState()
                        : state.cycle(LayeredCauldronBlock.LEVEL), Block.UPDATE_ALL);
                this.showFlow(level, place);
                this.drain(BOTTLE);
            }
            i++;
        }
    }

    private void showFlow(Level level, int place) {
        level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), 1, place);
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        if (id != 1) {
            return super.triggerEvent(id, value);
        }
        this.target = value;
        this.flow = 5;
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Water", this.getWater());
        output.putIntArray("handlers", this.handlers.stream().mapToInt(Integer::intValue).toArray());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.setWater(input.getIntOr("Water", 0));
        this.handlers.clear();
        input.getIntArray("handlers").ifPresent(all -> {
            for (int place : all) {
                this.handlers.add(place);
            }
        });
    }
}
