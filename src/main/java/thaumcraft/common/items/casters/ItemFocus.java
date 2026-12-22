package thaumcraft.common.items.casters;

import java.text.DecimalFormat;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.casters.FocusEffect;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusMediumRoot;
import thaumcraft.api.casters.FocusModSplit;
import thaumcraft.api.casters.FocusNode;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.IFocusElement;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.init.ModDataComponents;

/** Port of 1.12.2 ItemFocus. */
public class ItemFocus extends Item {
    private final int maxComplexity;

    public ItemFocus(Properties properties, int maxComplexity) {
        super(properties.stacksTo(1));
        this.maxComplexity = maxComplexity;
    }

    public int getMaxComplexity() {
        return this.maxComplexity;
    }

    /** White for a blank one. */
    public static int getFocusColor(ItemStack stack) {
        FocusPackage pack = getPackage(stack);
        return pack == null ? 0xFFFFFF : mixColors(pack.getFocusEffects());
    }

    public static int mixColors(FocusEffect[] effects) {
        int red = 0;
        int green = 0;
        int blue = 0;
        for (FocusEffect effect : effects) {
            int color = FocusEngine.getElementColor(effect.getKey());
            red += color >> 16 & 0xFF;
            green += color >> 8 & 0xFF;
            blue += color & 0xFF;
        }
        int count = Math.max(1, effects.length);
        return red / count << 16 | green / count << 8 | blue / count;
    }

    /** The order of foci, and what tells them apart; null for a blank one. */
    public static @Nullable String getSortingHelper(ItemStack stack) {
        FocusPackage pack = getPackage(stack);
        return pack == null ? null : stack.getHoverName().getString() + pack.getSortingHelper();
    }

    public static void setPackage(ItemStack stack, FocusPackage pack) {
        stack.set(ModDataComponents.FOCUS_PACKAGE.get(), pack.serialize());
    }

    /** A new one each time, null for a blank focus. */
    public static @Nullable FocusPackage getPackage(ItemStack stack) {
        CompoundTag nbt = stack.get(ModDataComponents.FOCUS_PACKAGE.get());
        if (nbt == null) {
            return null;
        }
        FocusPackage pack = new FocusPackage();
        pack.deserialize(nbt);
        return pack;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        FocusPackage pack = getPackage(stack);
        if (pack != null) {
            builder.accept(Component.literal(new DecimalFormat("#.##").format(getVisCost(stack)) + " ")
                    .append(Component.translatable("item.Focus.cost1")));
            describe(pack, 0, builder);
        }
    }

    private static void describe(FocusPackage pack, int depth, Consumer<Component> builder) {
        for (IFocusElement element : pack.nodes) {
            if (!(element instanceof FocusNode node) || node instanceof FocusMediumRoot) {
                continue;
            }
            MutableComponent line = Component.literal("  ".repeat(depth))
                    .append(Component.translatable(node.getUnlocalizedName()).withStyle(ChatFormatting.DARK_PURPLE));
            if (!node.getSettingList().isEmpty()) {
                MutableComponent settings = Component.literal(" [").withStyle(ChatFormatting.DARK_AQUA);
                String separator = "";
                for (String key : node.getSettingList()) {
                    NodeSetting setting = node.getSetting(key);
                    settings.append(separator).append(setting.getLocalizedName()).append(" ").append(setting.getValueText());
                    separator = ", ";
                }
                line.append(settings.append("]"));
            }
            builder.accept(line);
            if (node instanceof FocusModSplit split) {
                split.getSplitPackages().forEach(part -> describe(part, depth + 1, builder));
            }
        }
    }

    public static float getVisCost(ItemStack stack) {
        CompoundTag nbt = stack.get(ModDataComponents.FOCUS_PACKAGE.get());
        return nbt == null ? 0.0F : nbt.getIntOr("complexity", 0) / 5.0F;
    }

    /** Ticks until the next cast. */
    public static int getActivationTime(ItemStack stack) {
        CompoundTag nbt = stack.get(ModDataComponents.FOCUS_PACKAGE.get());
        int complexity = nbt == null ? 0 : nbt.getIntOr("complexity", 0);
        return nbt == null ? 0 : Math.max(5, complexity / 5 * (complexity / 4));
    }
}
