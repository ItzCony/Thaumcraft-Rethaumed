package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;

/** Port of 1.12.2 CardSpellbinding. */
public class CardSpellbinding extends TheorycraftCard {
    @Override
    public int getInspirationCost() {
        return 1;
    }

    @Override
    public String getResearchCategory() {
        return "AUROMANCY";
    }

    @Override
    public String getLocalizedName() {
        return formatted("card.spellbinding.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.spellbinding.text");
    }

    @Override
    public boolean initialize(Player player, ResearchTableData data) {
        return player.experienceLevel > 0;
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        if (player.experienceLevel <= 0) {
            return false;
        }

        int l = Math.min(5, player.experienceLevel);
        data.addTotal(this.getResearchCategory(), l * 5);
        player.giveExperienceLevels(-l);
        return true;
    }
}
