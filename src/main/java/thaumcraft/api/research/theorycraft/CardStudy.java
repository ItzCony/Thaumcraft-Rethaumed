package thaumcraft.api.research.theorycraft;

import java.util.ArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Port of 1.12.2 CardStudy. */
public class CardStudy extends TheorycraftCard {
    String cat = "BASICS";

    @Override
    public void serialize(ValueOutput nbt) {
        super.serialize(nbt);
        nbt.putString("cat", this.cat);
    }

    @Override
    public void deserialize(ValueInput nbt) {
        super.deserialize(nbt);
        this.cat = nbt.getStringOr("cat", "");
    }

    @Override
    public String getResearchCategory() {
        return this.cat;
    }

    @Override
    public boolean initialize(Player player, ResearchTableData data) {
        RandomSource r = RandomSource.create(this.getSeed());
        ArrayList<String> list = data.getAvailableCategories(player);
        this.cat = list.get(r.nextInt(list.size()));
        return this.cat != null;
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
        return unformatted("card.study.name", ChatFormatting.DARK_BLUE + "" + ChatFormatting.BOLD + formatted("tc.research_category." + this.cat) + ChatFormatting.RESET);
    }

    @Override
    public String getLocalizedText() {
        return unformatted("card.study.text", ChatFormatting.BOLD + formatted("tc.research_category." + this.cat) + ChatFormatting.RESET);
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        data.addTotal(this.cat, Mth.nextInt(player.getRandom(), 15, 25));
        return true;
    }
}
