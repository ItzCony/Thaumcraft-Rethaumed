package thaumcraft.mixin;

import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Orbs of the same value merge now, so a brain in a jar has to know how many it eats. */
@Mixin(ExperienceOrb.class)
public interface ExperienceOrbAccessor {
    @Accessor
    int getCount();

    @Accessor
    void setCount(int count);

    @Invoker
    void callSetValue(int value);
}
