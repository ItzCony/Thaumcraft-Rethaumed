package thaumcraft.common.container;

import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.items.casters.ItemFocusPouch;
import thaumcraft.init.ModMenus;

/** Port of 1.12.2 ContainerFocusPouch: the pouch in the main hand, which stays there. */
public class ContainerFocusPouch extends AbstractContainerMenu {
    private static final int SIZE = ItemFocusPouch.SLOTS;

    private final SimpleContainer input = new SimpleContainer(SIZE) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }
    };
    private final int blockSlot;

    public ContainerFocusPouch(int containerId, Inventory inventory) {
        super(ModMenus.FOCUS_POUCH.get(), containerId);
        this.blockSlot = inventory.getSelectedSlot() + SIZE + 27;
        ItemStack pouch = inventory.getSelectedItem();
        NonNullList<ItemStack> foci = ItemFocusPouch.getInventory(pouch);
        for (int i = 0; i < SIZE; i++) {
            this.input.setItem(i, foci.get(i));
            this.addSlot(new Slot(this.input, i, 37 + i % 6 * 18, 51 + i / 6 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof ItemFocus;
                }

                @Override
                public void setChanged() {
                    super.setChanged();
                    if (!inventory.player.level().isClientSide()) {
                        ItemFocusPouch.setInventory(pouch, ContainerFocusPouch.this.input.getItems());
                    }
                }
            });
        }
        this.addStandardInventorySlots(inventory, 8, 151);
    }

    @Override
    public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
        // 1.12 switched the number keys off, so there is nothing to swap
        if (slotIndex != this.blockSlot && input != ContainerInput.SWAP) {
            super.clicked(slotIndex, button, input, player);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.getSlot(slotIndex);
        if (slotIndex == this.blockSlot || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (slotIndex < SIZE ? !this.moveItemStackTo(stack, SIZE, this.slots.size(), true)
                : !(stack.getItem() instanceof ItemFocus) || !this.moveItemStackTo(stack, 0, SIZE, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY, before);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.getSlot(this.blockSlot).getItem().getItem() instanceof ItemFocusPouch;
    }
}
