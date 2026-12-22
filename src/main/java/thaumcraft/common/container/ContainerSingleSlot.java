package thaumcraft.common.container;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** What 1.12.2 ContainerSpa and ContainerPotionSprayer have in common: one slot for what the tile accepts. */
public abstract class ContainerSingleSlot<T extends Container> extends AbstractContainerMenu {
    public final T tile;

    protected ContainerSingleSlot(MenuType<?> type, int containerId, Inventory inventory, T tile, int x, int y, int inventoryX, int inventoryY) {
        super(type, containerId);
        this.tile = tile;
        this.addSlot(new Slot(tile, 0, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return tile.canPlaceItem(0, stack);
            }
        });
        this.addStandardInventorySlots(inventory, inventoryX, inventoryY);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (slotIndex == 0 ? !this.moveItemStackTo(stack, 1, this.slots.size(), true) : !this.moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.tile.stillValid(player);
    }
}
