package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.common.tiles.crafting.TileResearchTable;

/** Port of 1.12.2 CardScripting. */
public class CardScripting extends TheorycraftCard {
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
        return formatted("card.scripting.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.scripting.text");
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        if (data.table instanceof TileResearchTable table
                && table.getItem(0).getDamageValue() < table.getItem(0).getMaxDamage()
                && !table.getItem(1).isEmpty()) {
            table.consumeInkFromTable();
            table.consumePaperFromTable();
            data.addTotal(this.getResearchCategory(), 25);
            return true;
        } else {
            return false;
        }
    }
}
