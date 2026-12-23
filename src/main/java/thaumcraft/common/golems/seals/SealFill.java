package thaumcraft.common.golems.seals;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISealConfigToggles.SealToggle;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.lib.utils.InventoryUtils.Match;

/** Port of 1.12.2 SealFill: puts what golems hold into the block, or in front of it when that holds no items. */
public class SealFill extends SealFiltered {
    private int delay = new Random().nextInt(50);
    private int watchedTask = Integer.MIN_VALUE;

    public SealFill() {
        super(itemToggles(new SealToggle(false, "pexist", "golem.prop.exist")));
    }

    @Override
    public String getKey() {
        return "thaumcraft:fill";
    }

    private void newTask(ServerLevel level, ISealEntity seal) {
        Task task = new Task(seal.getSealPos(), seal.getSealPos().pos());
        task.setPriority(seal.getPriority());
        TaskHandler.addTask(level, task);
        this.watchedTask = task.getId();
    }

    @Override
    public void tickSeal(ServerLevel level, ISealEntity seal) {
        if (this.delay++ % 20 == 0) {
            Task old = TaskHandler.getTask(level, this.watchedTask);
            if (old == null || old.isReserved() || old.isSuspended() || old.isCompleted()) {
                this.newTask(level, seal);
            }
        }
    }

    /** There is one task for the next golem at all times. */
    @Override
    public void onTaskStarted(ServerLevel level, IGolemAPI golem, Task task) {
        ISealEntity seal = GolemHelper.getSealEntity(level, task.getSealPos());
        if (seal != null && !seal.isStoppedByRedstone(level)) {
            this.newTask(level, seal);
        }
    }

    /** How many more the entry of the filter allows, or as many as there are. */
    private int getLimit(Level level, SealPos pos, @Nullable ResourceHandler<ItemResource> inventory, Match match) {
        if (!this.hasStacksizeLimiters() || match.size() <= 0) {
            return match.stack().getCount();
        }
        int there = inventory == null ? InventoryUtils.countStackInWorld(level, pos.pos(), match.stack(), 1.5, this.itemFilter())
                : InventoryUtils.countTotalItemsIn(inventory, match.stack(), this.itemFilter());
        return Math.max(0, match.size() - there);
    }

    @Override
    public boolean onTaskCompletion(ServerLevel level, IGolemAPI golem, Task task) {
        Match match = this.findMatch(golem.getCarrying());
        SealPos pos = task.getSealPos();
        ResourceHandler<ItemResource> inventory = InventoryUtils.getItemHandlerAt(level, pos.pos(), pos.face());
        int limit = match.stack().isEmpty() ? 0 : this.getLimit(level, pos, inventory, match);
        if (limit > 0) {
            ItemStack dropped = golem.dropItem(match.stack().copyWithCount(limit));
            if (inventory == null) {
                Vec3 out = pos.pos().relative(pos.face()).getCenter();
                ItemEntity item = new ItemEntity(level, out.x, out.y, out.z, dropped);
                item.setDeltaMovement(item.getDeltaMovement().multiply(0.2, 0.5, 0.2));
                level.addFreshEntity(item);
            } else {
                golem.holdItem(ItemUtil.insertItemReturnRemaining(inventory, dropped, false, null));
            }
            playPickup(level, golem, 1.0F);
            golem.addRankXp(1);
            golem.swingArm();
        }
        task.setSuspended(true);
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        Match match = this.findMatch(golem.getCarrying());
        if (match.stack().isEmpty()) {
            return false;
        }
        Level level = golem.getGolemWorld();
        SealPos pos = task.getSealPos();
        ResourceHandler<ItemResource> inventory = InventoryUtils.getItemHandlerAt(level, pos.pos(), pos.face());
        if (inventory != null) {
            boolean mustExist = this.props[4].value;
            if (mustExist && InventoryUtils.countTotalItemsIn(inventory, match.stack(), this.itemFilter()) <= 0
                    || ItemUtil.insertItemReturnRemaining(inventory, match.stack(), true, null).getCount() == match.stack().getCount()) {
                return false;
            }
        }
        return this.getLimit(level, pos, inventory, match) > 0;
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return !level.isEmptyBlock(pos);
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] {CAT_FILTER, CAT_PRIORITY, CAT_TAGS};
    }

    @Override
    public List<EnumGolemTrait> getForbiddenTags() {
        return List.of(EnumGolemTrait.CLUMSY);
    }

    @Override
    public boolean hasStacksizeLimiters() {
        return !this.isBlacklist();
    }
}
