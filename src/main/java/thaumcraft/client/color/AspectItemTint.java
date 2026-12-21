package thaumcraft.client.color;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import thaumcraft.api.aspects.AspectList;
import thaumcraft.init.ModDataComponents;

/**
 * Item tint "thaumcraft:aspect": colour of the first aspect stored on the stack (1.12 ColorHandler
 * itemEssentiaColourHandler); white when the stack holds no aspects.
 */
public record AspectItemTint() implements ItemTintSource {
    public static final AspectItemTint INSTANCE = new AspectItemTint();
    public static final MapCodec<AspectItemTint> MAP_CODEC = MapCodec.unit(INSTANCE);

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        AspectList aspects = stack.get(ModDataComponents.ASPECTS.get());
        if (aspects != null && aspects.size() > 0) {
            return ARGB.opaque(aspects.getAspects()[0].getColor());
        }
        return -1;
    }

    @Override
    public MapCodec<AspectItemTint> type() {
        return MAP_CODEC;
    }
}
