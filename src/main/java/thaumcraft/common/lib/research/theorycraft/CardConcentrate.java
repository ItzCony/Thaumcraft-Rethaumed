package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 CardConcentrate. */
public class CardConcentrate extends TheorycraftCard {
    Aspect aspect;

    @Override
    public void serialize(ValueOutput nbt) {
        super.serialize(nbt);
        nbt.putString("aspect", this.aspect.getTag());
    }

    @Override
    public void deserialize(ValueInput nbt) {
        super.deserialize(nbt);
        this.aspect = Aspect.getAspect(nbt.getStringOr("aspect", ""));
    }

    @Override
    public boolean initialize(Player player, ResearchTableData data) {
        RandomSource r = RandomSource.create(this.getSeed());
        int num = r.nextInt(Aspect.getCompoundAspects().size());
        this.aspect = Aspect.getCompoundAspects().get(num);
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
        return formatted("card.concentrate.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.concentrate.text", ChatFormatting.BOLD + this.aspect.getName() + ChatFormatting.RESET);
    }

    @Override
    public ItemStack[] getRequiredItems() {
        return new ItemStack[] {ModItems.CRYSTAL_ESSENCE.get().makeStack(this.aspect)};
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        data.addTotal(this.getResearchCategory(), 15);
        data.bonusDraws++;
        if (player.getRandom().nextFloat() < 0.33) {
            data.addInspiration(1);
        }

        return true;
    }
}
