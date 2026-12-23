package thaumcraft.common.tiles.crafting;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.api.golems.IGolemProperties;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.container.ContainerGolemBuilder;
import thaumcraft.common.golems.GolemProperties;
import thaumcraft.common.golems.ItemGolemPlacer;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.tiles.TileSingleItem;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 TileGolemBuilder: the golem press, which needs machina for each thing that goes into a golem. */
public class TileGolemBuilder extends TileSingleItem implements IEssentiaTransport, MenuProvider {
    private static final long NONE = -1L;
    private static final int PRESSED = 90;
    private static final int STEAM_COLOR = 0xAAAAAA;
    private long golem = NONE;
    /** The machina that is still missing. */
    public int cost;
    public int maxCost;
    private boolean bufferedEssentia;
    private int ticks;
    /** Client: how far down the press is, the sine of so many degrees. */
    public int press;

    public TileGolemBuilder(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GOLEM_BUILDER.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileGolemBuilder tile) {
        if (++tile.ticks % 5 != 0 || tile.golem == NONE) {
            return;
        }
        if (tile.isWorking() && (tile.bufferedEssentia || tile.drawEssentia())) {
            tile.bufferedEssentia = false;
            tile.cost--;
            tile.setChanged();
        }
        // it waits until there is room; 1.12 lost the golem
        if (tile.cost <= 0 && tile.hasRoomFor(tile.golem)) {
            ItemStack made = tile.getTheItem().isEmpty() ? placer(tile.golem) : tile.getTheItem().copyWithCount(tile.getTheItem().getCount() + 1);
            tile.golem = NONE;
            tile.setTheItem(made);
            tile.sync();
            level.playSound(null, pos, ModSounds.WAND.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TileGolemBuilder tile) {
        RandomSource random = level.getRandom();
        if (tile.press < PRESSED && tile.isWorking()) { // 1.12 stood still for the plainest golem
            tile.press += 6;
            if (tile.press >= 60) {
                tile.hiss(0.66F);
                tile.steam(16);
            }
        }
        if (tile.press >= PRESSED && random.nextInt(8) == 0) {
            tile.steam(1);
            tile.hiss(0.1F);
        }
        if (tile.press > 0 && (tile.cost <= 0 || tile.golem == NONE)) {
            if (tile.press >= PRESSED) {
                tile.steam(10);
            }
            tile.press -= 3;
        }
    }

    private void hiss(float volume) {
        this.level.playLocalSound(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5,
                SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, volume, 1.0F + this.level.getRandom().nextFloat() * 0.1F, false);
    }

    private void steam(int count) {
        RandomSource random = this.level.getRandom();
        for (int i = 0; i < count; i++) {
            FXDispatcher.INSTANCE.drawVentParticles(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1, this.worldPosition.getZ() + 0.5,
                    random.nextGaussian() * 0.1, 0.0, random.nextGaussian() * 0.1, STEAM_COLOR);
        }
    }

    /** Whether there is a golem in it, also a finished one that finds no room. */
    public boolean isBusy() {
        return this.golem != NONE;
    }

    private boolean isWorking() {
        return this.cost > 0 && this.golem >= 0L;
    }

    // ------------------------------------------------------------ orders

    /** Which of the components the blocks around have, a bit for each. */
    public int checkCraft(long golem) {
        List<ItemStack> components = GolemProperties.fromLong(golem).generateComponents();
        int found = 0;
        for (int i = 0; i < components.size(); i++) {
            if (InventoryUtils.checkAdjacentChests(this.level, this.worldPosition, components.get(i))) {
                found |= 1 << i;
            }
        }
        return found;
    }

    /** Takes the components from the blocks around or the player. */
    public boolean startCraft(long golem, Player player) {
        if (this.isBusy()) {
            return false;
        }
        IGolemProperties properties = GolemProperties.fromLong(golem);
        List<ItemStack> components = properties.generateComponents();
        if (!this.hasRoomFor(golem)
                || !InventoryUtils.consumeItemsFromAdjacentInventoryOrPlayer(this.level, this.worldPosition, player, components)) {
            this.cost = 0;
            this.golem = NONE;
            return false;
        }
        this.golem = golem;
        this.cost = getCost(properties, components);
        this.maxCost = this.cost;
        this.sync();
        this.level.playSound(null, this.worldPosition, ModSounds.WAND.get(), SoundSource.BLOCKS, 0.25F, 1.0F);
        return true;
    }

    public static int getCost(IGolemProperties properties, List<ItemStack> components) {
        return properties.getTraits().size() * 2 + components.stream().mapToInt(ItemStack::getCount).sum();
    }

    private static ItemStack placer(long golem) {
        return ItemGolemPlacer.make(GolemProperties.fromLong(golem));
    }

    private boolean hasRoomFor(long golem) {
        ItemStack stack = this.getTheItem();
        return stack.isEmpty() || stack.getCount() < stack.getMaxStackSize() && ItemStack.isSameItemSameComponents(stack, placer(golem));
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof ItemGolemPlacer;
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ContainerGolemBuilder(containerId, inventory, this);
    }

    // ------------------------------------------------------------ essentia

    private boolean drawEssentia() {
        for (Direction side : Direction.values()) {
            IEssentiaTransport source = IEssentiaTransport.connectable(this.level, this.worldPosition, side);
            if (source != null) {
                Direction back = side.getOpposite();
                if (!source.canOutputTo(back)) {
                    continue; // 1.12 gave up on the others as well
                }
                if (source.getSuctionAmount(back) < this.getSuctionAmount(side) && source.takeEssentia(Aspect.MECHANISM, 1, back) == 1) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean isConnectable(Direction face) {
        return face != Direction.UP;
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return this.isConnectable(face);
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return false;
    }

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {}

    @Override
    public @Nullable Aspect getSuctionType(@Nullable Direction face) {
        return Aspect.MECHANISM;
    }

    @Override
    public int getSuctionAmount(@Nullable Direction face) {
        return this.isWorking() ? 128 : 0;
    }

    @Override
    public @Nullable Aspect getEssentiaType(@Nullable Direction face) {
        return null;
    }

    @Override
    public int getEssentiaAmount(@Nullable Direction face) {
        return 0;
    }

    @Override
    public int takeEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        return 0;
    }

    @Override
    public int addEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        if (this.bufferedEssentia || !this.isWorking() || aspect != Aspect.MECHANISM) {
            return 0;
        }
        this.bufferedEssentia = true;
        return 1;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    // ------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("golem", this.golem);
        output.putInt("cost", this.cost);
        output.putInt("mcost", this.maxCost);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.golem = input.getLongOr("golem", NONE);
        this.cost = input.getIntOr("cost", 0);
        this.maxCost = input.getIntOr("mcost", 0);
    }
}
