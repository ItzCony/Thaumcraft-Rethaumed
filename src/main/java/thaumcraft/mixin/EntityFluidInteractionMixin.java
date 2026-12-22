package thaumcraft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import thaumcraft.init.ModFluids;

/** Nobody swims, floats or drowns in the fluids of the mod, as in 1.12. */
@Mixin(EntityFluidInteraction.class)
abstract class EntityFluidInteractionMixin {
    @WrapOperation(method = "update(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Predicate;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;isEmpty()Z"))
    private boolean thaumcraft$dryFluids(FluidState state, Operation<Boolean> original) {
        return original.call(state) || state.getFluidType() instanceof ModFluids.DryFluidType;
    }
}
