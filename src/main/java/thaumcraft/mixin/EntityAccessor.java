package thaumcraft.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The eldritch crab sits on the heads of players, and startRiding refuses those. */
@Mixin(Entity.class)
public interface EntityAccessor {
    @Accessor
    void setVehicle(Entity vehicle);

    @Invoker
    void callAddPassenger(Entity passenger);
}
