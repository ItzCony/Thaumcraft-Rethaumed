package thaumcraft.common.golems.seals;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.lib.utils.InventoryUtils;

/** Port of 1.12.2 SealStock: asks provider seals for what is missing in the block. */
public class SealStock extends SealFiltered implements ISealConfigToggles {
    private int delay = new Random().nextInt(50);

    public SealStock() {
        super(itemToggles());
    }

    @Override
    public String getKey() {
        return "thaumcraft:stock";
    }

    @Override
    public int getFilterSize() {
        return 9;
    }

    @Override
    public void tickSeal(ServerLevel level, ISealEntity seal) {
        SealPos pos = seal.getSealPos();
        ResourceHandler<ItemResource> inventory = this.delay++ % 20 == 0 ? InventoryUtils.getItemHandlerAt(level, pos.pos(), pos.face()) : null;
        for (int a = 0; inventory != null && a < this.getFilterSize(); a++) {
            ItemStack wanted = this.getFilterSlot(a);
            int missing = wanted.isEmpty() ? 0 : this.getFilterSlotSize(a) - InventoryUtils.countTotalItemsIn(inventory, wanted, this.itemFilter());
            if (missing > 0) {
                ItemStack stack = wanted.copyWithCount(Math.min(wanted.getMaxStackSize(), missing));
                stack.shrink(ItemUtil.insertItemReturnRemaining(inventory, stack, true, null).getCount());
                if (!stack.isEmpty()) {
                    GolemHelper.requestProvisioning(level, pos.pos(), pos.face(), stack, 0);
                }
            }
        }
    }

    /** It has no tasks of its own. */
    @Override
    public boolean onTaskCompletion(ServerLevel level, IGolemAPI golem, Task task) {
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        return false;
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return InventoryUtils.getItemHandlerAt(level, pos, side) != null;
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] {CAT_FILTER, CAT_TOGGLES, CAT_PRIORITY, CAT_TAGS};
    }

    @Override
    public List<EnumGolemTrait> getForbiddenTags() {
        return List.of(EnumGolemTrait.CLUMSY);
    }

    @Override
    public boolean hasStacksizeLimiters() {
        return true;
    }

    @Override
    public boolean isBlacklist() {
        return false;
    }
}
