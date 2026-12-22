package thaumcraft.common.tiles.crafting;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.blocks.crafting.BlockPatternCrafter;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 TilePatternCrafter: once a second crafts one kind of item from the inventory above into the one below.
 * One vis is enough for one recipe.
 */
public class TilePatternCrafter extends TileThaumcraft {
    /** The cells of the grid that each pattern fills. */
    private static final int[][] PATTERNS = {
            {0, 1, 2, 3, 4, 5, 6, 7, 8}, {0}, {0, 1}, {0, 3}, {0, 1, 3, 4}, {0, 1, 2}, {0, 3, 6}, {0, 1, 2, 3, 4, 5}, {0, 1, 3, 4, 6, 7},
            {0, 1, 2, 3, 5, 6, 7, 8}};

    /** Index of the pattern. */
    public int type;
    private float power;
    private int count;
    /** Client only: the gears. */
    public float rot;
    private float rp;
    private int rotTicks;

    public TilePatternCrafter(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PATTERN_CRAFTER.get(), pos, state);
        this.count = (int) (System.currentTimeMillis() % 20L); // not all of them at once
    }

    public void cycle() {
        this.type = (this.type + 1) % PATTERNS.length;
        this.sync();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TilePatternCrafter tile) {
        if (tile.rotTicks > 0) {
            tile.rotTicks--;
            if (tile.rotTicks % Math.floor(Math.max(1.0F, tile.rp)) == 0.0) {
                level.playLocalSound(pos, ModSounds.CLACK.get(), SoundSource.BLOCKS, 0.2F, 1.7F, false);
            }
            tile.rp++;
        } else {
            tile.rp *= 0.8F;
        }
        tile.rot += tile.rp;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TilePatternCrafter tile) {
        if (tile.count++ % 20 != 0 || !state.getValue(BlockPatternCrafter.ENABLED)) {
            return;
        }
        if (tile.power <= 0.0F) {
            tile.power += AuraHelper.drainVis(level, pos, 5.0F, false);
            tile.setChanged();
        }
        ResourceHandler<ItemResource> above = level.getCapability(Capabilities.Item.BLOCK, pos.above(), Direction.DOWN);
        ResourceHandler<ItemResource> below = level.getCapability(Capabilities.Item.BLOCK, pos.below(), Direction.UP);
        if (above == null || below == null || tile.power < 1.0F) {
            return;
        }
        for (int slot = 0; slot < above.size(); slot++) {
            ItemResource resource = above.getResource(slot);
            if (!resource.isEmpty() && craft((ServerLevel) level, above, below, resource.toStack(), PATTERNS[tile.type])) {
                level.blockEvent(pos, state.getBlock(), 1, 0);
                tile.power--;
                tile.setChanged();
                break;
            }
        }
    }

    /** All or nothing. */
    private static boolean craft(ServerLevel level, ResourceHandler<ItemResource> above, ResourceHandler<ItemResource> below, ItemStack stack,
            int[] pattern) {
        try (Transaction transaction = Transaction.openRoot()) {
            if (!take(above, stack, pattern.length, transaction)) {
                return false;
            }
            List<ItemStack> made = result(level, stack, pattern);
            if (made.isEmpty()) {
                return false;
            }
            for (ItemStack out : made) {
                if (below.insert(ItemResource.of(out), out.getCount(), transaction) < out.getCount()) {
                    return false;
                }
            }
            transaction.commit();
            return true;
        }
    }

    /** Also other items of the same material, as the ore dictionary had it. */
    private static boolean take(ResourceHandler<ItemResource> from, ItemStack wanted, int amount, Transaction transaction) {
        for (int slot = 0; slot < from.size() && amount > 0; slot++) {
            ItemResource resource = from.getResource(slot);
            if (!resource.isEmpty() && InventoryUtils.matches(resource.toStack(), wanted, true)) {
                amount -= from.extract(slot, resource, amount, transaction);
            }
        }
        return amount == 0;
    }

    /** The product first, then what the recipe leaves behind; empty when there is no such recipe. */
    private static List<ItemStack> result(ServerLevel level, ItemStack stack, int[] pattern) {
        NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int cell : pattern) {
            grid.set(cell, stack.copyWithCount(1));
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        Optional<RecipeHolder<CraftingRecipe>> recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
        ItemStack product = recipe.map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
        if (product.isEmpty()) {
            return List.of();
        }
        List<ItemStack> out = new ArrayList<>();
        out.add(product);
        recipe.get().value().getRemainingItems(input).stream().filter(s -> !s.isEmpty()).forEach(out::add);
        return out;
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        if (id != 1) {
            return super.triggerEvent(id, value);
        }
        if (this.level.isClientSide()) {
            this.rotTicks = 10;
        }
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("type", this.type);
        output.putFloat("power", this.power);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.type = Math.clamp(input.getIntOr("type", 0), 0, PATTERNS.length - 1);
        this.power = input.getFloatOr("power", 0.0F);
    }
}
