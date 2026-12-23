package thaumcraft.common.golems.seals;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISeal;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.ISealGui;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.tasks.TaskHandler;

/** Port of 1.12.2 SealButcher: kills adult animals as long as there are more than two of a kind in its area. */
public class SealButcher implements ISeal, ISealGui, ISealConfigArea {
    private int delay = new Random().nextInt(200);
    /** While there is a task, for one animal at a time. */
    private boolean wait;

    @Override
    public String getKey() {
        return "thaumcraft:butcher";
    }

    @Override
    public void tickSeal(ServerLevel level, ISealEntity seal) {
        if (this.delay++ % 200 != 0 || this.wait) {
            return;
        }
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, GolemHelper.getBoundsForArea(seal), SealButcher::isValidTarget);
        for (LivingEntity target : targets) {
            if (targets.stream().filter(target.getClass()::isInstance).count() > 2) {
                Task task = new Task(seal.getSealPos(), target);
                task.setPriority(seal.getPriority());
                task.setLifespan((short) 10);
                TaskHandler.addTask(level, task);
                this.wait = true;
                break;
            }
        }
    }

    private static boolean isValidTarget(LivingEntity target) {
        return SealGuard.isAnimal(target) && !(target instanceof Enemy) && !(target instanceof AbstractGolem)
                && !(target instanceof TamableAnimal pet && pet.isTame()) && !(target instanceof Animal animal && animal.isBaby());
    }

    @Override
    public void onTaskStarted(ServerLevel level, IGolemAPI golem, Task task) {
        if (task.getEntity() instanceof LivingEntity target && isValidTarget(target)) {
            golem.getGolemEntity().setTarget(target);
            golem.addRankXp(1);
        }
        task.setSuspended(true);
        this.wait = false;
    }

    @Override
    public boolean onTaskCompletion(ServerLevel level, IGolemAPI golem, Task task) {
        task.setSuspended(true);
        this.wait = false;
        return true;
    }

    @Override
    public void onTaskSuspension(ServerLevel level, Task task) {
        this.wait = false;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        return true;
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
        return List.of(EnumGolemTrait.FIGHTER, EnumGolemTrait.SMART);
    }
}
