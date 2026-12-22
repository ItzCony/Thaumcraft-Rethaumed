package thaumcraft.common.world.objects;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What both trees share. One object grows one tree: chunks are generated in parallel, so features hold no state. */
abstract class WorldGenTreeTC {
    protected final WorldGenLevel level;
    protected final RandomSource random;
    private final Block log;
    private final Block leaf;
    private final Set<BlockPos> logs = new HashSet<>();
    private final Set<BlockPos> leaves = new HashSet<>();

    protected WorldGenTreeTC(WorldGenLevel level, RandomSource random, Block log, Block leaf) {
        this.level = level;
        this.random = random;
        this.log = log;
        this.leaf = leaf;
    }

    /** Grow with the lowest log at {@code pos}. False, with nothing changed, when the tree does not fit there. */
    public abstract boolean generate(BlockPos pos);

    protected boolean isSoilBelow(BlockPos pos) {
        return Blocks.OAK_SAPLING.defaultBlockState().canSurvive(this.level, pos);
    }

    protected boolean isAirOrLeaves(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        return state.isAir() || state.is(BlockTags.LEAVES);
    }

    protected void setLog(BlockPos pos, Direction.Axis axis) {
        this.level.setBlock(pos, this.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), Block.UPDATE_ALL);
        this.logs.add(pos);
        this.leaves.remove(pos);
    }

    protected void setLeaves(BlockPos pos) {
        this.level.setBlock(pos, this.leaf.defaultBlockState(), Block.UPDATE_ALL);
        this.leaves.add(pos);
    }

    /** 26.1 leaves store their distance to the nearest log and fall at 7, their default; 1.12 searched for logs instead. */
    protected void connectLeaves() {
        Set<BlockPos> reached = this.logs;
        for (int distance = 1; distance < LeavesBlock.DECAY_DISTANCE; distance++) {
            Set<BlockPos> next = new HashSet<>();
            for (BlockPos pos : reached) {
                for (Direction direction : Direction.values()) {
                    BlockPos neighbour = pos.relative(direction);
                    if (this.leaves.remove(neighbour)) {
                        this.level.setBlock(neighbour, this.leaf.defaultBlockState().setValue(LeavesBlock.DISTANCE, distance),
                                Block.UPDATE_CLIENTS);
                        next.add(neighbour);
                    }
                }
            }
            reached = next;
        }
    }
}
