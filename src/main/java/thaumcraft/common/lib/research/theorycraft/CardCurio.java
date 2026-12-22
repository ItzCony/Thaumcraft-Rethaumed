package thaumcraft.common.lib.research.theorycraft;

import java.util.ArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.common.items.curios.ItemCurio;

/** Port of 1.12.2 CardCurio. */
public class CardCurio extends TheorycraftCard {
    ItemStack curio = ItemStack.EMPTY;

    @Override
    public void serialize(ValueOutput nbt) {
        super.serialize(nbt);
        nbt.store("stack", ItemStack.OPTIONAL_CODEC, this.curio);
    }

    @Override
    public void deserialize(ValueInput nbt) {
        super.deserialize(nbt);
        this.curio = nbt.read("stack", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    public int getInspirationCost() {
        return 1;
    }

    @Override
    public String getLocalizedName() {
        return formatted("card.curio.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.curio.text");
    }

    @Override
    public ItemStack[] getRequiredItems() {
        return new ItemStack[] {this.curio};
    }

    @Override
    public boolean[] getRequiredItemsConsumed() {
        return new boolean[] {true};
    }

    @Override
    public boolean initialize(Player player, ResearchTableData data) {
        RandomSource r = RandomSource.create(this.getSeed());
        ArrayList<ItemStack> curios = new ArrayList<>();

        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemCurio) {
                ItemStack c = stack.copy();
                c.setCount(1);
                curios.add(c);
            }
        }

        if (!curios.isEmpty()) {
            this.curio = curios.get(r.nextInt(curios.size()));
        }

        return !this.curio.isEmpty();
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        data.addTotal("BASICS", 5);
        String[] s = ResearchCategories.CATEGORIES.keySet().toArray(new String[0]);
        data.addTotal(s[player.getRandom().nextInt(s.length)], 5);
        String type = BuiltInRegistries.ITEM.getKey(this.curio.getItem()).getPath().replace("curio_", "");
        switch (type) {
            case "arcane":
                data.addTotal("AUROMANCY", Mth.nextInt(player.getRandom(), 25, 35));
                break;
            case "preserved":
                data.addTotal("ALCHEMY", Mth.nextInt(player.getRandom(), 25, 35));
                break;
            case "ancient":
                data.addTotal("GOLEMANCY", Mth.nextInt(player.getRandom(), 25, 35));
                break;
            case "eldritch":
                data.addTotal("ELDRITCH", Mth.nextInt(player.getRandom(), 25, 35));
                break;
            case "knowledge":
                data.addTotal("INFUSION", Mth.nextInt(player.getRandom(), 25, 35));
                break;
            case "twisted":
                data.addTotal("ARTIFICE", Mth.nextInt(player.getRandom(), 25, 35));
                break;
            case "rites":
                data.addTotal("ELDRITCH", Mth.nextInt(player.getRandom(), 15, 20));
                data.addTotal("AUROMANCY", Mth.nextInt(player.getRandom(), 10, 15));
                break;
            default:
                data.addTotal("BASICS", Mth.nextInt(player.getRandom(), 25, 35));
        }

        if (player.getRandom().nextBoolean()) {
            data.bonusDraws++;
        }

        if (player.getRandom().nextBoolean()) {
            data.bonusDraws++;
        }

        return true;
    }
}
