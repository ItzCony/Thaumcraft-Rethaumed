package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.common.lib.events.WarpEvents;

/** Port of 1.12.2 CardGlyphs. */
public class CardGlyphs extends TheorycraftCard {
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
        return formatted("card.glyph.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.glyph.text");
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        String[] s = ResearchCategories.CATEGORIES.keySet().toArray(new String[0]);
        data.addTotal(s[player.getRandom().nextInt(s.length)], Mth.nextInt(player.getRandom(), 10, 20));
        data.addTotal("ELDRITCH", Mth.nextInt(player.getRandom(), 10, 20));
        WarpEvents.addWarp(player, WarpType.TEMPORARY, 5);
        return true;
    }
}
