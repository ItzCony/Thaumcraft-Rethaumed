package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.common.lib.events.WarpEvents;

/** Port of 1.12.2 CardTruth. */
public class CardTruth extends TheorycraftCard {
    @Override
    public int getInspirationCost() {
        return 1;
    }

    @Override
    public String getResearchCategory() {
        return "ELDRITCH";
    }

    @Override
    public String getLocalizedName() {
        return formatted("card.truth.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.truth.text");
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        data.addTotal("ELDRITCH", Mth.nextInt(player.getRandom(), 10, 25));
        data.bonusDraws++;
        WarpEvents.addWarp(player, WarpType.TEMPORARY, 3);
        return true;
    }
}
