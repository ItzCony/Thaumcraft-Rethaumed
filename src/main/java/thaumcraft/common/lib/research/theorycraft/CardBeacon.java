package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;

/** Port of 1.12.2 CardBeacon. */
public class CardBeacon extends TheorycraftCard {
    @Override
    public int getInspirationCost() {
        return -2;
    }

    @Override
    public boolean isAidOnly() {
        return true;
    }

    @Override
    public String getLocalizedName() {
        return formatted("card.beacon.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.beacon.text");
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        data.bonusDraws++;
        data.penaltyStart++;
        return true;
    }
}
