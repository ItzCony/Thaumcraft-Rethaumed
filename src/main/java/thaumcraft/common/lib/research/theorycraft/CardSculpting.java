package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;

/** Port of 1.12.2 CardSculpting. */
public class CardSculpting extends TheorycraftCard {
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
        return formatted("card.sculpting.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.sculpting.text");
    }

    @Override
    public ItemStack[] getRequiredItems() {
        return new ItemStack[] {new ItemStack(Items.CLAY_BALL)};
    }

    @Override
    public boolean[] getRequiredItemsConsumed() {
        return new boolean[] {true};
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        data.addTotal(this.getResearchCategory(), 20);
        data.bonusDraws++;
        return true;
    }
}
