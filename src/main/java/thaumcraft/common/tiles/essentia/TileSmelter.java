package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.blocks.essentia.BlockSmelter;
import thaumcraft.common.container.ContainerSmelter;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModItems;

/**
 * Port of 1.12.2 TileSmelter: burns fuel to melt items down into essentia, which then drips into the alembics on top.
 * TODO(tubes): bellows (faster smelting), slurry pumps (alembics at the sides) and venting ports (catch the flux).
 */
public class TileSmelter extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int MAX_VIS = 256;
    private static final int[] SLOTS_BOTTOM = {1};
    private static final int[] SLOTS_TOP = {};
    private static final int[] SLOTS_SIDES = {0};

    public AspectList aspects = new AspectList();
    private NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private int furnaceBurnTime;
    private int currentItemBurnTime;
    private int furnaceCookTime;
    private int smeltTime = 100;
    /** Alumentum as fuel makes the essentia drip faster. */
    private boolean speedBoost;
    private int count;

    /** Cook time, burn time, burn time of the current fuel, stored essentia, time to smelt the current item. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int id) {
            return switch (id) {
                case 0 -> TileSmelter.this.furnaceCookTime;
                case 1 -> TileSmelter.this.furnaceBurnTime;
                case 2 -> TileSmelter.this.currentItemBurnTime;
                case 3 -> TileSmelter.this.aspects.visSize();
                default -> TileSmelter.this.smeltTime;
            };
        }

        @Override
        public void set(int id, int value) {}

        @Override
        public int getCount() {
            return ContainerSmelter.DATA_COUNT;
        }
    };

    public TileSmelter(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SMELTER.get(), pos, state);
    }

    // ------------------------------------------------------------------ ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileSmelter tile) {
        BlockSmelter smelter = (BlockSmelter) state.getBlock();
        boolean changed = false;
        if (tile.furnaceBurnTime > 0 && --tile.furnaceBurnTime == 0) {
            changed = true;
        }

        int speed = tile.speedBoost ? (int) (smelter.speed * 0.8) : smelter.speed;
        if (++tile.count % speed == 0) {
            for (Aspect aspect : tile.aspects.getAspects()) {
                if (TileAlembic.processAlembics(level, pos, aspect)) {
                    tile.aspects.remove(aspect, 1);
                    changed = true;
                    break;
                }
            }
        }

        boolean canSmelt = tile.canSmelt();
        if (tile.furnaceBurnTime == 0) {
            if (canSmelt) {
                changed |= tile.burnFuel(level);
            }

            boolean burning = tile.furnaceBurnTime > 0;
            if (state.getValue(BlockSmelter.ENABLED) != burning) {
                state = state.setValue(BlockSmelter.ENABLED, burning);
                level.setBlockAndUpdate(pos, state);
            }
        }

        if (state.getValue(BlockSmelter.ENABLED) && canSmelt) {
            if (++tile.furnaceCookTime >= tile.smeltTime) {
                tile.furnaceCookTime = 0;
                tile.smeltItem(level, smelter.efficiency);
                changed = true;
            }
        } else {
            tile.furnaceCookTime = 0;
        }

        if (changed) {
            tile.setChanged();
        }
    }

    private boolean burnFuel(Level level) {
        ItemStack fuel = this.items.get(1);
        this.currentItemBurnTime = this.furnaceBurnTime = burnTime(level, fuel);
        if (this.furnaceBurnTime <= 0) {
            return false;
        }

        this.speedBoost = fuel.is(ModItems.ALUMENTUM);
        ItemStackTemplate remainder = fuel.getCraftingRemainder();
        fuel.shrink(1);
        if (fuel.isEmpty()) {
            this.items.set(1, remainder == null ? ItemStack.EMPTY : remainder.create());
        }

        return true;
    }

    private boolean canSmelt() {
        AspectList al = ThaumcraftCraftingManager.getObjectTags(this.items.get(0));
        if (al == null || al.size() == 0 || al.visSize() > MAX_VIS - this.aspects.visSize()) {
            return false;
        }

        this.smeltTime = al.visSize() * 2;
        return true;
    }

    /** Every point has a chance to turn into flux instead, a flux point an even bigger one. */
    private void smeltItem(Level level, float efficiency) {
        AspectList al = ThaumcraftCraftingManager.getObjectTags(this.items.get(0));
        int flux = 0;
        for (Aspect aspect : al.getAspects()) {
            float keep = aspect == Aspect.FLUX ? efficiency * 0.66F : efficiency;
            int left = 0;
            for (int q = al.getAmount(aspect); q > 0; q--) {
                if (level.getRandom().nextFloat() > keep) {
                    flux++;
                } else {
                    left++;
                }
            }

            if (left > 0) {
                this.aspects.add(aspect, left);
            }
        }

        if (flux > 0) {
            AuraHelper.polluteAura(level, this.worldPosition, flux, true);
        }

        this.items.get(0).shrink(1);
    }

    public static int burnTime(Level level, ItemStack stack) {
        return stack.getBurnTime(RecipeType.SMELTING, level.fuelValues());
    }

    /** What is still inside goes into the aura as flux; the items drop. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level instanceof ServerLevel && this.aspects.visSize() > 0) {
            AuraHelper.polluteAura(this.level, pos, this.aspects.visSize(), true);
        }
    }

    // ------------------------------------------------------------------ inventory

    @Override
    protected Component getDefaultName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new ContainerSmelter(containerId, inventory, this, this.data);
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == 0) {
            AspectList al = ThaumcraftCraftingManager.getObjectTags(stack);
            return al != null && al.size() > 0;
        }

        return this.level != null && burnTime(this.level, stack) > 0;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? SLOTS_BOTTOM : side == Direction.UP ? SLOTS_TOP : SLOTS_SIDES;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return side != Direction.UP && this.canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != Direction.UP || slot != 1 || stack.is(Items.BUCKET);
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, this.items);
        output.putInt("BurnTime", this.furnaceBurnTime);
        output.putInt("CurrentBurnTime", this.currentItemBurnTime);
        output.putInt("CookTime", this.furnaceCookTime);
        output.putBoolean("speedBoost", this.speedBoost);
        output.store("Aspects", AspectList.CODEC, this.aspects);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.items = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, this.items);
        this.furnaceBurnTime = input.getIntOr("BurnTime", 0);
        this.currentItemBurnTime = input.getIntOr("CurrentBurnTime", 0);
        this.furnaceCookTime = input.getIntOr("CookTime", 0);
        this.speedBoost = input.getBooleanOr("speedBoost", false);
        this.aspects = input.read("Aspects", AspectList.CODEC).orElseGet(AspectList::new);
    }
}
