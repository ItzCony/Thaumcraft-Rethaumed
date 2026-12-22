package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;

/** Port of 1.12.2 CardEnchantment. */
public class CardEnchantment extends TheorycraftCard {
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
        return formatted("card.enchantment.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.enchantment.text");
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        if (player.experienceLevel >= 5) {
            player.giveExperienceLevels(-5);
            data.addTotal("INFUSION", Mth.nextInt(player.getRandom(), 15, 20));
            data.addTotal("AUROMANCY", Mth.nextInt(player.getRandom(), 15, 20));
            return true;
        } else {
            return false;
        }
    }
}
