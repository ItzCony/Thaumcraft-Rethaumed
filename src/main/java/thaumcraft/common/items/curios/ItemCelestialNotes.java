package thaumcraft.common.items.curios;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Port of 1.12.2 ItemCelestialNotes: one item per body or part of the sky that was observed. */
public class ItemCelestialNotes extends Item {
    private final String variant;

    public ItemCelestialNotes(Properties properties, String variant) {
        super(properties.overrideDescription("item.thaumcraft.celestial_notes"));
        this.variant = variant;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        out.accept(Component.translatable("item.celestial_notes." + this.variant + ".text").withStyle(ChatFormatting.AQUA));
    }
}
