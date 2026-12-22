package thaumcraft.common.lib.crafting;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.mixin.PotionBrewingAccessor;
import thaumcraft.mixin.PotionMixAccessor;

/** Port of 1.12.2 ConfigAspects.getPotionAspects and ThaumcraftCraftingManager.getPotionReagentsRecursive. */
public final class PotionAspects {
    /** Of the server, or of the one a client is on. */
    static volatile PotionBrewing brewing = PotionBrewing.EMPTY;

    /** The aspects of an item with a potion in it, null for everything else. */
    static @Nullable AspectList ofItem(ItemStack stack) {
        Aspect extra = stack.is(Items.POTION) ? Aspect.WATER : stack.is(Items.TIPPED_ARROW) ? Aspect.AVERSION
                : stack.is(Items.SPLASH_POTION) ? Aspect.ENERGY : stack.is(Items.LINGERING_POTION) ? Aspect.TRAP : null;
        return extra == null || potion(stack) == null ? null : of(stack).add(extra, 5);
    }

    /** About a third of what went into the brewing stand. */
    public static AspectList of(ItemStack stack) {
        Holder<Potion> potion = potion(stack);
        AspectList out = new AspectList();
        if (potion != null && potion.is(Potions.WATER)) {
            return out.add(Aspect.WATER, 5);
        }
        boolean brewed = potion != null && addReagents(potion, out);
        for (Aspect aspect : out.getAspects()) {
            out.remove(aspect, (int) (out.getAmount(aspect) * 0.66));
        }
        return brewed ? out : out.add(Aspect.MAGIC, 5).add(Aspect.ALCHEMY, 5);
    }

    private static @Nullable Holder<Potion> potion(ItemStack stack) {
        return stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion().orElse(null);
    }

    /** Along the first way to brew it. */
    private static boolean addReagents(Holder<Potion> potion, AspectList out) {
        for (Object entry : ((PotionBrewingAccessor) brewing).getPotionMixes()) {
            PotionMixAccessor mix = (PotionMixAccessor) entry;
            if (mix.getTo().value() == potion.value()) {
                mix.getIngredient().items().findFirst().ifPresent(item -> {
                    AspectList reagent = ThaumcraftCraftingManager.getObjectTags(new ItemStack(item));
                    if (reagent != null) {
                        out.add(reagent);
                    }
                });
                out.add(Aspect.ALCHEMY, 3);
                if (mix.getFrom().value() != Potions.WATER.value()) {
                    addReagents((Holder<Potion>) mix.getFrom(), out);
                }
                return true;
            }
        }
        return false;
    }

    private PotionAspects() {}
}
