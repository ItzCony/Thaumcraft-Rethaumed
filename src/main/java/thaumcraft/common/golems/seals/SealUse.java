package thaumcraft.common.golems.seals;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealConfigToggles.SealToggle;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.GolemInteractionHelper;
import thaumcraft.common.golems.tasks.TaskHandler;

/** Port of 1.12.2 SealUse: clicks the block with what the golem holds. */
public class SealUse extends SealFiltered implements ISealConfigToggles {
    private static final int LEFT = 4;
    private static final int EMPTY = 5;
    private static final int EMPTY_HAND = 6;
    private static final int SNEAK = 7;
    private static final int PROVISION = 8;

    private int delay = new Random().nextInt(49);
    private int watchedTask = Integer.MIN_VALUE;

    public SealUse() {
        super(itemToggles(new SealToggle(false, "pleft", "golem.prop.left"), new SealToggle(false, "pempty", "golem.prop.empty"),
                new SealToggle(false, "pemptyhand", "golem.prop.emptyhand"), new SealToggle(false, "psneak", "golem.prop.sneak"),
                new SealToggle(false, "ppro", "golem.prop.provision.wl")));
    }

    @Override
    public String getKey() {
        return "thaumcraft:use";
    }

    @Override
    public void tickSeal(ServerLevel level, ISealEntity seal) {
        if (this.delay++ % 5 == 0) {
            Task old = TaskHandler.getTask(level, this.watchedTask);
            BlockPos pos = seal.getSealPos().pos();
            if ((old == null || old.isSuspended() || old.isCompleted()) && this.props[EMPTY].value == level.isEmptyBlock(pos)) {
                Task task = new Task(seal.getSealPos(), pos);
                task.setPriority(seal.getPriority());
                TaskHandler.addTask(level, task);
                this.watchedTask = task.getId();
            }
        }
    }

    @Override
    public boolean onTaskCompletion(ServerLevel level, IGolemAPI golem, Task task) {
        if (this.props[EMPTY].value == level.isEmptyBlock(task.getPos())) {
            ItemStack stack = this.getFilterSlot(0).isEmpty() ? golem.getCarrying().get(0) : this.findMatch(golem.getCarrying()).stack();
            if (this.props[EMPTY_HAND].value) {
                // 1.12 also took away what the golem held here, and nobody ever saw it again
                stack = ItemStack.EMPTY;
            } else if (stack.isEmpty()) {
                task.setSuspended(true);
                return true;
            } else {
                stack = golem.dropItem(stack.copy());
            }
            GolemInteractionHelper.golemClick(level, golem, task.getPos(), task.getSealPos().face(), stack, this.props[SNEAK].value,
                    !this.props[LEFT].value);
        }
        task.setSuspended(true);
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        if (this.props[EMPTY_HAND].value || !this.findMatch(golem.getCarrying()).stack().isEmpty()) {
            return true;
        }
        ISealEntity seal = GolemHelper.getSealEntity(golem.getGolemWorld(), task.getSealPos());
        if (this.props[PROVISION].value && !this.isBlacklist() && !this.getFilterSlot(0).isEmpty() && seal != null
                && golem.getGolemWorld() instanceof ServerLevel level) {
            GolemHelper.requestProvisioning(level, seal, this.getFilterSlot(0), !this.props[0].value);
        }
        return false;
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return true;
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] {CAT_FILTER, CAT_TOGGLES, CAT_PRIORITY, CAT_TAGS};
    }

    @Override
    public List<EnumGolemTrait> getRequiredTags() {
        return List.of(EnumGolemTrait.DEFT, EnumGolemTrait.SMART);
    }
}
