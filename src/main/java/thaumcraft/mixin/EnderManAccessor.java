package thaumcraft.mixin;

import net.minecraft.world.entity.monster.EnderMan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** In 1.12 endermen dodged every indirect attack, so all foci as well. */
@Mixin(EnderMan.class)
public interface EnderManAccessor {
    @Invoker
    boolean callTeleport();
}
