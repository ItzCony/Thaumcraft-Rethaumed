package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;

/** Port of 1.12.2 CardDragonEgg. */
public class CardDragonEgg extends TheorycraftCard {
    @Override
    public int getInspirationCost() {
        return 1;
    }

    @Override
    public boolean isAidOnly() {
        return true;
    }

    @Override
    public String getLocalizedName() {
        return formatted("card.dragonegg.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.dragonegg.text");
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        String[] s = ResearchCategories.CATEGORIES.keySet().toArray(new String[0]);

        for (int a = 0; a < 10; a++) {
            String cat = s[player.getRandom().nextInt(s.length)];
            data.addTotal(cat, Mth.nextInt(player.getRandom(), 2, 5));
        }

        return true;
    }
}
