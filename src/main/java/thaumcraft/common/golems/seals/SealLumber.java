package thaumcraft.common.golems.seals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISeal;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.ISealGui;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.GolemInteractionHelper;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.utils.BlockUtils;

/** Port of 1.12.2 SealLumber: fells trees with a log in its area. */
public class SealLumber implements ISeal, ISealGui, ISealConfigArea {
    private int delay = new Random().nextInt(33);
    /** From the id of the task to its log. */
    private final Map<Integer, BlockPos> cache = new HashMap<>();

    @Override
    public String getKey() {
        return "thaumcraft:lumber";
    }

    @Override
    public void tickSeal(ServerLevel level, ISealEntity seal) {
        if (this.delay % 100 == 0) {
            this.cache.keySet().removeIf(id -> TaskHandler.getTask(level, id) == null);
        }
        this.delay++;
        BlockPos pos = GolemHelper.getPosInArea(seal, this.delay);
        if (!this.cache.containsValue(pos) && BlockUtils.isWoodLog(level.getBlockState(pos))) {
            Task task = new Task(seal.getSealPos(), pos);
            task.setPriority(seal.getPriority());
            TaskHandler.addTask(level, task);
            this.cache.put(task.getId(), pos);
        }
    }

    @Override
    public boolean onTaskCompletion(ServerLevel level, IGolemAPI golem, Task task) {
        BlockState state = level.getBlockState(task.getPos());
        if (this.cache.containsKey(task.getId()) && BlockUtils.isWoodLog(state)) {
            golem.swingArm();
            if (BlockUtils.breakFurthestBlock(GolemInteractionHelper.fakePlayer(level, golem), task.getPos(), state)) {
                task.setLifespan((short) Math.max(task.getLifespan(), 10));
                golem.addRankXp(1);
                return false;
            }
            this.cache.remove(task.getId());
        }
        task.setSuspended(true);
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        if (this.cache.containsKey(task.getId()) && BlockUtils.isWoodLog(golem.getGolemWorld().getBlockState(task.getPos()))) {
            return true;
        }
        task.setSuspended(true);
        return false;
    }

    @Override
    public void onTaskSuspension(ServerLevel level, Task task) {
        this.cache.remove(task.getId());
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return !level.isEmptyBlock(pos);
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] {CAT_AREA, CAT_PRIORITY, CAT_TAGS};
    }

    @Override
    public List<EnumGolemTrait> getRequiredTags() {
        return List.of(EnumGolemTrait.BREAKER, EnumGolemTrait.SMART);
    }
}
