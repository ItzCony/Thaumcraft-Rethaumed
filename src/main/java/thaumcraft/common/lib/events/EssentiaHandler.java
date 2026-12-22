package thaumcraft.common.lib.events;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.tiles.essentia.TileJarFillable;
import thaumcraft.init.ModParticles;

/**
 * Port of 1.12.2 EssentiaHandler: devices that draw essentia through the air. 1.12 remembered the jars it had found and
 * looked again only 10 s after one ran dry; looking through the block entities of the chunks is cheap enough to do each time.
 * TODO(mirrors): essentia mirrors as sources.
 */
public final class EssentiaHandler {
    private EssentiaHandler() {}

    /** Take one point from the nearest open jar that has some. */
    public static boolean drainEssentia(ServerLevel level, BlockPos pos, Aspect aspect, int range) {
        TileJarFillable source = findSource(level, pos, aspect, range);
        if (source == null || !source.takeFromContainer(aspect, 1)) {
            return false;
        }
        // TODO(fx): 1.12 drew a solid stream (FXEssentiaStream)
        Vec3 from = Vec3.atCenterOf(source.getBlockPos());
        Vec3 way = Vec3.atCenterOf(pos).subtract(from);
        for (int i = 0; i < 4; i++) {
            level.sendParticles(ModParticles.sparkle(aspect.getColor()), from.x, from.y + i * 0.1, from.z, 0, way.x, way.y, way.z, 1.0);
        }
        return true;
    }

    private static @Nullable TileJarFillable findSource(ServerLevel level, BlockPos pos, Aspect aspect, int range) {
        TileJarFillable nearest = null;
        for (int cx = SectionPos.blockToSectionCoord(pos.getX() - range); cx <= SectionPos.blockToSectionCoord(pos.getX() + range); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(pos.getZ() - range); cz <= SectionPos.blockToSectionCoord(pos.getZ() + range); cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity tile : chunk.getBlockEntities().values()) {
                    if (tile instanceof TileJarFillable jar && !jar.blocked && jar.aspect == aspect && jar.amount > 0
                            && jar.getBlockPos().distChessboard(pos) <= range
                            && (nearest == null || jar.getBlockPos().distSqr(pos) < nearest.getBlockPos().distSqr(pos))) {
                        nearest = jar;
                    }
                }
            }
        }
        return nearest;
    }
}
