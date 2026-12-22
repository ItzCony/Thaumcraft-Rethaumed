package thaumcraft.common.lib.research.theorycraft;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.common.lib.events.WarpEvents;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 CardCelestial. */
public class CardCelestial extends TheorycraftCard {
    int md1;
    int md2;
    String cat = "BASICS";

    @Override
    public void serialize(ValueOutput nbt) {
        super.serialize(nbt);
        nbt.putInt("md1", this.md1);
        nbt.putInt("md2", this.md2);
        nbt.putString("cat", this.cat);
    }

    @Override
    public void deserialize(ValueInput nbt) {
        super.deserialize(nbt);
        this.md1 = nbt.getIntOr("md1", 0);
        this.md2 = nbt.getIntOr("md2", 0);
        this.cat = nbt.getStringOr("cat", "");
    }

    @Override
    public String getResearchCategory() {
        return this.cat;
    }

    @Override
    public boolean initialize(Player player, ResearchTableData data) {
        if (!data.categoryTotals.isEmpty() && ThaumcraftCapabilities.getKnowledge(player).isResearchKnown("CELESTIALSCANNING")) {
            RandomSource r = RandomSource.create(this.getSeed());
            this.md1 = Mth.nextInt(r, 0, 12);
            this.md2 = this.md1;

            while (this.md1 == this.md2) {
                this.md2 = Mth.nextInt(r, 0, 12);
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
            return this.cat != null;
        } else {
            return false;
        }
    }

    @Override
    public int getInspirationCost() {
        return 1;
    }

    @Override
    public String getLocalizedName() {
        return formatted("card.celestial.name");
    }

    @Override
    public String getLocalizedText() {
        return unformatted("card.celestial.text", ChatFormatting.BOLD + formatted("tc.research_category." + this.cat) + ChatFormatting.RESET);
    }

    @Override
    public ItemStack[] getRequiredItems() {
        return new ItemStack[] {note(this.md1), note(this.md2)};
    }

    @Override
    public boolean[] getRequiredItemsConsumed() {
        return new boolean[] {true, true};
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        data.addTotal(this.getResearchCategory(), Mth.nextInt(player.getRandom(), 25, 50));
        boolean sun = this.md1 == 0 || this.md2 == 0;
        boolean moon = this.md1 > 4 || this.md2 > 4;
        boolean stars = this.md1 > 0 && this.md1 < 5 || this.md2 > 0 && this.md2 < 5;
        if (stars) {
            int amt = Mth.nextInt(player.getRandom(), 0, 5);
            data.addTotal("ELDRITCH", amt * 2);
            WarpEvents.addWarp(player, WarpType.TEMPORARY, amt);
        }

        if (sun) {
            data.penaltyStart++;
        }

        if (moon) {
            data.bonusDraws++;
        }

        return true;
    }

    /** The notes by their 1.12 metadata: the sun, four of the stars, eight of the moon. */
    private static ItemStack note(int md) {
        return List.copyOf(ModItems.CELESTIAL_NOTES.values()).get(md).toStack();
    }
}
