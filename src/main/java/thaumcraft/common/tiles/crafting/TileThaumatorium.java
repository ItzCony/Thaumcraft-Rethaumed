package thaumcraft.common.tiles.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.ticks.ContainerSingleItem;
import net.neoforged.neoforge.event.EventHooks;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.crafting.BlockThaumatorium;
import thaumcraft.common.blocks.devices.BlockBrainBox;
import thaumcraft.common.container.ContainerThaumatorium;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;

/**
 * Port of 1.12.2 TileThaumatorium: an automatic crucible. Draws the essentia of the chosen recipes from tubes, one
 * aspect after another, and wastes none of it. Mnemonic matrices on its sides let it remember more recipes.
 */
public class TileThaumatorium extends TileThaumcraft
        implements IAspectContainer, IEssentiaTransport, ContainerSingleItem.BlockContainerSingleItem, MenuProvider {
    private static final int SUCTION = 128;
    private static final int VENT_TICKS = 7;

    /** A recipe to make, and who chose it: the one who is credited with the crafting. */
    public record Order(ResourceKey<Recipe<?>> recipe, UUID player) {
        private static final Codec<Order> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceKey.codec(Registries.RECIPE).fieldOf("recipe").forGetter(Order::recipe),
                UUIDUtil.CODEC.fieldOf("player").forGetter(Order::player)).apply(i, Order::new));
    }

    public AspectList essentia = new AspectList();
    public final List<Order> orders = new ArrayList<>();
    public int maxRecipes = 1;
    private ItemStack item = ItemStack.EMPTY;
    private int currentCraft = -1;
    private @Nullable CrucibleRecipe currentRecipe;
    private @Nullable Aspect currentSuction;
    private int counter;
    private boolean heated;
    /** Client: ticks that it still steams. */
    private int venting;

    public TileThaumatorium(BlockPos pos, BlockState state) {
        super(ModBlockEntities.THAUMATORIUM.get(), pos, state);
    }

    private Direction facing() {
        return this.getBlockState().getValue(BlockThaumatorium.FACING);
    }

    // ------------------------------------------------------------------ crafting

    public static void clientTick(Level level, BlockPos pos, BlockState state, TileThaumatorium tile) {
        if (tile.venting <= 0) {
            return;
        }
        tile.venting--;
        RandomSource random = level.getRandom();
        Direction facing = tile.facing();
        FXDispatcher.INSTANCE.drawVentParticles(
                pos.getX() + 0.6 - random.nextFloat() * 0.2 + facing.getStepX() / 2.0,
                pos.getY() + 0.6 - random.nextFloat() * 0.2,
                pos.getZ() + 0.6 - random.nextFloat() * 0.2 + facing.getStepZ() / 2.0,
                facing.getStepX() / 4.0 + 0.1 - random.nextFloat() * 0.2,
                0.1 - random.nextFloat() * 0.2,
                facing.getStepZ() / 4.0 + 0.1 - random.nextFloat() * 0.2, 0xFFFFFF);
    }

    /** 1.12 steamed on this event too, but nothing ever sent it. */
    @Override
    public boolean triggerEvent(int id, int value) {
        this.venting = VENT_TICKS;
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileThaumatorium tile) {
        if (tile.counter % 40 == 0) {
            tile.heated = level.getBlockState(pos.below(2)).is(TileCrucible.HEAT_SOURCES);
            tile.countMatrices();
        }
        tile.counter++;
        if (tile.heated && tile.counter % 5 == 0 && !tile.orders.isEmpty() && !tile.isPowered()) {
            tile.work();
        }
    }

    private void work() {
        if (this.item.isEmpty()) {
            this.currentSuction = null;
            return;
        }
        if (this.currentCraft < 0 || this.currentCraft >= this.orders.size() || this.currentRecipe == null
                || !this.currentRecipe.catalyst().test(this.item)) {
            for (int i = 0; i < this.orders.size(); i++) {
                CrucibleRecipe recipe = this.recipe(this.orders.get(i));
                if (recipe != null && recipe.catalyst().test(this.item)) {
                    this.currentCraft = i;
                    this.currentRecipe = recipe;
                    break;
                }
            }
        }
        if (this.currentCraft < 0 || this.currentCraft >= this.orders.size() || this.currentRecipe == null) {
            return;
        }
        this.currentSuction = null;
        for (Aspect aspect : this.currentRecipe.aspects().getAspectsSortedByName()) {
            if (this.essentia.getAmount(aspect) < this.currentRecipe.aspects().getAmount(aspect)) {
                this.currentSuction = aspect;
                this.fill();
                return;
            }
        }
        this.completeRecipe();
    }

    private @Nullable CrucibleRecipe recipe(Order order) {
        return ((ServerLevel) this.level).recipeAccess().byKey(order.recipe()).map(RecipeHolder::value)
                .map(recipe -> recipe instanceof CrucibleRecipe crucible ? crucible : null).orElse(null);
    }

    private void completeRecipe() {
        if (!this.currentRecipe.matches(new CrucibleRecipe.Input(this.item, this.essentia), this.level)) {
            return;
        }
        this.item.shrink(1);
        this.essentia = new AspectList();
        ItemStack result = this.currentRecipe.getRecipeOutput();
        Player player = this.level.getPlayerByUUID(this.orders.get(this.currentCraft).player());
        if (player != null) {
            EventHooks.firePlayerCraftingEvent(player, result, new SimpleContainer(this.item.copy()));
        }
        InventoryUtils.ejectStackAt(this.level, this.worldPosition, this.facing(), result);
        this.level.playSound(null, this.worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.25F,
                2.6F + (this.level.getRandom().nextFloat() - this.level.getRandom().nextFloat()) * 0.8F);
        this.level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), 0, 0);
        this.currentCraft = -1;
        this.sync();
    }

    private void fill() {
        for (int y = 0; y <= 1; y++) {
            for (Direction dir : Direction.values()) {
                if (dir == this.facing() || dir == Direction.DOWN || y == 0 && dir == Direction.UP) {
                    continue;
                }
                IEssentiaTransport ic = IEssentiaTransport.connectable(this.level, this.worldPosition.above(y), dir);
                if (ic != null && ic.getEssentiaAmount(dir.getOpposite()) > 0 && ic.getSuctionAmount(dir.getOpposite()) < SUCTION
                        && SUCTION >= ic.getMinimumSuction()) {
                    int taken = ic.takeEssentia(this.currentSuction, 1, dir.getOpposite());
                    if (taken > 0) {
                        this.addToContainer(this.currentSuction, taken);
                        return;
                    }
                }
            }
        }
    }

    private boolean isPowered() {
        return this.level.hasNeighborSignal(this.worldPosition) || this.level.hasNeighborSignal(this.worldPosition.below())
                || this.level.hasNeighborSignal(this.worldPosition.above());
    }

    /** One recipe, and two more for every mnemonic matrix. */
    private void countMatrices() {
        int max = 1;
        for (int y = 0; y <= 1; y++) {
            for (Direction dir : Direction.values()) {
                BlockState side = this.level.getBlockState(this.worldPosition.above(y).relative(dir));
                if (dir != Direction.DOWN && dir != this.facing() && side.is(ModBlocks.BRAIN_BOX) && side.getValue(BlockBrainBox.FACING) == dir.getOpposite()) {
                    max += 2;
                }
            }
        }
        if (max != this.maxRecipes) {
            this.maxRecipes = max;
            while (this.orders.size() > max) {
                this.orders.removeLast();
            }
            this.sync();
        }
    }

    // ------------------------------------------------------------------ choosing recipes

    public boolean isOrdered(ResourceKey<Recipe<?>> recipe) {
        return this.orders.stream().anyMatch(order -> order.recipe().equals(recipe));
    }

    /** The recipes to choose from: the chosen ones, and what the player knows to make of the item inside. By name. */
    public List<RecipeHolder<CrucibleRecipe>> choices(Collection<RecipeHolder<CrucibleRecipe>> all, Player player) {
        return all.stream().filter(holder -> this.isOrdered(holder.id()) || this.isChoice(holder.value(), player))
                .sorted(Comparator.comparing(holder -> holder.value().getRecipeOutput().getHoverName().getString())).toList();
    }

    private boolean isChoice(CrucibleRecipe recipe, Player player) {
        return !this.item.isEmpty() && recipe.catalyst().test(this.item) && ThaumcraftCapabilities.knowsResearchStrict(player, recipe.research());
    }

    /** Takes a recipe on, or off when it was on. */
    public void toggleOrder(ResourceKey<Recipe<?>> id, Player player) {
        if (this.orders.removeIf(order -> order.recipe().equals(id))) {
            this.currentCraft = -1;
            this.sync();
            return;
        }
        Order order = new Order(id, player.getUUID());
        CrucibleRecipe recipe = this.recipe(order);
        if (recipe != null && this.orders.size() < this.maxRecipes && this.isChoice(recipe, player)) {
            this.orders.add(order);
            this.sync();
        }
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ContainerThaumatorium(containerId, inventory, this);
    }

    // ------------------------------------------------------------------ item

    @Override
    public BlockEntity getContainerBlockEntity() {
        return this;
    }

    @Override
    public ItemStack getTheItem() {
        return this.item;
    }

    @Override
    public ItemStack splitTheItem(int count) {
        ItemStack split = this.item.split(count);
        this.sync();
        return split;
    }

    @Override
    public void setTheItem(ItemStack stack) {
        this.item = stack;
        this.sync();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    // ------------------------------------------------------------------ essentia

    @Override
    public AspectList getAspects() {
        return this.essentia;
    }

    @Override
    public void setAspects(AspectList aspects) {
        this.essentia = aspects;
    }

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return true;
    }

    /** Only what the current recipe still needs. */
    @Override
    public int addToContainer(Aspect tag, int amount) {
        int missing = this.currentRecipe == null ? 0 : this.currentRecipe.aspects().getAmount(tag) - this.essentia.getAmount(tag);
        if (missing <= 0) {
            return amount;
        }
        int added = Math.min(missing, amount);
        this.essentia.add(tag, added);
        this.sync();
        return amount - added;
    }

    @Override
    public boolean takeFromContainer(@Nullable Aspect tag, int amount) {
        if (tag == null || this.essentia.getAmount(tag) < amount) {
            return false;
        }
        this.essentia.remove(tag, amount);
        this.sync();
        return true;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        return this.essentia.getAmount(tag) >= amount;
    }

    @Override
    public int containerContains(Aspect tag) {
        return this.essentia.getAmount(tag);
    }

    @Override
    public boolean isConnectable(Direction face) {
        return face != this.facing();
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return face != this.facing();
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return false;
    }

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {
        this.currentSuction = aspect;
    }

    @Override
    public @Nullable Aspect getSuctionType(@Nullable Direction face) {
        return this.currentSuction;
    }

    @Override
    public int getSuctionAmount(@Nullable Direction face) {
        return this.currentSuction == null ? 0 : SUCTION;
    }

    @Override
    public int takeEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        return 0;
    }

    @Override
    public int addEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        return aspect != null && this.canInputFrom(face) ? amount - this.addToContainer(aspect, amount) : 0;
    }

    /** What is inside is not for tubes. */
    @Override
    public @Nullable Aspect getEssentiaType(@Nullable Direction face) {
        return null;
    }

    @Override
    public int getEssentiaAmount(@Nullable Direction face) {
        return 0;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("item", ItemStack.OPTIONAL_CODEC, this.item);
        output.store("Aspects", AspectList.CODEC, this.essentia);
        output.putInt("maxrec", this.maxRecipes);
        output.store("recipes", Order.CODEC.listOf(), this.orders);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.item = input.read("item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.essentia = input.read("Aspects", AspectList.CODEC).orElseGet(AspectList::new);
        this.maxRecipes = input.getIntOr("maxrec", 1);
        this.orders.clear();
        this.orders.addAll(input.read("recipes", Order.CODEC.listOf()).orElse(List.of()));
    }
}
