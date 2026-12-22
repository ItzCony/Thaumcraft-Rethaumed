package thaumcraft.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import thaumcraft.common.items.armor.ItemBootsTraveller;

/** 1.12 set jumpMovementFactor, a field that is computed now. */
@Mixin(Player.class)
abstract class PlayerMixin {
    @Inject(method = "getFlyingSpeed", at = @At("HEAD"), cancellable = true)
    private void thaumcraft$travellerBoots(CallbackInfoReturnable<Float> cir) {
        if (ItemBootsTraveller.isActive((Player) (Object) this)) {
            cir.setReturnValue(ItemBootsTraveller.AIR_SPEED);
        }
    }
}
