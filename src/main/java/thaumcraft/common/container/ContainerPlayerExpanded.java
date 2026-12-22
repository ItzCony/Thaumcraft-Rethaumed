package thaumcraft.common.container;

import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.baubles.BaublesApi;
import thaumcraft.api.baubles.IBauble;
import thaumcraft.init.ModMenus;

/** Port of ContainerPlayerExpanded of Baubles 1.5.2: the inventory of the player with the bauble slots. */
public class ContainerPlayerExpanded extends AbstractCraftingMenu {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Identifier[] ARMOR_ICONS = {InventoryMenu.EMPTY_ARMOR_SLOT_HELMET, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
            InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS};
    public static final int ARMOR_START = 5;
    public static final int BAUBLES_START = 9;
    private static final int MAIN_START = BAUBLES_START + BaublesContainer.SLOTS;
    private static final int HOTBAR_START = MAIN_START + 27;
    private static final int OFFHAND = HOTBAR_START + 9;

    private final Player owner;

    public ContainerPlayerExpanded(int containerId, Inventory inventory) {
        super(ModMenus.BAUBLES.get(), containerId, 2, 2);
        this.owner = inventory.player;
        this.addResultSlot(this.owner, 154, 28);
        this.addCraftingGridSlots(116, 18);
        for (int i = 0; i < 4; i++) {
            this.addSlot(new WornSlot(inventory, 39 - i, 8, 8 + i * 18, ARMOR[i], ARMOR_ICONS[i]));
        }
        BaublesContainer baubles = BaublesApi.getBaubles(this.owner);
        for (int i = 0; i < BaublesContainer.SLOTS; i++) {
            this.addSlot(new Slot(baubles, i, i < 4 ? 77 : 96, 8 + i % 4 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return this.container.canPlaceItem(this.getContainerSlot(), stack);
                }
            });
        }
        this.addStandardInventorySlots(inventory, 8, 84);
        this.addSlot(new WornSlot(inventory, Inventory.SLOT_OFFHAND, 96, 62, EquipmentSlot.OFFHAND, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD));
    }

    /** An armor slot, or the off hand, which takes anything. */
    private class WornSlot extends Slot {
        private final EquipmentSlot slot;
        private final Identifier icon;

        WornSlot(Inventory inventory, int index, int x, int y, EquipmentSlot slot, Identifier icon) {
            super(inventory, index, x, y);
            this.slot = slot;
            this.icon = icon;
        }

        @Override
        public void setByPlayer(ItemStack stack, ItemStack previous) {
            ContainerPlayerExpanded.this.owner.onEquipItem(this.slot, previous, stack);
            super.setByPlayer(stack, previous);
        }

        @Override
        public int getMaxStackSize() {
            return this.slot.isArmor() ? 1 : super.getMaxStackSize();
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !this.slot.isArmor() || stack.canEquip(this.slot, ContainerPlayerExpanded.this.owner);
        }

        @Override
        public boolean mayPickup(Player player) {
            return (!this.slot.isArmor() || player.isCreative() || !EnchantmentHelper.has(this.getItem(), EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
                    && super.mayPickup(player);
        }

        @Override
        public @Nullable Identifier getNoItemIcon() {
            return this.icon;
        }
    }

    @Override
    public void slotsChanged(Container container) {
        if (!(this.owner instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.level();
        CraftingInput input = this.craftSlots.asCraftInput();
        ItemStack result = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
                .filter(recipe -> this.resultSlots.setRecipeUsed(player, recipe))
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
        this.resultSlots.setItem(0, result.isItemEnabled(level.enabledFeatures()) ? result : ItemStack.EMPTY);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.resultSlots.clearContent();
        if (!player.level().isClientSide()) {
            this.clearContainer(player, this.craftSlots);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        EquipmentSlot worn = player.getEquipmentSlotForItem(before);
        boolean moved = true;
        if (index == 0) {
            moved = this.moveItemStackTo(stack, MAIN_START, OFFHAND, true);
            slot.onQuickCraft(stack, before);
        } else if (index < MAIN_START) {
            moved = this.moveItemStackTo(stack, MAIN_START, OFFHAND, false);
        } else if (worn.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && !this.slots.get(ARMOR_START + 3 - worn.getIndex()).hasItem()) {
            int at = ARMOR_START + 3 - worn.getIndex();
            moved = this.moveItemStackTo(stack, at, at + 1, false);
        } else if (worn == EquipmentSlot.OFFHAND && !this.slots.get(OFFHAND).hasItem()) {
            moved = this.moveItemStackTo(stack, OFFHAND, OFFHAND + 1, false);
        } else if (stack.getItem() instanceof IBauble bauble) {
            for (int at : bauble.getBaubleType(stack).getValidSlots()) {
                if (!stack.isEmpty() && !this.slots.get(BAUBLES_START + at).hasItem()) {
                    this.moveItemStackTo(stack, BAUBLES_START + at, BAUBLES_START + at + 1, false);
                }
            }
        } else if (index < HOTBAR_START) {
            moved = this.moveItemStackTo(stack, HOTBAR_START, OFFHAND, false);
        } else if (index < OFFHAND) {
            moved = this.moveItemStackTo(stack, MAIN_START, HOTBAR_START, false);
        } else {
            moved = this.moveItemStackTo(stack, MAIN_START, OFFHAND, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY, before);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == before.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        if (index == 0) {
            player.drop(stack, false);
        }
        return before;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return target.container != this.resultSlots && super.canTakeItemForPickAll(carried, target);
    }

    @Override
    public Slot getResultSlot() {
        return this.slots.get(0);
    }

    @Override
    public List<Slot> getInputGridSlots() {
        return this.slots.subList(1, ARMOR_START);
    }

    @Override
    public RecipeBookType getRecipeBookType() {
        return RecipeBookType.CRAFTING;
    }

    @Override
    protected Player owner() {
        return this.owner;
    }
}
