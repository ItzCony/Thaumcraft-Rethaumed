package thaumcraft.mixin;

import java.util.List;
import net.minecraft.world.item.alchemy.PotionBrewing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PotionBrewing.class)
public interface PotionBrewingAccessor {
    /** Each is a {@link PotionMixAccessor}. */
    @Accessor
    List<?> getPotionMixes();
}
