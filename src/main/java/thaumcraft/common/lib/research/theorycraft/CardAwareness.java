package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.common.lib.events.WarpEvents;

/** Port of 1.12.2 CardAwareness. */
public class CardAwareness extends TheorycraftCard {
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
        return formatted("card.awareness.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.awareness.text");
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        data.addTotal(this.getResearchCategory(), 20);
        if (player.getRandom().nextFloat() < 0.33) {
            data.addTotal("ELDRITCH", Mth.nextInt(player.getRandom(), 1, 5));
            WarpEvents.addWarp(player, WarpType.NORMAL, 1);
        }

        return true;
    }
}
