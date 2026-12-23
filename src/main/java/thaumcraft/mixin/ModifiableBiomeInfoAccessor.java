package thaumcraft.mixin;

import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The client may paint the magical forest blue. NeoForge reads the colours of a biome from here, not from its own field. */
@Mixin(ModifiableBiomeInfo.class)
public interface ModifiableBiomeInfoAccessor {
    @Accessor
    void setModifiedBiomeInfo(ModifiableBiomeInfo.BiomeInfo info);
}
