package thaumcraft.api.research.theorycraft;

import java.util.ArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Port of 1.12.2 CardReject. */
public class CardReject extends TheorycraftCard {
    private String cat1;

    @Override
    public void serialize(ValueOutput nbt) {
        super.serialize(nbt);
        nbt.putString("cat", this.cat1);
    }

    @Override
    public void deserialize(ValueInput nbt) {
        super.deserialize(nbt);
        this.cat1 = nbt.getStringOr("cat", "");
    }

    @Override
    public int getInspirationCost() {
        return 0;
    }

    @Override
    public String getLocalizedName() {
        return unformatted("card.reject.name", ChatFormatting.DARK_BLUE + "" + ChatFormatting.BOLD + unformatted("tc.research_category." + this.cat1) + ChatFormatting.RESET + "" + ChatFormatting.BOLD);
    }

    @Override
    public String getLocalizedText() {
        return unformatted("card.reject.text", ChatFormatting.BOLD + formatted("tc.research_category." + this.cat1) + ChatFormatting.RESET);
    }

    @Override
    public boolean initialize(Player player, ResearchTableData data) {
        ArrayList<String> s = new ArrayList<>();

        for (String c : data.categoryTotals.keySet()) {
            if (!data.categoriesBlocked.contains(c)) {
                s.add(c);
            }
        }

        if (s.size() < 1) {
            return false;
        }

        RandomSource r = RandomSource.create(this.getSeed());
        this.cat1 = s.get(r.nextInt(s.size()));
        return this.cat1 != null;
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        if (this.cat1 == null) {
            return false;
        }

        data.addTotal("BASICS", 5);
        data.categoriesBlocked.add(this.cat1);
        return true;
    }
}
