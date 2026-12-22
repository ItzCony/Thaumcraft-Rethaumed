package thaumcraft.api.research.theorycraft;

import java.util.ArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.api.capabilities.PlayerKnowledge.KnowledgeType;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;
import thaumcraft.common.lib.research.ResearchManager;

/** Port of 1.12.2 CardAnalyze. */
public class CardAnalyze extends TheorycraftCard {
    String cat = null;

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
        ArrayList<String> cats = new ArrayList<>();

        for (ResearchCategory rc : ResearchCategories.CATEGORIES.values()) {
            // sic: 1.12 asked about the category of the card, which is not chosen yet, so this card is never drawn
            if (!rc.key().equals("BASICS") && ThaumcraftCapabilities.getKnowledge(player).getKnowledge(KnowledgeType.OBSERVATION, this.cat) > 0) {
                cats.add(rc.key());
            }
        }

        if (cats.size() > 0) {
            this.cat = cats.get(r.nextInt(cats.size()));
        }

        return this.cat != null;
    }

    @Override
    public int getInspirationCost() {
        return 2;
    }

    @Override
    public String getLocalizedName() {
        return unformatted("card.analyze.name", ChatFormatting.DARK_BLUE + "" + ChatFormatting.BOLD + formatted("tc.research_category." + this.cat) + ChatFormatting.RESET);
    }

    @Override
    public String getLocalizedText() {
        return unformatted("card.analyze.text", ChatFormatting.BOLD + formatted("tc.research_category." + this.cat) + ChatFormatting.RESET, ChatFormatting.BOLD + formatted("tc.research_category.BASICS") + ChatFormatting.RESET);
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        int k = ThaumcraftCapabilities.getKnowledge(player).getKnowledge(KnowledgeType.OBSERVATION, this.cat);
        if (k >= 1) {
            data.addTotal("BASICS", 5);
            ResearchManager.addKnowledge(player, KnowledgeType.OBSERVATION, this.cat, -KnowledgeType.OBSERVATION.progression);
            data.addTotal(this.cat, Mth.nextInt(player.getRandom(), 25, 50));
            return true;
        } else {
            return false;
        }
    }
}
