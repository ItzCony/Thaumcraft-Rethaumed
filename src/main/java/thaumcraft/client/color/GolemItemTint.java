package thaumcraft.client.color;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.golems.GolemProperties;
import thaumcraft.init.ModDataComponents;

/** 1.12 itemGolemColourHandler: the color of the material. */
public record GolemItemTint() implements ItemTintSource {
    public static final GolemItemTint INSTANCE = new GolemItemTint();
    public static final MapCodec<GolemItemTint> MAP_CODEC = MapCodec.unit(INSTANCE);

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        Long props = stack.get(ModDataComponents.GOLEM_PROPS.get());
        return props == null ? -1 : ARGB.opaque(GolemProperties.fromLong(props).getMaterial().itemColor);
    }

    @Override
    public MapCodec<GolemItemTint> type() {
        return MAP_CODEC;
    }
}
