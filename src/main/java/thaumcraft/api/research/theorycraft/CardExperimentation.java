package thaumcraft.api.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import thaumcraft.api.research.ResearchCategories;

/** Port of 1.12.2 CardExperimentation. */
public class CardExperimentation extends TheorycraftCard {
    @Override
    public int getInspirationCost() {
        return 2;
    }

    @Override
    public String getLocalizedName() {
        return unformatted("card.experimentation.name");
    }

    @Override
    public String getLocalizedText() {
        return unformatted("card.experimentation.text");
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        try {
            String[] s = ResearchCategories.CATEGORIES.keySet().toArray(new String[0]);
            String cat = s[player.getRandom().nextInt(s.length)];
            data.addTotal(cat, Mth.nextInt(player.getRandom(), 15, 30));
            data.addTotal("BASICS", Mth.nextInt(player.getRandom(), 1, 10));
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
