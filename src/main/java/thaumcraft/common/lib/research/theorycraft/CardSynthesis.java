package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 CardSynthesis. */
public class CardSynthesis extends TheorycraftCard {
    Aspect aspect1;
    Aspect aspect2;
    Aspect aspect3;

    @Override
    public void serialize(ValueOutput nbt) {
        super.serialize(nbt);
        nbt.putString("aspect1", this.aspect1.getTag());
        nbt.putString("aspect2", this.aspect2.getTag());
        nbt.putString("aspect3", this.aspect3.getTag());
    }

    @Override
    public void deserialize(ValueInput nbt) {
        super.deserialize(nbt);
        this.aspect1 = Aspect.getAspect(nbt.getStringOr("aspect1", ""));
        this.aspect2 = Aspect.getAspect(nbt.getStringOr("aspect2", ""));
        this.aspect3 = Aspect.getAspect(nbt.getStringOr("aspect3", ""));
    }

    @Override
    public boolean initialize(Player player, ResearchTableData data) {
        RandomSource r = RandomSource.create(this.getSeed());
        int num = Mth.nextInt(r, 0, Aspect.getCompoundAspects().size() - 1);
        this.aspect3 = Aspect.getCompoundAspects().get(num);
        this.aspect1 = this.aspect3.getComponents()[0];
        this.aspect2 = this.aspect3.getComponents()[1];
        return true;
    }

    @Override
    public int getInspirationCost() {
        return 1;
    }

    @Override
    public String getResearchCategory() {
        return "ALCHEMY";
    }

    @Override
    public String getLocalizedName() {
        return unformatted("card.synthesis.name");
    }

    @Override
    public String getLocalizedText() {
        return unformatted("card.synthesis.text", ChatFormatting.BOLD + this.aspect1.getName() + ChatFormatting.RESET, ChatFormatting.BOLD + this.aspect2.getName() + ChatFormatting.RESET);
    }

    @Override
    public ItemStack[] getRequiredItems() {
        return new ItemStack[] {ModItems.CRYSTAL_ESSENCE.get().makeStack(this.aspect1), ModItems.CRYSTAL_ESSENCE.get().makeStack(this.aspect2)};
    }

    @Override
    public boolean[] getRequiredItemsConsumed() {
        return new boolean[] {true, true};
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        ItemStack res = ModItems.CRYSTAL_ESSENCE.get().makeStack(this.aspect3);
        data.addTotal(this.getResearchCategory(), 40);
        if (player.getRandom().nextFloat() < 0.33) {
            data.addInspiration(1);
        }

        if (!player.getInventory().add(res)) {
            player.drop(res, true);
        }

        return true;
    }
}
