package thaumcraft.api.capabilities;

import net.minecraft.world.entity.player.Player;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.init.ModAttachments;

/** Port of the 1.12.2 ThaumcraftCapabilities research questions. Works on both sides. */
public final class ThaumcraftCapabilities {
    public static PlayerWarp getWarp(Player player) {
        return player.getData(ModAttachments.WARP);
    }

    public static PlayerKnowledge getKnowledge(Player player) {
        return player.getData(ModAttachments.KNOWLEDGE);
    }

    /** Known and past its last stage; research without an entry (scans, milestones) is complete once known. */
    public static boolean isResearchComplete(Player player, String key) {
        PlayerKnowledge knowledge = getKnowledge(player);
        if (!knowledge.isResearchKnown(key)) {
            return false;
        }
        ResearchEntry entry = ResearchCategories.getResearch(player, key);
        return entry == null || entry.stages().isEmpty() || knowledge.getResearchStage(key) > entry.stages().size();
    }

    /**
     * Whether the player finished {@code research}; {@code KEY@2} asks for a stage instead, {@code A&&B} for both
     * and {@code A||B} for either.
     */
    public static boolean knowsResearchStrict(Player player, String research) {
        if (research.contains("&&")) {
            for (String part : research.split("&&")) {
                if (!knowsResearchStrict(player, part)) return false;
            }
            return true;
        }
        if (research.contains("||")) {
            for (String part : research.split("\\|\\|")) {
                if (knowsResearchStrict(player, part)) return true;
            }
            return false;
        }
        return research.isEmpty()
                || (research.contains("@") ? getKnowledge(player).isResearchKnown(research) : isResearchComplete(player, research));
    }

    private ThaumcraftCapabilities() {}
}
