package thaumcraft.api.research;

import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 IScanThing: something the Thaumometer recognises. */
@FunctionalInterface
public interface IScanThing {
    /**
     * @param obj an Entity, an ItemStack, a BlockPos, or null for the empty sky
     * @return the research the scan unlocks, or null when this is not such a thing (1.12 checkThing + getResearchKey)
     */
    @Nullable String getResearchKey(Player player, @Nullable Object obj);

    /** Server only, after the research was unlocked. */
    default void onSuccess(Player player, @Nullable Object obj) {}
}
