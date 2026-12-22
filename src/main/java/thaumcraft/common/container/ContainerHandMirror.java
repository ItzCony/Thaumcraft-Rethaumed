package thaumcraft.common.container;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.common.items.tools.ItemHandMirror;
import thaumcraft.init.ModMenus;

/** Port of 1.12.2 ContainerHandMirror: one slot, and what lands in it is gone through the mirror. */
public class ContainerHandMirror extends AbstractContainerMenu {
    private final SimpleContainer input = new SimpleContainer(1);
    private final ItemStack mirror;

    public ContainerHandMirror(int containerId, Inventory inventory) {
        this(containerId, inventory, ItemStack.EMPTY);
    }

    public ContainerHandMirror(int containerId, Inventory inventory, ItemStack mirror) {
        super(ModMenus.HAND_MIRROR.get(), containerId);
        this.mirror = mirror;
        this.addSlot(new Slot(this.input, 0, 80, 24) {
            @Override
            public void setChanged() {
                super.setChanged();
                ContainerHandMirror.this.send(inventory.player);
            }
        });
        this.addStandardInventorySlots(inventory, 8, 84);
    }

    private void send(Player player) {
        ItemStack stack = this.input.getItem(0);
        if (!stack.isEmpty() && player instanceof ServerPlayer server && ItemHandMirror.transport(this.mirror, stack, server)) {
            this.input.setItem(0, ItemStack.EMPTY);
        }
    }

    /** Hand mirrors stay where they are, the one in use above all. */
    @Override
    public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
        boolean onMirror = this.isValidSlotIndex(slotIndex) && slotIndex >= 0 && this.getSlot(slotIndex).getItem().getItem() instanceof ItemHandMirror;
        // 1.12 switched the number keys off, so there is nothing to swap
        if (!onMirror && input != ContainerInput.SWAP) {
            super.clicked(slotIndex, button, input, player);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.getSlot(slotIndex);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty() || stack.getItem() instanceof ItemHandMirror) {
            return ItemStack.EMPTY;
        }
        ItemStack clicked = stack.copy();
        if (!(slotIndex == 0 ? this.moveItemStackTo(stack, 1, this.slots.size(), true) : this.moveItemStackTo(stack, 0, 1, false))) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return clicked;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.clearContainer(player, this.input);
    }
}
