package thaumcraft.common.items.armor;

import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.ThaumcraftMaterials;
import thaumcraft.api.items.IVisDiscountGear;

/**
 * Port of 1.12.2 ItemRobeArmor. The purple of the cloth is a colour like any other: dyes mix with it, as 1.12
 * RecipesRobeArmorDyes did, so every robe carries it from the start.
 */
public class ItemRobeArmor extends Item implements IVisDiscountGear {
    private static final DyedItemColor PURPLE = new DyedItemColor(0x6A3880);
    private final int visDiscount;

    public ItemRobeArmor(Properties properties, ArmorType type) {
        this(properties, ThaumcraftMaterials.special("robes", ThaumcraftMaterials.REPAIRS_ROBES), type, type == ArmorType.BOOTS ? 2 : 3);
    }

    protected ItemRobeArmor(Properties properties, ArmorMaterial material, ArmorType type, int visDiscount) {
        super(properties.humanoidArmor(material, type)
                .component(DataComponents.DYED_COLOR, PURPLE)
                .component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.DYED_COLOR, true)));
        this.visDiscount = visDiscount;
    }

    @Override
    public int getVisDiscount(ItemStack stack, @Nullable Player player) {
        return this.visDiscount;
    }

    /** A cauldron washes the dye out. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        if (!state.is(Blocks.WATER_CAULDRON)) {
            return super.onItemUseFirst(stack, context);
        }
        if (!context.getLevel().isClientSide()) {
            stack.set(DataComponents.DYED_COLOR, PURPLE);
            LayeredCauldronBlock.lowerFillLevel(state, context.getLevel(), context.getClickedPos());
        }
        return InteractionResult.SUCCESS;
    }

    /** Only who was dyed says so. */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        DyedItemColor color = stack.get(DataComponents.DYED_COLOR);
        if (color != null && !color.equals(PURPLE)) {
            color.addToTooltip(context, builder, flag, stack);
        }
        super.appendHoverText(stack, context, display, builder, flag);
    }
}
