package thaumcraft.common.container;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.ArcaneRecipe;

/** Port of 1.12.2 InventoryArcaneWorkbench: slots 0-8 are the crafting grid, 9-14 one crystal slot per primal aspect. */
public class InventoryArcaneWorkbench extends SimpleContainer implements CraftingContainer {
    public static final int GRID_SIZE = 9;
    /** Aspect of the crystal slots in slot order (1.12 ShardType). */
    public static final List<Aspect> CRYSTALS =
            List.of(Aspect.AIR, Aspect.FIRE, Aspect.WATER, Aspect.EARTH, Aspect.ORDER, Aspect.ENTROPY);

    private final Runnable onChanged;
    /** Every open menu: a stale result slot in any of them would hand out free items. */
    final List<ContainerArcaneWorkbench> menus = new ArrayList<>();

    public InventoryArcaneWorkbench(Runnable onChanged) {
        super(GRID_SIZE + CRYSTALS.size());
        this.onChanged = onChanged;
    }

    @Override
    public void setChanged() {
        this.onChanged.run();
        this.menus.forEach(menu -> menu.slotsChanged(this));
    }

    @Override
    public int getWidth() {
        return 3;
    }

    @Override
    public int getHeight() {
        return 3;
    }

    @Override
    public CraftingInput.Positioned asPositionedCraftInput() {
        return CraftingInput.ofPositioned(3, 3, this.getItems().subList(0, GRID_SIZE));
    }

    public ArcaneRecipe.Input asArcaneInput() {
        AspectList crystals = new AspectList();
        for (int i = 0; i < CRYSTALS.size(); i++) {
            ItemStack stack = this.getItem(GRID_SIZE + i);
            if (!stack.isEmpty()) {
                crystals.add(CRYSTALS.get(i), stack.getCount());
            }
        }
        return new ArcaneRecipe.Input(this.asCraftInput(), crystals);
    }
}
