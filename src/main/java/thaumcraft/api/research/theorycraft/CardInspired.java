package thaumcraft.api.research.theorycraft;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Port of 1.12.2 CardInspired. */
public class CardInspired extends TheorycraftCard {
    String cat = null;
    int amt;

    @Override
    public void serialize(ValueOutput nbt) {
        super.serialize(nbt);
        nbt.putString("cat", this.cat);
        nbt.putInt("amt", this.amt);
    }

    @Override
    public void deserialize(ValueInput nbt) {
        super.deserialize(nbt);
        this.cat = nbt.getStringOr("cat", "");
        this.amt = nbt.getIntOr("amt", 0);
    }

    @Override
    public String getResearchCategory() {
        return this.cat;
    }

    @Override
    public boolean initialize(Player player, ResearchTableData data) {
        if (data.categoryTotals.size() < 1) {
            return false;
        }

        int hVal = 0;
        String hKey = "";

        for (String category : data.categoryTotals.keySet()) {
            int q = data.getTotal(category);
            if (q > hVal) {
                hVal = q;
                hKey = category;
            }
        }

        this.cat = hKey;
        this.amt = 10 + hVal / 2;
        return true;
    }

    @Override
    public int getInspirationCost() {
        return 2;
    }

    @Override
    public String getLocalizedName() {
        return unformatted("card.inspired.name");
    }

    @Override
    public String getLocalizedText() {
        return unformatted("card.inspired.text", this.amt, ChatFormatting.BOLD + formatted("tc.research_category." + this.cat) + ChatFormatting.RESET);
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        data.addTotal(this.cat, this.amt);
        return true;
    }
}
