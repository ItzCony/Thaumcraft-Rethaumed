package thaumcraft.common.world.objects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.EventHooks;

import thaumcraft.Thaumcraft;
import thaumcraft.common.entities.monster.cult.EntityCultistPortalLesser;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModConfig;
import thaumcraft.init.ModEntities;

/** Port of 1.12.2 ThaumcraftWorldGenerator.generateSurface: what stands here and there in the overworld. */
public final class WorldGenSurface {
    /** The 1.12 materials GROUND, ROCK, SAND and SNOW. Grass is none of them. */
    private static final TagKey<Block> PORTAL_GROUND = TagKey.create(Registries.BLOCK,
            Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "cultist_portal_ground"));

    private WorldGenSurface() {}

    public static boolean generate(WorldGenLevel level, RandomSource random, BlockPos chunk) {
        if (!ModConfig.GENERATE_STRUCTURE.get() || BiomeHandler.isDimensionBlacklisted(level)
                || !level.getLevel().dimension().identifier().toString().equals(ModConfig.OVERWORLD_DIM.get())
                || level.getLevel().getChunkSource().getGenerator() instanceof FlatLevelSource) {
            return false;
        }
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
                chunk.offset(8 + Mth.nextInt(random, -4, 4), 0, 8 + Mth.nextInt(random, -4, 4)));
        if (random.nextInt(100) == 0) {
            return WorldGenMound.generate(level, random, pos);
        }
        return random.nextInt(500) == 0 && portal(level, pos);
    }

    /** A lesser portal of the Crimson Cult, on bare ground. */
    public static boolean portal(WorldGenLevel level, BlockPos pos) {
        if (!level.getBlockState(pos.below()).is(PORTAL_GROUND)) {
            return false;
        }
        EntityCultistPortalLesser portal = ModEntities.CULTIST_PORTAL_LESSER.get().create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
        if (portal == null) {
            return false;
        }
        portal.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        EventHooks.finalizeMobSpawn(portal, level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.CHUNK_GENERATION, null);
        return level.addFreshEntity(portal);
    }
}
