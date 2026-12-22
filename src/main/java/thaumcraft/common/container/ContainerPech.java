package thaumcraft.common.container;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.common.entities.ai.pech.AIPechItemEntityGoto;
import thaumcraft.common.entities.monster.EntityPech;
import thaumcraft.common.entities.monster.PechTrades;
import thaumcraft.init.ModMenus;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 ContainerPech and InventoryPech: one thing goes in, up to four come out. */
public class ContainerPech extends AbstractContainerMenu {
    public static final int BUTTON_TRADE = 0;
    private static final int SIZE = 5;
    private final EntityPech pech;
    private final Player player;
    private final SimpleContainer inventory = new SimpleContainer(SIZE);

    public ContainerPech(int containerId, Inventory inventory, RegistryFriendlyByteBuf extra) {
        this(containerId, inventory, (EntityPech) inventory.player.level().getEntity(extra.readVarInt()));
    }

    public ContainerPech(int containerId, Inventory inventory, EntityPech pech) {
        super(ModMenus.PECH.get(), containerId);
        this.pech = pech;
        this.player = inventory.player;
        pech.trading = true;
        this.addSlot(new Slot(this.inventory, 0, 36, 29));
        for (int i = 0; i < SIZE - 1; i++) {
            this.addSlot(new Slot(this.inventory, 1 + i, 106 + 18 * (i % 2), 20 + 18 * (i / 2)) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        this.addStandardInventorySlots(inventory, 8, 84);
    }

    /** Whether the pech would take what is offered; everything from before has to be taken out first. */
    public boolean canTrade() {
        for (int i = 1; i < SIZE; i++) {
            if (!this.inventory.getItem(i).isEmpty()) {
                return false;
            }
        }
        return EntityPech.isValued(this.inventory.getItem(0));
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != BUTTON_TRADE) {
            return false;
        }
        if (!this.player.level().isClientSide() && this.canTrade()) {
            this.trade(this.pech.getRandom());
        }
        return true;
    }

    private void trade(RandomSource random) {
        int value = EntityPech.getValue(this.inventory.getItem(0));
        if (random.nextInt(100) <= value / 2) {
            this.pech.setTamed(false);
            this.pech.playSound(ModSounds.PECH_TRADE.get(), 0.4F, 1.0F);
        }
        if (random.nextInt(5) == 0) {
            value += random.nextInt(3);
        } else if (random.nextBoolean()) {
            value -= random.nextInt(3);
        }
        List<PechTrades.Trade> trades = PechTrades.of(this.pech.getPechType(), this.player.registryAccess());
        while (value > 0) {
            int worth = Math.min(5, Math.max((value + 1) / 2, random.nextInt(value) + 1));
            value -= worth;
            List<ItemStack> pack = this.pech.loot.getItems().stream().filter(stack -> !stack.isEmpty()).toList();
            if (worth == 1 && random.nextBoolean() && !pack.isEmpty()) {
                this.give(pack.get(random.nextInt(pack.size())).split(1));
            } else if (worth < 4 || !random.nextBoolean()) {
                List<PechTrades.Trade> choices = trades.stream().filter(trade -> trade.value() == worth).toList();
                if (!choices.isEmpty()) { // TODO(gear): the mage has nothing for 4 yet
                    ItemStack result = choices.get(random.nextInt(choices.size())).result().copy();
                    result.onCraftedBy(this.player, 0);
                    this.give(result);
                }
            }
        }
        this.inventory.removeItem(0, 1);
    }

    /** sic: what was added to a stack goes into the next empty slot as well, and only the item was compared. */
    private void give(ItemStack stack) {
        for (int i = 1; i < SIZE; i++) {
            ItemStack there = this.inventory.getItem(i);
            if (there.isEmpty()) {
                this.inventory.setItem(i, stack);
                break;
            }
            if (ItemStack.isSameItem(there, stack) && there.getCount() + stack.getCount() < there.getMaxStackSize()) {
                there.grow(stack.getCount());
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return this.pech.isTamed();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (slotIndex < SIZE ? !this.moveItemStackTo(stack, SIZE, this.slots.size(), true) : !this.moveItemStackTo(stack, 0, 1, true)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == before.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.pech.trading = false;
        if (!player.level().isClientSide()) {
            for (int i = 0; i < SIZE; i++) {
                ItemEntity dropped = player.drop(this.inventory.removeItemNoUpdate(i), false);
                if (dropped != null) {
                    dropped.getPersistentData().putBoolean(AIPechItemEntityGoto.PECH_DROP, true);
                }
            }
        }
    }
}
