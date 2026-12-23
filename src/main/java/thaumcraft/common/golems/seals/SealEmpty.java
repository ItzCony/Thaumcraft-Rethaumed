package thaumcraft.common.golems.seals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISealConfigToggles.SealToggle;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.utils.InventoryUtils;

/** Port of 1.12.2 SealEmpty: takes items out of the block. */
public class SealEmpty extends SealFiltered {
    private int delay = new Random().nextInt(30);
    private int filterInc;
    /** From the id of the task to what is to be taken. */
    private final Map<Integer, ItemStack> cache = new HashMap<>();

    public SealEmpty() {
        super(itemToggles(new SealToggle(false, "pcycle", "golem.prop.cycle"), new SealToggle(false, "pleave", "golem.prop.leave")));
    }

    @Override
    public String getKey() {
        return "thaumcraft:empty";
    }

    /** @param turn how many times it took something */
    protected List<ItemStack> getInv(int turn) {
        return this.getInv();
    }

    @Override
    public void tickSeal(ServerLevel level, ISealEntity seal) {
        if (this.delay % 100 == 0) {
            this.cache.keySet().removeIf(id -> TaskHandler.getTask(level, id) == null);
        }
        if (this.delay++ % 20 == 0) {
            SealPos pos = seal.getSealPos();
            ResourceHandler<ItemResource> inventory = InventoryUtils.getItemHandlerAt(level, pos.pos(), pos.face());
            ItemStack stack = inventory == null ? ItemStack.EMPTY
                    : InventoryUtils.findFirstMatch(this.getInv(this.filterInc), this.isBlacklist(), inventory, this.itemFilter(), this.props[5].value);
            if (!stack.isEmpty()) {
                Task task = new Task(pos, pos.pos());
                task.setPriority(seal.getPriority());
                task.setLifespan((short) 5);
                TaskHandler.addTask(level, task);
                this.cache.put(task.getId(), stack);
            }
        }
    }

    @Override
    public boolean onTaskCompletion(ServerLevel level, IGolemAPI golem, Task task) {
        ItemStack stack = this.cache.getOrDefault(task.getId(), ItemStack.EMPTY).copy();
        SealPos pos = task.getSealPos();
        ResourceHandler<ItemResource> inventory = InventoryUtils.getItemHandlerAt(level, pos.pos(), pos.face());
        if (this.props[5].value) {
            int there = InventoryUtils.countTotalItemsIn(inventory, stack, this.itemFilter());
            if (there <= stack.getCount()) {
                stack.setCount(Math.max(0, there - 1));
            }
        }
        int limit = stack.isEmpty() ? 0 : Math.min(stack.getCount(), golem.canCarryAmount(stack));
        if (limit > 0 && inventory != null) {
            ItemStack left = golem.holdItem(InventoryUtils.removeStackFrom(inventory, stack.copyWithCount(limit), this.itemFilter()));
            if (!left.isEmpty()) {
                InventoryUtils.ejectStackAt(level, pos.pos().relative(pos.face()), pos.face().getOpposite(), left);
            }
            playPickup(level, golem, 2.0F);
            golem.swingArm();
        }
        this.cache.remove(task.getId());
        this.filterInc++;
        task.setSuspended(true);
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        ItemStack stack = this.cache.getOrDefault(task.getId(), ItemStack.EMPTY);
        return !stack.isEmpty() && golem.canCarry(stack, true);
    }

    @Override
    public void onTaskSuspension(ServerLevel level, Task task) {
        this.cache.remove(task.getId());
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return InventoryUtils.getItemHandlerAt(level, pos, side) != null;
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] {CAT_FILTER, CAT_PRIORITY, CAT_TAGS};
    }

    @Override
    public List<EnumGolemTrait> getForbiddenTags() {
        return List.of(EnumGolemTrait.CLUMSY);
    }
}
