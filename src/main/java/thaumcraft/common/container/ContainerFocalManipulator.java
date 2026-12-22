package thaumcraft.common.container;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.tiles.crafting.TileFocalManipulator;
import thaumcraft.init.ModMenus;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 ContainerFocalManipulator. The plan comes with a FocusNodesPayload, its name with a FocusNamePayload. */
public class ContainerFocalManipulator extends AbstractContainerMenu {
    public static final int BUTTON_CRAFT = 0;
    private static final int INV_START = 1;
    private static final int HOTBAR_START = INV_START + 27;
    private static final int INV_END = HOTBAR_START + 9;

    public final TileFocalManipulator table;

    public ContainerFocalManipulator(int containerId, Inventory inventory, RegistryFriendlyByteBuf extra) {
        this(containerId, inventory, (TileFocalManipulator) inventory.player.level().getBlockEntity(extra.readBlockPos()));
    }

    public ContainerFocalManipulator(int containerId, Inventory inventory, TileFocalManipulator table) {
        super(ModMenus.WAND_WORKBENCH.get(), containerId);
        this.table = table;
        this.addSlot(new Slot(table, 0, 31, 191) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ItemFocus;
            }
        });
        // the inventory stands on its side, to the left of the plan
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < 9; i++) {
                this.addSlot(new Slot(inventory, i + row * 9 + 9, row * 18 - 62, 64 + i * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < 3; i++) {
                this.addSlot(new Slot(inventory, row + i * 3, row * 18 - 62, i * 18 + 7));
            }
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button == BUTTON_CRAFT && !this.table.startCraft(player)) {
            player.level().playSound(null, this.table.getBlockPos(), ModSounds.CRAFTFAIL.get(), SoundSource.BLOCKS, 0.33F, 1.0F);
        }
        return false;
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
                : stack.getItem() instanceof ItemFocus ? this.moveItemStackTo(stack, 0, INV_START, false)
                : slotIndex < HOTBAR_START ? this.moveItemStackTo(stack, HOTBAR_START, INV_END, false)
                : this.moveItemStackTo(stack, INV_START, HOTBAR_START, false);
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
        return this.table.stillValid(player);
    }
}
