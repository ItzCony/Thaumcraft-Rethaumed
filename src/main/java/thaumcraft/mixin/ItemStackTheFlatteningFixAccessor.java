package thaumcraft.mixin;

import java.util.Map;
import net.minecraft.util.datafix.fixes.ItemStackTheFlatteningFix;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Which items of today were one before 1.13: "minecraft:wool.14" is "minecraft:red_wool". */
@Mixin(ItemStackTheFlatteningFix.class)
public interface ItemStackTheFlatteningFixAccessor {
    @Accessor("MAP")
    static Map<String, String> getMap() {
        throw new AssertionError();
    }
}
