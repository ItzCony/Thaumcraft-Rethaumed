package thaumcraft.common.container;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.crafting.ArcaneRecipe;
import thaumcraft.common.container.slot.SlotCraftingArcaneWorkbench;
import thaumcraft.common.container.slot.SlotCrystal;
import thaumcraft.common.tiles.crafting.TileArcaneWorkbench;
import thaumcraft.init.ModMenus;
import thaumcraft.init.ModRecipes;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.common.items.casters.CasterManager;

/**
 * Port of 1.12.2 ContainerArcaneWorkbench. 26.1 clients do not know the recipes, so vis cost and needed crystals are
 * synced along with the available vis. The result stays visible when vis is short but cannot be taken (1.12 drew a
 * ghost of it instead).
 */
public class ContainerArcaneWorkbench extends AbstractContainerMenu {
    /** Crystal slot positions, in the order of {@link InventoryArcaneWorkbench#CRYSTALS}. */
    public static final int[] XX = {64, 17, 112, 17, 112, 64};
    public static final int[] YY = {13, 35, 35, 93, 93, 115};

    private static final int CRYSTALS_START = 1 + InventoryArcaneWorkbench.GRID_SIZE;
    private static final int INV_START = CRYSTALS_START + 6;
    private static final int HOTBAR_START = INV_START + 27;
    private static final int INV_END = HOTBAR_START + 9;

    /** Null on the client. */
    private final @Nullable TileArcaneWorkbench tile;
    private final Player player;
    private final InventoryArcaneWorkbench craftMatrix;
    private final ResultContainer craftResult = new ResultContainer();
    private @Nullable ArcaneRecipe arcaneRecipe;

    private final DataSlot visAvailable;
    private final DataSlot visCost = this.addDataSlot(DataSlot.standalone());
    /** Bit i: the recipe needs crystals of CRYSTALS[i]. */
    private final DataSlot crystalsNeeded = this.addDataSlot(DataSlot.standalone());

    public ContainerArcaneWorkbench(int containerId, Inventory inventory) {
        this(containerId, inventory, null);
    }

    public ContainerArcaneWorkbench(int containerId, Inventory inventory, @Nullable TileArcaneWorkbench tile) {
        super(ModMenus.ARCANE_WORKBENCH.get(), containerId);
        this.tile = tile;
        this.player = inventory.player;
        this.craftMatrix = tile != null ? tile.inventoryCraft : new InventoryArcaneWorkbench(() -> {});
        this.visAvailable = this.addDataSlot(tile == null ? DataSlot.standalone() : new DataSlot() {
            @Override
            public int get() {
                return Math.min(tile.getAura(), Short.MAX_VALUE); // data slots are sent as shorts
            }

            @Override
            public void set(int value) {
            }
        });

        this.addSlot(new SlotCraftingArcaneWorkbench(this, this.player, this.craftMatrix, this.craftResult, 160, 64));
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                this.addSlot(new Slot(this.craftMatrix, x + y * 3, 40 + x * 24, 40 + y * 24));
            }
        }
        for (int i = 0; i < XX.length; i++) {
            this.addSlot(new SlotCrystal(InventoryArcaneWorkbench.CRYSTALS.get(i), this.craftMatrix, InventoryArcaneWorkbench.GRID_SIZE + i, XX[i], YY[i]));
        }
        this.addStandardInventorySlots(inventory, 16, 151);

        this.craftMatrix.menus.add(this);
        this.slotsChanged(this.craftMatrix);
    }

    public int getVisAvailable() {
        return this.visAvailable.get();
    }

    public int getVisCost() {
        return this.visCost.get();
    }

    public boolean needsCrystal(int index) {
        return (this.crystalsNeeded.get() & 1 << index) != 0;
    }

    public boolean hasEnoughVis() {
        return this.getVisCost() <= this.getVisAvailable();
    }

    /** The arcane recipe in the result slot; null for a vanilla recipe and always on the client. */
    public @Nullable ArcaneRecipe getArcaneRecipe() {
        return this.arcaneRecipe;
    }

    /** The vis that a recipe costs this player. */
    private int discounted(ArcaneRecipe recipe) {
        return (int) (recipe.vis() * (1.0F - CasterManager.getTotalVisDiscount(this.player)));
    }

    public void spendVis(ArcaneRecipe recipe) {
        int vis = this.discounted(recipe);
        if (this.tile != null && vis > 0) {
            this.tile.spendAura(vis);
        }
    }

    @Override
    public void slotsChanged(Container container) {
        if (this.tile == null || !(this.player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ServerLevel level = serverPlayer.level();
        ItemStack result = ItemStack.EMPTY;
        ArcaneRecipe.Input input = this.craftMatrix.asArcaneInput();
        RecipeHolder<ArcaneRecipe> arcane = level.recipeAccess().getRecipeFor(ModRecipes.ARCANE_TYPE.get(), input, level)
                .filter(h -> ThaumcraftCapabilities.knowsResearchStrict(serverPlayer, h.value().research())).orElse(null);
        this.arcaneRecipe = arcane == null ? null : arcane.value();
        if (arcane != null) {
            this.craftResult.setRecipeUsed(arcane);
            result = arcane.value().assemble(input);
        } else {
            CraftingInput grid = input.grid();
            Optional<RecipeHolder<CraftingRecipe>> crafting = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level);
            if (crafting.isPresent() && this.craftResult.setRecipeUsed(serverPlayer, crafting.get())) {
                result = crafting.get().value().assemble(grid);
            }
        }

        int needed = 0;
        if (this.arcaneRecipe != null) {
            for (Aspect aspect : this.arcaneRecipe.crystals().getAspects()) {
                needed |= 1 << InventoryArcaneWorkbench.CRYSTALS.indexOf(aspect);
            }
        }
        this.visCost.set(this.arcaneRecipe == null ? 0 : this.discounted(this.arcaneRecipe));
        this.crystalsNeeded.set(needed);
        this.craftResult.setItem(0, result.isItemEnabled(level.enabledFeatures()) ? result : ItemStack.EMPTY);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.craftMatrix.menus.remove(this);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.tile == null || Container.stillValidBlockEntity(this.tile, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        // shift-clicking the result repeats this call: stop as soon as the vis runs out
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack clicked = stack.copy();
        if (slotIndex == 0) {
            if (!this.moveItemStackTo(stack, INV_START, INV_END, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, clicked);
        } else if (slotIndex >= INV_START) {
            for (int i = 0; i < XX.length; i++) {
                if (SlotCrystal.isValidCrystal(stack, InventoryArcaneWorkbench.CRYSTALS.get(i))) {
                    this.moveItemStackTo(stack, CRYSTALS_START + i, CRYSTALS_START + i + 1, false);
                }
            }
            if (slotIndex < HOTBAR_START) {
                this.moveItemStackTo(stack, HOTBAR_START, INV_END, false);
            } else {
                this.moveItemStackTo(stack, INV_START, HOTBAR_START, false);
            }
        } else {
            this.moveItemStackTo(stack, INV_START, INV_END, false);
        }
        if (stack.getCount() == clicked.getCount()) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        if (slotIndex == 0) {
            player.drop(stack, false);
        }
        return clicked;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return target.container != this.craftResult && super.canTakeItemForPickAll(carried, target);
    }
}
