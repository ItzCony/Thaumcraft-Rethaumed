package thaumcraft.common.container;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.init.ModMenus;

/** Port of 1.12.2 ContainerVoidSiphon: one slot to take void seeds from. */
public class ContainerVoidSiphon extends AbstractContainerMenu {
    private final Container siphon;

    public ContainerVoidSiphon(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(1));
    }

    public ContainerVoidSiphon(int containerId, Inventory inventory, Container siphon) {
        super(ModMenus.VOID_SIPHON.get(), containerId);
        this.siphon = siphon;
        this.addSlot(new Slot(siphon, 0, 80, 32) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        this.addStandardInventorySlots(inventory, 8, 84);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (slotIndex != 0 || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack moved = stack.copy();
        if (!this.moveItemStackTo(stack, 1, this.slots.size(), true)) {
            return ItemStack.EMPTY;
        }
        slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return moved;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.siphon.stillValid(player);
    }
}
