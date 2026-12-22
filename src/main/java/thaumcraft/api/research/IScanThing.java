package thaumcraft.api.research;

import java.util.List;

import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 IScanThing: something the Thaumometer recognises. */
@FunctionalInterface
public interface IScanThing {
    /**
     * @param obj an Entity, an ItemStack, a BlockPos, or null for the empty sky
     * @return the research the scan unlocks, empty when this is not such a thing (1.12 checkThing + getResearchKey);
     *         "" for a thing that does everything in {@link #onSuccess}, the message to the player included
     */
    List<String> getResearchKeys(Player player, @Nullable Object obj);

    /** Server only, after each research that was unlocked. */
    default void onSuccess(Player player, @Nullable Object obj) {}
}
