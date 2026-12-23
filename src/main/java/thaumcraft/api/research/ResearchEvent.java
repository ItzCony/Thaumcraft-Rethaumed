package thaumcraft.api.research;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import thaumcraft.api.capabilities.PlayerKnowledge.KnowledgeType;

/** Port of 1.12.2 ResearchEvent: posted on the server before a player learns something. Cancel it to stop that. */
public abstract class ResearchEvent extends PlayerEvent implements ICancellableEvent {
    protected ResearchEvent(Player player) {
        super(player);
    }

    /** Points of knowledge are about to be added or taken. */
    public static class Knowledge extends ResearchEvent {
        private final KnowledgeType type;
        private final String category;
        private final int amount;

        public Knowledge(Player player, KnowledgeType type, String category, int amount) {
            super(player);
            this.type = type;
            this.category = category;
            this.amount = amount;
        }

        public KnowledgeType getType() {
            return this.type;
        }

        public String getCategory() {
            return this.category;
        }

        /** Raw points, not full ones. */
        public int getAmount() {
            return this.amount;
        }
    }

    /** A research is about to begin or to move one stage on. */
    public static class Research extends ResearchEvent {
        private final String researchKey;

        public Research(Player player, String researchKey) {
            super(player);
            this.researchKey = researchKey;
        }

        public String getResearchKey() {
            return this.researchKey;
        }
    }
}
