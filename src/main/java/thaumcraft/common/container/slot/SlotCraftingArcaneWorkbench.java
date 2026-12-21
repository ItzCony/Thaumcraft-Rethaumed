package thaumcraft.common.container.slot;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.neoforged.neoforge.common.CommonHooks;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.crafting.ArcaneRecipe;
import thaumcraft.common.container.ContainerArcaneWorkbench;
import thaumcraft.common.container.InventoryArcaneWorkbench;

/** Port of 1.12.2 SlotCraftingArcaneWorkbench: taking an arcane result also spends vis and crystals. */
public class SlotCraftingArcaneWorkbench extends ResultSlot {
    private final ContainerArcaneWorkbench menu;
    private final InventoryArcaneWorkbench craftMatrix;

    public SlotCraftingArcaneWorkbench(ContainerArcaneWorkbench menu, Player player, InventoryArcaneWorkbench craftMatrix, Container result, int x, int y) {
        super(player, craftMatrix, result, 0, x, y);
        this.menu = menu;
        this.craftMatrix = craftMatrix;
    }

    @Override
    public boolean mayPickup(Player player) {
        return this.menu.hasEnoughVis();
    }

    @Override
    public void onTake(Player player, ItemStack carried) {
        ArcaneRecipe recipe = this.menu.getArcaneRecipe();
        if (recipe == null) {
            // plain crafting recipe, or the client, which only predicts the grid and gets the crystals synced
            super.onTake(player, carried);
            return;
        }
        this.checkTakeAchievements(carried);
        CraftingInput.Positioned positioned = this.craftMatrix.asPositionedCraftInput();
        CraftingInput input = positioned.input();
        CommonHooks.setCraftingPlayer(player);
        NonNullList<ItemStack> remaining = recipe.recipe().getRemainingItems(input);
        CommonHooks.setCraftingPlayer(null);

        this.menu.spendVis(recipe.vis());
        // from here on the recipe no longer matches: every change below refreshes the result slot
        for (int i = 0; i < remaining.size(); i++) {
            int slot = i % input.width() + positioned.left() + (i / input.width() + positioned.top()) * this.craftMatrix.getWidth();
            this.craftMatrix.removeItem(slot, 1);
            ItemStack left = this.craftMatrix.getItem(slot);
            ItemStack replacement = remaining.get(i);
            if (replacement.isEmpty()) {
                continue;
            }
            if (left.isEmpty()) {
                this.craftMatrix.setItem(slot, replacement);
            } else if (ItemStack.isSameItemSameComponents(left, replacement)) {
                replacement.grow(left.getCount());
                this.craftMatrix.setItem(slot, replacement);
            } else if (!player.getInventory().add(replacement)) {
                player.drop(replacement, false);
            }
        }
        for (Aspect aspect : recipe.crystals().getAspects()) {
            this.craftMatrix.removeItem(InventoryArcaneWorkbench.GRID_SIZE + InventoryArcaneWorkbench.CRYSTALS.indexOf(aspect),
                    recipe.crystals().getAmount(aspect));
        }
    }
}
