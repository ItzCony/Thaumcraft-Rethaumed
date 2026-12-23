package thaumcraft.common.golems.seals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.EntityThaumcraftGolem;
import thaumcraft.common.golems.tasks.TaskHandler;

/** Port of 1.12.2 SealPickup: collects items that lie in its area. */
public class SealPickup extends SealFiltered implements ISealConfigArea {
    private int delay = new Random().nextInt(100);
    /** From the id of the task to the one of the item. */
    private final Map<Integer, Integer> itemEntities = new HashMap<>();

    public SealPickup() {
        super(itemToggles());
    }

    @Override
    public String getKey() {
        return "thaumcraft:pickup";
    }

    private boolean isWanted(ItemEntity item) {
        return !this.findMatch(List.of(item.getItem())).stack().isEmpty();
    }

    @Override
    public void tickSeal(ServerLevel level, ISealEntity seal) {
        if (this.delay++ % 5 == 0) {
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, GolemHelper.getBoundsForArea(seal))) {
                if (item.onGround() && !item.hasPickUpDelay() && !this.itemEntities.containsValue(item.getId()) && this.isWanted(item)) {
                    Task task = new Task(seal.getSealPos(), item);
                    task.setPriority(seal.getPriority());
                    this.itemEntities.put(task.getId(), item.getId());
                    TaskHandler.addTask(level, task);
                    break;
                }
            }
        }
        if (this.delay % 100 != 0) { // sic
            this.itemEntities.values().removeIf(id -> level.getEntity(id) == null);
        }
    }

    @Override
    public boolean onTaskCompletion(ServerLevel level, IGolemAPI golem, Task task) {
        ItemEntity item = this.getItemEntity(level, task);
        if (item != null && this.isWanted(item)) {
            ItemStack left = golem.holdItem(item.getItem().copy());
            if (left.isEmpty()) {
                item.discard();
            } else {
                item.setItem(left);
            }
            playPickup(level, golem, 2.0F);
            golem.swingArm();
        }
        task.setSuspended(true);
        this.itemEntities.remove(task.getId());
        // on to the next one at once
        EntityThaumcraftGolem entity = (EntityThaumcraftGolem) golem;
        for (Task next : TaskHandler.getEntityTasksSorted(level, null, entity)) {
            if (this.itemEntities.containsKey(next.getId()) && next.canGolemPerformTask(golem) && entity.isWithinHome(next.getPos())) {
                entity.takeTask(next);
                break;
            }
        }
        return true;
    }

    private @Nullable ItemEntity getItemEntity(Level level, Task task) {
        Integer id = this.itemEntities.get(task.getId());
        return id != null && level.getEntity(id) instanceof ItemEntity item ? item : null;
    }

    @Override
    public boolean canGolemPerformTask(IGolemAPI golem, Task task) {
        ItemEntity item = this.getItemEntity(golem.getGolemWorld(), task);
        return item != null && golem.canCarry(item.getItem(), true);
    }

    @Override
    public boolean canPlaceAt(Level level, BlockPos pos, Direction side) {
        return !level.isEmptyBlock(pos);
    }

    @Override
    public int[] getGuiCategories() {
        return new int[] {CAT_AREA, CAT_FILTER, CAT_PRIORITY, CAT_TAGS};
    }

    @Override
    public List<EnumGolemTrait> getForbiddenTags() {
        return List.of(EnumGolemTrait.CLUMSY);
    }
}
