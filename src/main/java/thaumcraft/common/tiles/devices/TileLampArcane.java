package thaumcraft.common.tiles.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 TileLampArcane: puts lights into the dark places around it that it can see. */
public class TileLampArcane extends TileLamp {
    private static final int RANGE = 15;

    public TileLampArcane(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAMP_ARCANE.get(), pos, state);
    }

    @Override
    public void tick(ServerLevel level) {
        if (level.getGameTime() % 5L == 0L && !level.hasNeighborSignal(this.worldPosition)) {
            this.spreadLight(level);
        }
    }

    /** Lights one random place, if it is dark and free. */
    public void spreadLight(ServerLevel level) {
        RandomSource random = level.getRandom();
        BlockPos pos = this.worldPosition.offset(offset(random), offset(random), offset(random));
        int ceiling = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) + 4;
        pos = pos.atY(Math.max(Math.min(pos.getY(), ceiling), level.getMinY() + 5));
        if (level.isEmptyBlock(pos) && level.getBrightness(LightLayer.BLOCK, pos) < 11 && BlockUtils.hasLOS(level, this.worldPosition, pos)) {
            level.setBlock(pos, ModBlocks.EFFECT_GLIMMER.get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    private static int offset(RandomSource random) {
        return random.nextInt(RANGE + 1) - random.nextInt(RANGE + 1);
    }

    public void removeLights() {
        for (BlockPos pos : BlockPos.betweenClosed(this.worldPosition.offset(-RANGE, -RANGE, -RANGE), this.worldPosition.offset(RANGE, RANGE, RANGE))) {
            if (this.level.getBlockState(pos).is(ModBlocks.EFFECT_GLIMMER.get())) {
                this.level.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        this.removeLights();
    }
}
