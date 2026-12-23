package thaumcraft.common.world.objects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 WorldGenSilverwoodTrees: a plus shaped trunk with roots and a round crown. Natural trees have shimmerleaves around. */
public class WorldGenSilverwoodTrees extends WorldGenTreeTC {
    private final int minHeight;
    private final int randomHeight;
    private final boolean flowers;

    public WorldGenSilverwoodTrees(WorldGenLevel level, RandomSource random, boolean flowers) {
        this(level, random, 7, 4, flowers);
    }

    public WorldGenSilverwoodTrees(WorldGenLevel level, RandomSource random, int minHeight, int randomHeight, boolean flowers) {
        super(level, random, ModBlocks.LOG_SILVERWOOD.get(), ModBlocks.LEAVES_SILVERWOOD.get());
        this.minHeight = minHeight;
        this.randomHeight = randomHeight;
        this.flowers = flowers;
    }

    @Override
    public boolean generate(BlockPos pos) {
        int height = this.random.nextInt(this.randomHeight) + this.minHeight;
        if (!this.hasRoom(pos, height) || !this.isSoilBelow(pos)) {
            return false;
        }

        if (this.level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)) {
            this.level.setBlock(pos.below(), Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        int top = height + 3 + this.random.nextInt(3);
        for (int y = height - 5; y <= top; y++) {
            int fromCenter = y - Mth.clamp(y, height - 3, height);
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    BlockPos leaf = pos.offset(x, y, z);
                    if (x * x + fromCenter * fromCenter + z * z < 10 + this.random.nextInt(8) && this.isAirOrLeaves(leaf)) {
                        this.setLeaves(leaf);
                    }
                }
            }
        }

        for (int y = 0; y < height; y++) {
            if (this.isReplaceable(pos.above(y))) {
                this.log(pos.above(y), Direction.Axis.Y);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    this.log(pos.above(y).relative(side), Direction.Axis.Y);
                }
            }
        }

        this.log(pos.above(height), Direction.Axis.Y);
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                this.log(pos.offset(x, 0, z), Direction.Axis.Y);
                if (this.random.nextInt(3) != 0) {
                    this.log(pos.offset(x, 1, z), Direction.Axis.Y);
                }
                this.log(pos.offset(x, height - 4, z), Direction.Axis.Y);
                if (this.random.nextInt(3) == 0) {
                    this.log(pos.offset(x, height - 5, z), Direction.Axis.Y);
                }
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            this.log(pos.relative(side, 2), side.getAxis());
            this.log(pos.relative(side, 2).below(), Direction.Axis.Y);
            this.log(pos.relative(side, 2).above(height - 4), side.getAxis());
        }

        this.connectLeaves();
        if (this.flowers) {
            WorldGenVegetation.generateFlowers(this.level, this.random, pos, ModBlocks.SHIMMERLEAF.get());
        }
        return true;
    }

    private boolean hasRoom(BlockPos pos, int height) {
        if (this.level.isOutsideBuildHeight(pos.above(height + 1))) {
            return false;
        }

        for (int y = 1; y <= height + 1; y++) {
            int spread = y >= height - 1 ? 3 : 1;
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-spread, y, -spread), pos.offset(spread, y, spread))) {
                if (!this.isReplaceable(near)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean isReplaceable(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        return state.canBeReplaced() || this.isAirOrLeaves(pos);
    }

    private void log(BlockPos pos, Direction.Axis axis) {
        if (this.isReplaceable(pos)) {
            this.setLog(pos, axis);
        }
    }
}
