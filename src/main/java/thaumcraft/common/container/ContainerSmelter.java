package thaumcraft.common.container;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.common.tiles.essentia.TileSmelter;
import thaumcraft.init.ModMenus;

/** Port of 1.12.2 ContainerSmelter: slot 0 is melted down, slot 1 is the fuel. */
public class ContainerSmelter extends AbstractContainerMenu {
    public static final int DATA_COUNT = 5;
    private static final int INV_START = 2;
    private static final int HOTBAR_START = INV_START + 27;
    private static final int INV_END = HOTBAR_START + 9;

    private final Container furnace;
    private final ContainerData data;

    public ContainerSmelter(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(2), new SimpleContainerData(DATA_COUNT));
    }

    public ContainerSmelter(int containerId, Inventory inventory, Container furnace, ContainerData data) {
        super(ModMenus.SMELTER.get(), containerId);
        this.furnace = furnace;
        this.data = data;
        this.addSlot(new Slot(furnace, 0, 80, 8) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return hasAspects(stack);
            }
        });
        this.addSlot(new Slot(furnace, 1, 80, 48));
        this.addStandardInventorySlots(inventory, 8, 84);
        this.addDataSlots(data);
    }

    private static boolean hasAspects(ItemStack stack) {
        AspectList al = ThaumcraftCraftingManager.getObjectTags(stack);
        return al != null && al.size() > 0;
    }

    // ---- bar lengths in pixels (1.12 TileSmelter.get...Scaled)

    public int getCookProgressScaled(int size) {
        return this.data.get(0) * size / Math.max(1, this.data.get(4));
    }

    public int getBurnTimeRemainingScaled(int size) {
        int total = this.data.get(2);
        return this.data.get(1) * size / (total == 0 ? 200 : total);
    }

    public int getVisScaled(int size) {
        return this.data.get(3) * size / TileSmelter.MAX_VIS;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.furnace.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        ItemStack clicked = stack.copy();
        boolean moved;
        if (slotIndex < INV_START) {
            moved = this.moveItemStackTo(stack, INV_START, INV_END, false);
        } else if (TileSmelter.burnTime(player.level(), stack) > 0) {
            moved = this.moveItemStackTo(stack, 1, 2, false) || this.moveItemStackTo(stack, 0, 1, false);
        } else if (hasAspects(stack)) {
            moved = this.moveItemStackTo(stack, 0, 1, false);
        } else if (slotIndex < HOTBAR_START) {
            moved = this.moveItemStackTo(stack, HOTBAR_START, INV_END, false);
        } else {
            moved = this.moveItemStackTo(stack, INV_START, HOTBAR_START, false);
        }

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
}
