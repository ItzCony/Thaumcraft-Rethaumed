package thaumcraft.api.crafting;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Port of 1.12.2 {@code thaumcraft.api.crafting.IDustTrigger}: something that happens when a player uses Salis Mundus
 * on a block (cauldron to crucible, multiblock assembly, ...). Triggers are tried in registration order.
 */
public interface IDustTrigger {
    List<IDustTrigger> TRIGGERS = new CopyOnWriteArrayList<>();

    /** Whether the trigger applies to the block the player clicked, and where the structure sits relative to it. Both sides. */
    @Nullable Placement getValidFace(Level level, Player player, BlockPos pos, Direction face);

    /** Server only, after the dust has been used up. */
    void execute(ServerLevel level, Player player, BlockPos pos, Placement placement, Direction face);

    /** Client only: blocks that get a sparkle effect. */
    default List<BlockPos> sparkle(Level level, Player player, BlockPos pos, Placement placement) {
        return List.of(pos);
    }

    static void registerDustTrigger(IDustTrigger trigger) {
        TRIGGERS.add(trigger);
    }

    record Placement(int xOffset, int yOffset, int zOffset, @Nullable Direction facing) {}
}
