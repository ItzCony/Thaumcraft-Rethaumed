package thaumcraft.mixin;

import com.google.common.collect.ImmutableSet;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import thaumcraft.common.world.biomes.MagicalForests;

/** Lets magical forests grow in the overworld, for which there is no event. */
@Mixin(MultiNoiseBiomeSource.class)
abstract class MultiNoiseBiomeSourceMixin extends BiomeSource implements MagicalForests.Source {
    @Unique
    private @Nullable MagicalForests thaumcraft$forests;
    @Unique
    private @Nullable Set<Holder<Biome>> thaumcraft$biomes;

    @Override
    public void thaumcraft$setMagicalForests(MagicalForests forests) {
        this.thaumcraft$biomes = ImmutableSet.<Holder<Biome>>builder().addAll(super.possibleBiomes()).add(forests.biome).build();
        this.thaumcraft$forests = forests;
    }

    @Override
    public Set<Holder<Biome>> possibleBiomes() {
        return this.thaumcraft$biomes == null ? super.possibleBiomes() : this.thaumcraft$biomes;
    }

    @ModifyReturnValue(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;", at = @At("RETURN"))
    private Holder<Biome> thaumcraft$growForest(Holder<Biome> found, int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
        return this.thaumcraft$forests == null ? found : this.thaumcraft$forests.at(found, quartX, quartZ);
    }
}
