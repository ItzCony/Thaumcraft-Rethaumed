package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;

/** Port of 1.12.2 CardSynergy. */
public class CardSynergy extends TheorycraftCard {
    @Override
    public int getInspirationCost() {
        return 1;
    }

    @Override
    public String getResearchCategory() {
        return "GOLEMANCY";
    }

    @Override
    public String getLocalizedName() {
        return formatted("card.synergy.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.synergy.text");
    }

    @Override
    public boolean initialize(Player player, ResearchTableData data) {
        int tot = 0;
        tot += data.getTotal("ARTIFICE");
        tot += data.getTotal("ALCHEMY");
        tot += data.getTotal("INFUSION");
        return tot >= 15;
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        int tot = 0;
        tot += data.getTotal("ARTIFICE");
        tot += data.getTotal("ALCHEMY");
        tot += data.getTotal("INFUSION");
        if (tot < 15) {
            return false;
        }

        tot = 15;
        String[] cats = new String[]{"ARTIFICE", "ALCHEMY", "INFUSION"};
        int tries = 0;

        while (tot > 0 && tries < 1000) {
            tries++;

            for (String category : cats) {
                if (data.getTotal(category) > 0) {
                    data.addTotal(category, -1);
                    if (--tot <= 0) {
                        break;
                    }
                }
            }
        }

        data.addTotal("GOLEMANCY", 30);
        data.penaltyStart++;
        return true;
    }
}
