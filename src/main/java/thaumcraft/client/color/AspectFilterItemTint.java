package thaumcraft.client.color;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.init.ModDataComponents;

/** Item tint "thaumcraft:aspect_filter": colour of the aspect painted on a banner (1.12 ColorHandler itemBannerColourHandler). */
public record AspectFilterItemTint(int defaultColor) implements ItemTintSource {
    public static final MapCodec<AspectFilterItemTint> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ExtraCodecs.RGB_COLOR_CODEC.fieldOf("default").forGetter(AspectFilterItemTint::defaultColor)).apply(i, AspectFilterItemTint::new));

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        Aspect aspect = stack.get(ModDataComponents.ASPECT_FILTER);
        return ARGB.opaque(aspect == null ? this.defaultColor : aspect.getColor());
    }

    @Override
    public MapCodec<AspectFilterItemTint> type() {
        return MAP_CODEC;
    }
}
