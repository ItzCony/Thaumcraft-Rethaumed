package thaumcraft.common.lib.research.theorycraft;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.TheorycraftCard;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 CardInfuse. */
public class CardInfuse extends TheorycraftCard {
    Aspect aspect;
    ItemStack stack = ItemStack.EMPTY;
    static ItemStack[] options = new ItemStack[] {
        new ItemStack(ModItems.ALUMENTUM.get()),
        new ItemStack(ModBlocks.NITOR.get(DyeColor.YELLOW).get()),
        new ItemStack(ModItems.AMBER.get()),
        new ItemStack(ModItems.BRAIN.get()),
        new ItemStack(ModItems.FABRIC.get()),
        new ItemStack(ModItems.SALIS_MUNDUS.get()),
        new ItemStack(ModItems.INGOT_THAUMIUM.get()),
        new ItemStack(ModItems.INGOT_BRASS.get()),
        new ItemStack(ModItems.QUICKSILVER.get()),
        new ItemStack(Items.GOLD_INGOT),
        new ItemStack(Items.IRON_INGOT),
        new ItemStack(Items.DIAMOND),
        new ItemStack(Items.EMERALD),
        new ItemStack(Items.BLAZE_ROD),
        new ItemStack(Items.LEATHER),
        new ItemStack(Items.WHITE_WOOL),
        new ItemStack(Items.BRICK),
        new ItemStack(Items.ARROW),
        new ItemStack(Items.EGG),
        new ItemStack(Items.FEATHER),
        new ItemStack(Items.GLOWSTONE_DUST),
        new ItemStack(Items.REDSTONE),
        new ItemStack(Items.GHAST_TEAR),
        new ItemStack(Items.GUNPOWDER),
        new ItemStack(Items.BOW),
        new ItemStack(Items.GOLDEN_SWORD),
        new ItemStack(Items.IRON_SWORD),
        new ItemStack(Items.IRON_PICKAXE),
        new ItemStack(Items.GOLDEN_PICKAXE),
        new ItemStack(Items.QUARTZ),
        new ItemStack(Items.APPLE)
    };

    @Override
    public void serialize(ValueOutput nbt) {
        super.serialize(nbt);
        nbt.putString("aspect", this.aspect.getTag());
        nbt.store("stack", ItemStack.OPTIONAL_CODEC, this.stack);
    }

    @Override
    public void deserialize(ValueInput nbt) {
        super.deserialize(nbt);
        this.aspect = Aspect.getAspect(nbt.getStringOr("aspect", ""));
        this.stack = nbt.read("stack", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    public boolean initialize(Player player, ResearchTableData data) {
        RandomSource r = RandomSource.create(this.getSeed());
        int num = r.nextInt(Aspect.getCompoundAspects().size());
        this.aspect = Aspect.getCompoundAspects().get(num);
        this.stack = options[r.nextInt(options.length)].copy();
        return this.aspect != null && this.stack != null;
    }

    @Override
    public int getInspirationCost() {
        return 1;
    }

    @Override
    public String getResearchCategory() {
        return "INFUSION";
    }

    @Override
    public String getLocalizedName() {
        return formatted("card.infuse.name");
    }

    @Override
    public String getLocalizedText() {
        return formatted("card.infuse.text", ChatFormatting.BOLD + this.aspect.getName() + ChatFormatting.RESET, this.stack.getHoverName().getString(), this.getVal());
    }

    private int getVal() {
        int q = 10;

        try {
            q = (int) (q + Math.sqrt(ThaumcraftCraftingManager.getObjectTags(this.stack).visSize()) * 1.5);
        } catch (Exception e) {
        }

        return q;
    }

    @Override
    public ItemStack[] getRequiredItems() {
        return new ItemStack[] {this.stack, ModItems.PHIAL.get().makeStack(this.aspect)};
    }

    @Override
    public boolean[] getRequiredItemsConsumed() {
        return new boolean[] {true, true};
    }

    @Override
    public boolean activate(ServerPlayer player, ResearchTableData data) {
        data.addTotal(this.getResearchCategory(), this.getVal());
        return true;
    }
}
