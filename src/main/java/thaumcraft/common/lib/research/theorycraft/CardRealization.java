package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.common.lib.events.WarpEvents;

/** Port of 1.12.2 CardRealization. */
public class CardRealization extends TheorycraftCard {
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
        return formatted("card.realization.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.realization.text");
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        String[] s = ResearchCategories.CATEGORIES.keySet().toArray(new String[0]);
        data.addTotal(s[player.getRandom().nextInt(s.length)], Mth.nextInt(player.getRandom(), 5, 10));
        data.addTotal(s[player.getRandom().nextInt(s.length)], Mth.nextInt(player.getRandom(), 5, 10));
        data.addTotal("ELDRITCH", 15);
        WarpEvents.addWarp(player, WarpType.TEMPORARY, 5);
        if (player.getRandom().nextBoolean()) {
            WarpEvents.addWarp(player, WarpType.NORMAL, 1);
        }

        return true;
    }
}
