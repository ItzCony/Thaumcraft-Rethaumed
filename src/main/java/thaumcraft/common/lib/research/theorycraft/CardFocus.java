package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;

/** Port of 1.12.2 CardFocus. */
public class CardFocus extends TheorycraftCard {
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
        return formatted("card.focus.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.focus.text");
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        data.addTotal(this.getResearchCategory(), 15);
        data.bonusDraws++;
        return true;
    }
}
