package thaumcraft.common.tiles.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.container.ContainerSpa;
import thaumcraft.common.items.consumables.ItemBathSalts;
import thaumcraft.common.tiles.TileSingleItem;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModFluids;

/** Port of 1.12.2 TileSpa: fills the 5x5 blocks above it with its fluid, or with purifying fluid out of water and bath salts. */
public class TileSpa extends TileSingleItem implements WorldlyContainer, MenuProvider {
    public static final int CAPACITY = 5000;
    private static final int BUCKET = 1000;
    private static final int RADIUS = 2;
    private static final int[] SLOTS = {0};

    public final FluidStacksResourceHandler tank = new FluidStacksResourceHandler(1, CAPACITY) {
        @Override
        protected void onContentsChanged(int index, FluidStack previous) {
            if (TileSpa.this.level != null && !TileSpa.this.level.isClientSide()) {
                TileSpa.this.sync();
            }
        }
    };
    private boolean mix = true;
    private int counter;

    public TileSpa(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPA.get(), pos, state);
    }

    public boolean getMix() {
        return this.mix;
    }

    public void toggleMix() {
        this.mix = !this.mix;
        this.sync();
    }

    /** Runs on the server. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileSpa tile) {
        if (tile.counter++ % 40 == 0 && !level.hasNeighborSignal(pos) && tile.hasIngredients()) {
            tile.pour(level, pos.above());
        }
    }

    private void pour(Level level, BlockPos above) {
        Fluid fluid = this.mix ? ModFluids.PURIFYING_FLUID.get() : this.tank.getResource(0).getFluid();
        BlockState source = fluid.defaultFluidState().createLegacyBlock();
        if (!level.getBlockState(above).equals(source)) {
            if (canPlace(level, above, source)) {
                this.place(level, above, source);
            }
            return;
        }
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                BlockPos pos = above.offset(x, 0, z);
                if (canPlace(level, pos, source) && isTouching(level, pos, source)) {
                    this.place(level, pos, source);
                    return;
                }
            }
        }
    }

    private void place(Level level, BlockPos pos, BlockState source) {
        if (this.mix) {
            this.splitTheItem(1);
        }
        int left = this.tank.getAmountAsInt(0) - BUCKET;
        this.tank.set(0, left == 0 ? FluidResource.EMPTY : this.tank.getResource(0), left);
        level.setBlockAndUpdate(pos, source);
    }

    private boolean hasIngredients() {
        FluidResource fluid = this.tank.getResource(0);
        if (this.tank.getAmountAsInt(0) < BUCKET) {
            return false;
        }
        return this.mix ? fluid.is(Fluids.WATER) && this.getTheItem().getItem() instanceof ItemBathSalts
                : !fluid.getFluid().defaultFluidState().createLegacyBlock().isAir();
    }

    private static boolean canPlace(Level level, BlockPos pos, BlockState source) {
        if (source.getFluidState().is(FluidTags.WATER) && level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) && state.canBeReplaced() && !state.equals(source);
    }

    private static boolean isTouching(Level level, BlockPos pos, BlockState source) {
        for (Direction side : Direction.values()) {
            if (level.getBlockState(pos.relative(side)).equals(source)) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- the bath salts

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof ItemBathSalts;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.UP ? new int[0] : SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return side != Direction.UP && this.canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != Direction.UP;
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ContainerSpa(containerId, inventory, this);
    }

    // ---------------------------------------------------------------- persistence

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("mix", this.mix);
        this.tank.serialize(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.mix = input.getBooleanOr("mix", true);
        this.tank.deserialize(input);
    }
}
