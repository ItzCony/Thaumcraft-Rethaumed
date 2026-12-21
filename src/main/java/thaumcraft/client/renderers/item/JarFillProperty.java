package thaumcraft.client.renderers.item;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.tiles.essentia.TileJarFillable;
import thaumcraft.init.ModDataComponents;

/** Item model property "thaumcraft:jar_fill" (1.12 BlockJarItem "fill"): 0 when empty, else the quarter it is filled to. */
public record JarFillProperty() implements RangeSelectItemModelProperty {
    public static final MapCodec<JarFillProperty> MAP_CODEC = MapCodec.unit(new JarFillProperty());

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        AspectList aspects = stack.get(ModDataComponents.ASPECTS);
        return aspects == null ? 0.0F : Mth.ceil(4.0F * aspects.visSize() / TileJarFillable.CAPACITY);
    }

    @Override
    public MapCodec<JarFillProperty> type() {
        return MAP_CODEC;
    }
}
