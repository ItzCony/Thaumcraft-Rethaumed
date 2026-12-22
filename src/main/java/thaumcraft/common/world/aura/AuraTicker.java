package thaumcraft.common.world.aura;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.ChunkPos;
import thaumcraft.common.entities.EntityFluxRift;
import thaumcraft.init.ModConfig;

/**
 * Port of 1.12.2 AuraThread. 1.12 ran one background thread per dimension that processed every
 * loaded aura chunk once per second; here the same step runs on the server thread every 20 ticks,
 * which avoids the cross-thread access to chunk data the old thread had.
 */
final class AuraTicker {
    static final int INTERVAL_TICKS = 20;

    /** Indexed by moon phase (0 = full moon), same values as 1.12. */
    private static final float[] PHASE_TABLE = {0.25F, 0.15F, 0.1F, 0.05F, 0.0F, 0.05F, 0.1F, 0.15F};
    private static final float[] MAX_TABLE = {0.15F, 0.05F, 0.0F, -0.05F, -0.15F, -0.05F, 0.0F, 0.05F};

    static void tick(ServerLevel level) {
        Map<Long, AuraChunk> world = AuraHandler.getAuraWorld(level);
        if (world == null || world.isEmpty()) return;
        RandomSource rand = level.getRandom();
        BlockPos rift = null; // one at a time, the last chunk wins
        for (AuraChunk ac : world.values()) {
            if (ac.loc == null) continue;
            // MOON_PHASE is a positional attribute in 26.1 (asking without a position throws),
            // so sample it at the chunk centre. Vanilla keeps it uniform, matching 1.12's per-world phase.
            int phase = level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE,
                    ac.loc.getMiddleBlockPosition(level.getSeaLevel())).index();
            float phaseVis = PHASE_TABLE[phase];
            process(world, ac, phaseVis, 1.0F + MAX_TABLE[phase], 0.25F - phaseVis, rand);
            if (ac.getFlux() > ac.getBase() * (1.0F + MAX_TABLE[phase]) * 0.75F && rand.nextFloat() < ac.getFlux() / 500.0F / 10.0F) {
                rift = ac.loc.getWorldPosition();
            }
        }
        if (rift != null && !ModConfig.WUSS_MODE.get()) {
            EntityFluxRift.createRift(level, rift);
        }
    }

    private static void process(Map<Long, AuraChunk> world, AuraChunk ac, float phaseVis, float phaseMax, float phaseFlux, RandomSource rand) {
        if (ac.loc == null) return;
        int[] dirs = {0, 1, 2, 3};
        for (int i = 3; i > 0; i--) {
            int j = rand.nextInt(i + 1);
            int t = dirs[i]; dirs[i] = dirs[j]; dirs[j] = t;
        }
        float base = ac.getBase() * phaseMax;
        boolean dirty = false;
        float currentVis = ac.getVis();
        float currentFlux = ac.getFlux();
        AuraChunk neighbourVis = null;
        AuraChunk neighbourFlux = null;
        float lowestVis = Float.MAX_VALUE;
        float lowestFlux = Float.MAX_VALUE;

        for (int a : dirs) {
            Direction dir = Direction.from2DDataValue(a);
            AuraChunk n = world.get(ChunkPos.pack(ac.loc.x() + dir.getStepX(), ac.loc.z() + dir.getStepZ()));
            if (n == null) continue;
            if ((neighbourVis == null || lowestVis > n.getVis()) && n.getVis() + n.getFlux() < n.getBase() * phaseMax) {
                neighbourVis = n;
                lowestVis = n.getVis();
            }
            if (neighbourFlux == null || lowestFlux > n.getFlux()) {
                neighbourFlux = n;
                lowestFlux = n.getFlux();
            }
        }

        // vis flows towards the poorest neighbour that is below its own cap
        if (neighbourVis != null && lowestVis < currentVis && lowestVis / currentVis < 0.75) {
            float inc = Math.min(currentVis - lowestVis, 1.0F);
            currentVis -= inc;
            neighbourVis.setVis(lowestVis + inc);
            dirty = true;
        }
        // flux spreads once it is above max(5, base/10)
        if (neighbourFlux != null && currentFlux > Math.max(5.0F, ac.getBase() / 10.0F) && lowestFlux < currentFlux / 1.75) {
            float inc = Math.min(currentFlux - lowestFlux, 1.0F);
            currentFlux -= inc;
            neighbourFlux.setFlux(lowestFlux + inc);
            dirty = true;
        }

        if (currentVis + currentFlux < base) {
            // regenerate towards base, faster near the full moon
            currentVis += Math.min(base - (currentVis + currentFlux), phaseVis);
            dirty = true;
        } else if (currentVis > base * 1.25 && rand.nextFloat() < 0.1) {
            // overcharged aura slowly turns into flux
            currentFlux += phaseFlux;
            currentVis -= phaseFlux;
            dirty = true;
        } else if (currentVis <= base * 0.1 && currentVis >= currentFlux && rand.nextFloat() < 0.1) {
            // drained aura slowly gathers flux
            currentFlux += phaseFlux;
            dirty = true;
        }

        if (dirty) {
            ac.setVis(currentVis);
            ac.setFlux(currentFlux);
        }
    }

    private AuraTicker() {}
}
