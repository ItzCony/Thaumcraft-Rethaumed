package thaumcraft.common.golems.seals;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISeal;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.ISealConfigToggles.SealToggle;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.ISealGui;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.tasks.TaskHandler;

/** Port of 1.12.2 SealGuard: attacks whoever comes into its area. */
public class SealGuard implements ISeal, ISealGui, ISealConfigArea {
    private final SealToggle[] props = {new SealToggle(true, "pmob", "golem.prop.mob"), new SealToggle(false, "panimal", "golem.prop.animal"),
            new SealToggle(false, "pplayer", "golem.prop.player")};
    private int delay = new Random().nextInt(22);

    @Override
    public String getKey() {
        return "thaumcraft:guard";
    }

    /** What {@link ISealConfigToggles} asks for in the advanced one. */
    public SealToggle[] getToggles() {
        return this.props;
    }

    /** 1.12 IAnimals: all creatures that are not hostile, villagers and golems of vanilla among them. */
    static boolean isAnimal(LivingEntity target) {
        MobCategory category = target.getType().getCategory();
        return category != MobCategory.MISC && category != MobCategory.MONSTER || target instanceof Animal || target instanceof Npc
                || target instanceof AbstractGolem;
    }

    @Override
    public void tickSeal(ServerLevel level, ISealEntity seal) {
        if (this.delay++ % 20 == 0) {
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, GolemHelper.getBoundsForArea(seal))) {
                if (this.isValidTarget(level, target)) {
                    Task task = new Task(seal.getSealPos(), target);
                    task.setPriority(seal.getPriority());
                    task.setLifespan((short) 10);
                    TaskHandler.addTask(level, task);
                }
            }
        }
    }

    private boolean isValidTarget(ServerLevel level, LivingEntity target) {
        return this.props[0].value && target instanceof Enemy
                || this.props[1].value && (isAnimal(target) || target instanceof Enemy) // sic: monsters were animals too
                || this.props[2].value && target instanceof Player && level.isPvpAllowed();
    }

    @Override
    public void onTaskStarted(ServerLevel level, IGolemAPI golem, Task task) {
        if (task.getEntity() instanceof LivingEntity target && this.isValidTarget(level, target)) {
            golem.getGolemEntity().setTarget(target);
            golem.addRankXp(1);
        }
        task.setSuspended(true);
    }

    @Override
    public boolean onTaskCompletion(ServerLevel level, IGolemAPI golem, Task task) {
        task.setSuspended(true);
        return true;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        return !golem.getGolemEntity().isAlliedTo(task.getEntity());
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
        return List.of(EnumGolemTrait.FIGHTER);
    }
}
