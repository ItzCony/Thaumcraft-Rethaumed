package thaumcraft.common.lib;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.minecraft.util.SpecialDates;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import thaumcraft.Thaumcraft;
import thaumcraft.init.ModConfig;

/** What 1.12.2 ConfigEntities.postInitEntitySpawns asked before it let a mob into the biomes; here a condition of the biome modifiers. */
public record SpawnAllowed(String mob) implements ICondition {
    private static final Map<String, BooleanSupplier> MOBS = Map.of(
            "brainy_zombie", ModConfig.ALLOW_SPAWN_ANGRY_ZOMBIE,
            "pech", ModConfig.ALLOW_SPAWN_PECH,
            "firebat", ModConfig.ALLOW_SPAWN_FIRE_BAT,
            "firebat_halloween", () -> ModConfig.ALLOW_SPAWN_FIRE_BAT.get() && SpecialDates.isHalloween(),
            "wisp", ModConfig.ALLOW_SPAWN_WISP,
            "eldritch_guardian", ModConfig.ALLOW_SPAWN_ELDER);
    private static final MapCodec<SpawnAllowed> CODEC = Codec.STRING.fieldOf("mob").xmap(SpawnAllowed::new, SpawnAllowed::mob);
    public static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, Thaumcraft.MODID);

    static {
        CONDITIONS.register("spawn_allowed", () -> CODEC);
    }

    @Override
    public boolean test(IContext context) {
        return MOBS.get(this.mob).getAsBoolean();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
