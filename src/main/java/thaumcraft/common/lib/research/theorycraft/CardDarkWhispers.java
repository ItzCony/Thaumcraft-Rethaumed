package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.common.lib.events.WarpEvents;

/** Port of 1.12.2 CardDarkWhispers. */
public class CardDarkWhispers extends TheorycraftCard {
    @Override
    public boolean isAidOnly() {
        return true;
    }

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
        return formatted("card.darkwhisper.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.darkwhisper.text");
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        int l = player.experienceLevel;
        player.giveExperienceLevels(-(10 + l));
        if (l > 0) {
            for (String k : ResearchCategories.CATEGORIES.keySet()) {
                if (!player.getRandom().nextBoolean()) {
                    data.addTotal(k, Mth.nextInt(player.getRandom(), 0, Math.max(1, (int) Math.sqrt(l))));
                }
            }
        }

        data.addTotal("ELDRITCH", Mth.nextInt(player.getRandom(), Math.max(1, l / 5), Math.max(5, l / 2)));
        WarpEvents.addWarp(player, WarpType.NORMAL, Math.max(1, (int) Math.sqrt(l)));
        if (player.getRandom().nextBoolean()) {
            data.bonusDraws++;
        }

        return true;
    }
}
