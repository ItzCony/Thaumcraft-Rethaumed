package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 CardTinker. */
public class CardTinker extends TheorycraftCard {
    ItemStack stack = ItemStack.EMPTY;
    static ItemStack[] options = new ItemStack[] {
        new ItemStack(ModItems.VIS_RESONATOR.get()),
        new ItemStack(ModItems.THAUMOMETER.get()),
        new ItemStack(Blocks.ANVIL),
        new ItemStack(Blocks.ACTIVATOR_RAIL),
        new ItemStack(Blocks.DISPENSER),
        new ItemStack(Blocks.DROPPER),
        new ItemStack(Blocks.ENCHANTING_TABLE),
        new ItemStack(Blocks.ENDER_CHEST),
        new ItemStack(Blocks.JUKEBOX),
        new ItemStack(Blocks.DAYLIGHT_DETECTOR),
        new ItemStack(Blocks.PISTON),
        new ItemStack(Blocks.HOPPER),
        new ItemStack(Blocks.STICKY_PISTON),
        new ItemStack(Items.MAP),
        new ItemStack(Items.COMPASS),
        new ItemStack(Items.TNT_MINECART),
        new ItemStack(Items.COMPARATOR),
        new ItemStack(Items.CLOCK)
    };

    @Override
    public void serialize(ValueOutput nbt) {
        super.serialize(nbt);
        nbt.store("stack", ItemStack.OPTIONAL_CODEC, this.stack);
    }

    @Override
    public void deserialize(ValueInput nbt) {
        super.deserialize(nbt);
        this.stack = nbt.read("stack", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    public boolean initialize(Player player, ResearchTableData data) {
        RandomSource r = RandomSource.create(this.getSeed());
        this.stack = options[r.nextInt(options.length)].copy();
        return this.stack != null;
    }

    @Override
    public int getInspirationCost() {
        return 1;
    }

    @Override
    public String getResearchCategory() {
        return "ARTIFICE";
    }

    private int getVal() {
        int q = 0;

        try {
            q = (int) (q + Math.sqrt(ThaumcraftCraftingManager.getObjectTags(this.stack).visSize()));
        } catch (Exception e) {
        }

        return q;
    }

    @Override
    public String getLocalizedName() {
        return formatted("card.tinker.name");
    }

    @Override
    public String getLocalizedText() {
        int a = this.getVal() * 2;
        int b = a + 10;
        return formatted("card.tinker.text", a, b);
    }

    @Override
    public ItemStack[] getRequiredItems() {
        return new ItemStack[] {this.stack};
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        int q = this.getVal() * 2;
        data.addTotal(this.getResearchCategory(), Mth.nextInt(player.getRandom(), q, q + 10));
        return true;
    }
}
