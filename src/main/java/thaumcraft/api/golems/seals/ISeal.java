package thaumcraft.api.golems.seals;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.tasks.Task;

/** Port of 1.12.2 ISeal: what a control seal has golems do. Each seal that is placed has one of its own. */
public interface ISeal {
    /** For example thaumcraft:fetch; its item is seal_fetch and the picture item/seals/seal_fetch. */
    String getKey();

    default Identifier getSealIcon() {
        return Identifier.parse(this.getKey()).withPath(path -> "item/seals/seal_" + path);
    }

    boolean canPlaceAt(Level level, BlockPos pos, Direction side);

    void tickSeal(ServerLevel level, ISealEntity seal);

    default void onTaskStarted(ServerLevel level, IGolemAPI golem, Task task) {}

    /** @return whether the task is done; otherwise the golem tries again in a while */
    boolean onTaskCompletion(ServerLevel level, IGolemAPI golem, Task task);

    /** The task ran out of time or was called off. */
    default void onTaskSuspension(ServerLevel level, Task task) {}

    boolean canGolemPerformTask(IGolemAPI golem, Task task);

    default void onRemoval(ServerLevel level, BlockPos pos, Direction side) {}

    default void readCustomNBT(ValueInput input) {}

    default void writeCustomNBT(ValueOutput output) {}

    /** The golem has to have them all. */
    default List<EnumGolemTrait> getRequiredTags() {
        return List.of();
    }

    /** The golem must have none of them. */
    default List<EnumGolemTrait> getForbiddenTags() {
        return List.of();
    }
}
