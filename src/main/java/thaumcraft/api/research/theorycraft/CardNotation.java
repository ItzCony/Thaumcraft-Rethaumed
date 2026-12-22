package thaumcraft.api.research.theorycraft;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Port of 1.12.2 CardNotation. */
public class CardNotation extends TheorycraftCard {
    private String cat1;
    private String cat2;

    @Override
    public void serialize(ValueOutput nbt) {
        super.serialize(nbt);
        nbt.putString("cat1", this.cat1);
        nbt.putString("cat2", this.cat2);
    }

    @Override
    public void deserialize(ValueInput nbt) {
        super.deserialize(nbt);
        this.cat1 = nbt.getStringOr("cat1", "");
        this.cat2 = nbt.getStringOr("cat2", "");
    }

    @Override
    public boolean isAidOnly() {
        return true;
    }

    @Override
    public int getInspirationCost() {
        return 1;
    }

    @Override
    public String getLocalizedName() {
        return unformatted("card.notation.name");
    }

    @Override
    public String getLocalizedText() {
        return unformatted("card.notation.text", ChatFormatting.BOLD + formatted("tc.research_category." + this.cat1) + ChatFormatting.RESET, ChatFormatting.BOLD + formatted("tc.research_category." + this.cat2) + ChatFormatting.RESET);
    }

    @Override
    public boolean initialize(Player player, ResearchTableData data) {
        if (data.categoryTotals.size() < 2) {
            return false;
        }

        int lVal = Integer.MAX_VALUE;
        String lKey = "";
        int hVal = 0;
        String hKey = "";

        for (String category : data.categoryTotals.keySet()) {
            int q = data.getTotal(category);
            if (q < lVal) {
                lVal = q;
                lKey = category;
            }

            if (q > hVal) {
                hVal = q;
                hKey = category;
            }
        }

        if (!hKey.equals(lKey) && lVal > 0) {
            this.cat1 = lKey;
            this.cat2 = hKey;
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        if (this.cat1 != null && this.cat2 != null) {
            int lVal = data.getTotal(this.cat1);
            data.addTotal(this.cat1, -lVal);
            data.addTotal(this.cat2, lVal / 2 + Mth.nextInt(player.getRandom(), 0, lVal / 2));
            return true;
        } else {
            return false;
        }
    }
}
