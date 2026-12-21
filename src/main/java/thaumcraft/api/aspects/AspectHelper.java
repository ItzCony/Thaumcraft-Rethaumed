package thaumcraft.api.aspects;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;

/** Port of the 1.12.2 thaumcraft.api.aspects.AspectHelper (the parts used so far). */
public final class AspectHelper {
    private AspectHelper() {}

    public static AspectList cullTags(AspectList temp) {
        return cullTags(temp, 7);
    }

    /** Drops the weakest aspects until at most {@code cap} remain; compounds are weighted as worth a bit more. */
    public static AspectList cullTags(AspectList temp, int cap) {
        AspectList temp2 = new AspectList();
        for (Aspect tag : temp.getAspects()) {
            if (tag != null) {
                temp2.add(tag, temp.getAmount(tag));
            }
        }

        while (temp2.size() > cap) {
            Aspect lowest = null;
            float low = 32767.0F;
            for (Aspect tag : temp2.getAspects()) {
                float ta = temp2.getAmount(tag);
                if (tag.isPrimal()) {
                    ta *= 0.9F;
                } else {
                    Aspect[] c = tag.getComponents();
                    if (!c[0].isPrimal()) {
                        ta *= 1.1F;
                        if (!c[0].getComponents()[0].isPrimal()) ta *= 1.05F;
                        if (!c[0].getComponents()[1].isPrimal()) ta *= 1.05F;
                    }
                    if (!c[1].isPrimal()) {
                        ta *= 1.1F;
                        if (!c[1].getComponents()[0].isPrimal()) ta *= 1.05F;
                        if (!c[1].getComponents()[1].isPrimal()) ta *= 1.05F;
                    }
                }
                if (ta < low) {
                    low = ta;
                    lowest = tag;
                }
            }
            temp2.aspects.remove(lowest);
        }
        return temp2;
    }

    /** Aspects of an item stack (registered, recipe generated, plus stack bonuses). Returns a fresh copy. */
    public static @Nullable AspectList getObjectAspects(ItemStack stack) {
        return ThaumcraftCraftingManager.getObjectTags(stack);
    }

    public static @Nullable AspectList generateTags(ItemStack stack) {
        return ThaumcraftCraftingManager.generateTags(stack);
    }

    public static @Nullable AspectList getEntityAspects(Entity entity) {
        return ThaumcraftCraftingManager.getEntityTags(entity);
    }
}
