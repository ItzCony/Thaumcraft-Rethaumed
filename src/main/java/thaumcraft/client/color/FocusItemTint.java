package thaumcraft.client.color;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.casters.ICaster;
import thaumcraft.common.items.casters.ItemFocus;

/** Item tint "thaumcraft:focus": the mixed colours of the effects of a focus, or of the one in a gauntlet. */
public record FocusItemTint() implements ItemTintSource {
    public static final FocusItemTint INSTANCE = new FocusItemTint();
    public static final MapCodec<FocusItemTint> MAP_CODEC = MapCodec.unit(INSTANCE);

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        return ARGB.opaque(ItemFocus.getFocusColor(stack.getItem() instanceof ICaster caster ? caster.getFocusStack(stack) : stack));
    }

    @Override
    public MapCodec<FocusItemTint> type() {
        return MAP_CODEC;
    }
}
