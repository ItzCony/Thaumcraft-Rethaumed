package thaumcraft.common.tiles.devices;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.devices.BlockInfernalFurnace;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModDataMaps;

/** Port of 1.12.2 TileInfernalFurnace: smelts without fuel, faster with vis and bellows, and yields a bonus now and then. */
public class TileInfernalFurnace extends TileThaumcraft {
    private static final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> SMELTING = RecipeManager.createCheck(RecipeType.SMELTING);

    public final ItemStacksResourceHandler items = new ItemStacksResourceHandler(32) {
        @Override
        protected void onContentsChanged(int index, ItemStack previous) {
            TileInfernalFurnace.this.setChanged();
        }
    };
    /** From above things only go in. */
    public final ResourceHandler<ItemResource> input = new DelegatingResourceHandler<>(this.items) {
        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public int extract(ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }
    };
    public int cookTime;
    public int maxCookTime;
    /** Items left to smelt at the speed that vis gives. */
    public int speedyTime;

    public TileInfernalFurnace(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INFERNAL_FURNACE.get(), pos, state);
    }

    private ItemStack stack(int slot) {
        return ItemUtil.getStack(this.items, slot);
    }

    private static Optional<RecipeHolder<SmeltingRecipe>> recipe(ServerLevel level, ItemStack stack) {
        return stack.isEmpty() ? Optional.empty() : SMELTING.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    /** Where the products come out. */
    private Direction front() {
        return this.getBlockState().getValue(BlockInfernalFurnace.FACING).getOpposite();
    }

    /** Runs on the server. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileInfernalFurnace tile) {
        tile.serverTick((ServerLevel) level);
    }

    private void serverTick(ServerLevel level) {
        boolean cooked = false;
        if (this.cookTime > 0) {
            this.cookTime--;
            cooked = true;
        }
        if (this.maxCookTime <= 0) {
            this.maxCookTime = this.calcCookTime(level);
        }
        this.cookTime = Math.min(this.cookTime, this.maxCookTime);
        if (this.cookTime <= 0 && cooked) {
            this.smeltFirst(level);
        }
        if (this.speedyTime <= 0) {
            this.speedyTime = (int) AuraHelper.drainVis(level, this.worldPosition, 20.0F, false);
        }
        if (this.cookTime == 0 && !cooked) {
            for (int slot = 0; slot < this.items.size(); slot++) {
                if (recipe(level, this.stack(slot)).isPresent()) {
                    this.maxCookTime = this.calcCookTime(level);
                    this.cookTime = this.maxCookTime;
                    break;
                }
            }
        }
        if (cooked || this.cookTime > 0) {
            this.setChanged();
        }
    }

    private void smeltFirst(ServerLevel level) {
        for (int slot = 0; slot < this.items.size(); slot++) {
            ItemStack stack = this.stack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            Optional<RecipeHolder<SmeltingRecipe>> recipe = recipe(level, stack);
            ItemStack result = recipe.map(r -> r.value().assemble(new SingleRecipeInput(stack))).orElse(ItemStack.EMPTY);
            if (result.isEmpty()) {
                this.items.set(slot, ItemResource.EMPTY, 0); // a hopper may have brought anything
                continue;
            }
            if (this.speedyTime > 0) {
                this.speedyTime--;
            }
            this.ejectItem(level, result, stack, recipe.get().value().experience());
            level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), 3, 0);
            if (level.getRandom().nextInt(20) == 0) {
                AuraHelper.polluteAura(level, this.worldPosition.relative(this.front()), 1.0F, true);
            }
            this.items.set(slot, this.items.getResource(slot), stack.getCount() - 1);
            break;
        }
    }

    private int getBellows(Level level) {
        return Math.min(4, TileBellows.getBellows(level, this.worldPosition, 2, Direction.DOWN, Direction.NORTH, Direction.SOUTH,
                Direction.WEST, Direction.EAST));
    }

    private int calcCookTime(Level level) {
        int bellows = this.getBellows(level);
        if (bellows > 0) {
            bellows = (20 - (bellows - 1)) * bellows;
        }
        return Math.max(10, (this.speedyTime > 0 ? 80 : 140) - bellows);
    }

    /** What does not fit stays; what cannot be smelted is gone. */
    public ItemStack addItemsToInventory(ItemStack stack) {
        return this.level instanceof ServerLevel server && recipe(server, stack).isPresent()
                ? ItemUtil.insertItemReturnRemaining(this.items, stack, false, null) : ItemStack.EMPTY;
    }

    private void ejectItem(ServerLevel level, ItemStack result, ItemStack source, float experience) {
        List<ItemStack> out = new ArrayList<>();
        out.add(result);
        int tries = this.getBellows(level) + 1;
        for (int i = 0; i < tries; i++) {
            out.addAll(this.getSmeltingBonus(source));
        }
        Direction front = this.front();
        int count = result.getCount();
        for (ItemStack stack : out) {
            InventoryUtils.ejectStackAt(level, this.worldPosition, front, stack);
        }

        RandomSource random = level.getRandom();
        if (experience == 0.0F) {
            count = 0;
        } else if (experience < 1.0F) {
            float total = count * experience;
            count = Mth.floor(total);
            if (count < Mth.ceil(total) && random.nextFloat() < total - count) {
                count++;
            }
        }
        while (count > 0) {
            int value = ExperienceOrb.getExperienceValue(count);
            count -= value;
            ExperienceOrb orb = new ExperienceOrb(level, this.worldPosition.getX() + 0.5 + front.getStepX() * 1.2,
                    this.worldPosition.getY() + 0.4, this.worldPosition.getZ() + 0.5 + front.getStepZ() * 1.2, value);
            orb.setDeltaMovement(push(front.getStepX(), random), 0.0, push(front.getStepZ(), random));
            level.addFreshEntity(orb);
        }
    }

    private static float push(int step, RandomSource random) {
        return step == 0 ? (random.nextFloat() - random.nextFloat()) * 0.025F : step * 0.13F;
    }

    private List<ItemStack> getSmeltingBonus(ItemStack source) {
        List<ItemStack> out = new ArrayList<>();
        List<ModDataMaps.SmeltingBonus> all = source.typeHolder().getData(ModDataMaps.SMELTING_BONUS);
        if (all != null) {
            for (ModDataMaps.SmeltingBonus bonus : all) {
                if (this.level.getRandom().nextFloat() <= bonus.chance()) {
                    out.add(bonus.result().create());
                }
            }
        }
        return out;
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        if (id != 3) {
            return super.triggerEvent(id, value);
        }
        if (this.level.isClientSide()) {
            Direction front = this.front();
            for (int i = 0; i < 5; i++) {
                FXDispatcher.INSTANCE.furnaceLavaFx(this.worldPosition, front);
                this.level.playLocalSound(this.worldPosition, SoundEvents.LAVA_POP, SoundSource.BLOCKS,
                        0.1F + this.level.getRandom().nextFloat() * 0.1F, 0.9F + this.level.getRandom().nextFloat() * 0.15F, false);
            }
        }
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        this.items.serialize(output);
        output.putInt("CookTime", this.cookTime);
        output.putInt("SpeedyTime", this.speedyTime);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.items.deserialize(input);
        this.cookTime = input.getIntOr("CookTime", 0);
        this.speedyTime = input.getIntOr("SpeedyTime", 0);
    }
}
