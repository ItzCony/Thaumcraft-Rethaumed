package thaumcraft.common.container;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.common.tiles.crafting.TileThaumatorium;
import thaumcraft.init.ModMenus;

/** Port of 1.12.2 ContainerThaumatorium. Recipes are chosen with a SelectThaumatoriumRecipePayload. */
public class ContainerThaumatorium extends AbstractContainerMenu {
    private static final int INV_START = 1;
    private static final int HOTBAR_START = INV_START + 27;
    private static final int INV_END = HOTBAR_START + 9;

    public final TileThaumatorium thaumatorium;

    public ContainerThaumatorium(int containerId, Inventory inventory, RegistryFriendlyByteBuf extra) {
        this(containerId, inventory, (TileThaumatorium) inventory.player.level().getBlockEntity(extra.readBlockPos()));
    }

    public ContainerThaumatorium(int containerId, Inventory inventory, TileThaumatorium thaumatorium) {
        super(ModMenus.THAUMATORIUM.get(), containerId);
        this.thaumatorium = thaumatorium;
        this.addSlot(new Slot(thaumatorium, 0, 55, 24));
        this.addStandardInventorySlots(inventory, 8, 135);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.getSlot(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack clicked = stack.copy();
        boolean moved = slotIndex < INV_START ? this.moveItemStackTo(stack, INV_START, INV_END, false)
                : this.moveItemStackTo(stack, 0, INV_START, false)
                        || (slotIndex < HOTBAR_START ? this.moveItemStackTo(stack, HOTBAR_START, INV_END, false)
                                : this.moveItemStackTo(stack, INV_START, HOTBAR_START, false));
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == clicked.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return clicked;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.thaumatorium.stillValid(player);
    }
}
