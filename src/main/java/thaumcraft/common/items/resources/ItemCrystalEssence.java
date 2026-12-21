package thaumcraft.common.items.resources;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.items.ItemGenericEssentiaContainer;

/** Port of 1.12.2 ItemCrystalEssence: a vis crystal holding 1 of a single aspect. Name is "%s Vis Crystal". */
public class ItemCrystalEssence extends ItemGenericEssentiaContainer {
    public ItemCrystalEssence(Properties properties) {
        super(1, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        AspectList aspects = this.getAspects(stack);
        return aspects != null
                ? Component.translatable(this.getDescriptionId(), aspects.getAspects()[0].getName())
                : Component.translatable(this.getDescriptionId(), "");
    }
}
