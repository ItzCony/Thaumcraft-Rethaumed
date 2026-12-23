package thaumcraft.common.container;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.common.entities.construct.EntityPlacedConstruct;
import thaumcraft.common.entities.construct.EntityTurretCrossbowAdvanced;
import thaumcraft.init.ModMenus;

/** Port of 1.12.2 ContainerTurretBasic, ContainerTurretAdvanced and ContainerArcaneBore: the hand of a construct. */
public class ContainerConstruct extends AbstractContainerMenu {
    public final EntityPlacedConstruct construct;
    private final Container hand;

    public ContainerConstruct(int containerId, Inventory inventory, RegistryFriendlyByteBuf extra) {
        this(containerId, inventory, (EntityPlacedConstruct) inventory.player.level().getEntity(extra.readVarInt()));
    }

    public ContainerConstruct(int containerId, Inventory inventory, EntityPlacedConstruct construct) {
        super(ModMenus.CONSTRUCT.get(), containerId);
        this.construct = construct;
        this.hand = construct.createEquipmentSlotContainer(EquipmentSlot.MAINHAND);
        this.addSlot(new Slot(this.hand, 0, construct.getSlotX(), 29) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return construct.canHold(stack);
            }
        });
        this.addStandardInventorySlots(inventory, 8, 84);
    }

    /** The buttons of the advanced turret, from 1 as in 1.12. */
    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button < 1 || button > 4 || !(this.construct instanceof EntityTurretCrossbowAdvanced turret)) {
            return false;
        }
        turret.toggle(button - 1);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.construct.isAlive() && this.hand.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (stack.isEmpty() || !(index == 0 ? this.moveItemStackTo(stack, 1, this.slots.size(), true) : this.moveItemStackTo(stack, 0, 1, false))) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }
}
