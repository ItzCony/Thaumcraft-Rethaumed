package thaumcraft.common.world.objects;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Port of 1.12.2 WorldGenBigMagicTree: the big oak of the magical forest, wider than that of vanilla. */
public class WorldGenBigMagicTree extends WorldGenTreeTC {
    /** The least height, and how much there may be more. */
    private static final int HEIGHT_LIMIT = 11;
    private static final int CLUSTER_HEIGHT = 4;

    /** A cluster of leaves, and where on the trunk its branch starts. */
    private record LeafNode(BlockPos pos, int branchY) {}

    private int heightLimit;

    public WorldGenBigMagicTree(WorldGenLevel level, RandomSource random) {
        super(level, random, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
    }

    @Override
    public boolean generate(BlockPos pos) {
        // all trees of 1.12 were as high as the first one, or as the lowest
        this.heightLimit = HEIGHT_LIMIT + this.random.nextInt(HEIGHT_LIMIT);
        if (!this.isSoilBelow(pos)) {
            return false;
        }
        int free = this.checkBlockLine(pos, pos.above(this.heightLimit - 1));
        if (free != -1) {
            if (free < 6) {
                return false;
            }
            this.heightLimit = free;
        }

        int height = Math.min((int) (this.heightLimit * 0.6618), this.heightLimit - 1);
        List<LeafNode> nodes = this.leafNodes(pos, height);
        nodes.forEach(node -> this.generateLeafNode(node.pos()));
        this.limb(pos, pos.above(height));
        for (LeafNode node : nodes) {
            if (node.branchY() - pos.getY() >= this.heightLimit * 0.2) {
                this.limb(pos.atY(node.branchY()), node.pos());
            }
        }
        this.connectLeaves();
        return true;
    }

    private List<LeafNode> leafNodes(BlockPos pos, int height) {
        int perLayer = Math.max(1, (int) (1.382 + Math.pow(0.9 * this.heightLimit / 13.0, 2.0)));
        int trunkTop = pos.getY() + height;
        int layer = this.heightLimit - CLUSTER_HEIGHT;
        List<LeafNode> nodes = new ArrayList<>();
        nodes.add(new LeafNode(pos.above(layer), trunkTop));
        for (; layer >= 0; layer--) {
            float size = this.layerSize(layer);
            if (size < 0.0F) {
                continue;
            }
            for (int i = 0; i < perLayer; i++) {
                double radius = 1.25 * size * (this.random.nextFloat() + 0.328);
                double angle = this.random.nextFloat() * 2.0F * Math.PI;
                BlockPos leaf = pos.offset(Mth.floor(radius * Math.sin(angle) + 0.5), layer - 1, Mth.floor(radius * Math.cos(angle) + 0.5));
                if (this.checkBlockLine(leaf, leaf.above(CLUSTER_HEIGHT)) != -1) {
                    continue;
                }
                double drop = Math.sqrt(Mth.square((double) pos.getX() - leaf.getX()) + Mth.square((double) pos.getZ() - leaf.getZ())) * 0.381;
                int branchY = Math.min(trunkTop, (int) (leaf.getY() - drop));
                if (this.checkBlockLine(pos.atY(branchY), leaf) == -1) {
                    nodes.add(new LeafNode(leaf, branchY));
                }
            }
        }
        return nodes;
    }

    /** Radius of the crown; negative below it. */
    private float layerSize(int layer) {
        if (layer < this.heightLimit * 0.3F) {
            return -1.0F;
        }
        float half = this.heightLimit / 2.0F;
        float fromMiddle = half - layer;
        return Math.abs(fromMiddle) >= half ? 0.0F : Mth.sqrt(half * half - fromMiddle * fromMiddle) * 0.5F;
    }

    private void generateLeafNode(BlockPos pos) {
        for (int y = 0; y < CLUSTER_HEIGHT; y++) {
            int radius = y == 0 || y == CLUSTER_HEIGHT - 1 ? 2 : 3;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos leaf = pos.offset(x, y, z);
                    if (Mth.square(Math.abs(x) + 0.5) + Mth.square(Math.abs(z) + 0.5) <= radius * radius && this.isAirOrLeaves(leaf)) {
                        this.setLeaves(leaf);
                    }
                }
            }
        }
    }

    private static BlockPos onLine(BlockPos from, BlockPos to, int step) {
        float part = (float) step / Math.max(1, from.distChessboard(to));
        return from.offset(Mth.floor(0.5F + (to.getX() - from.getX()) * part), Mth.floor(0.5F + (to.getY() - from.getY()) * part),
                Mth.floor(0.5F + (to.getZ() - from.getZ()) * part));
    }

    private void limb(BlockPos from, BlockPos to) {
        for (int step = 0; step <= from.distChessboard(to); step++) {
            BlockPos pos = onLine(from, to, step);
            int x = Math.abs(pos.getX() - from.getX());
            int z = Math.abs(pos.getZ() - from.getZ());
            this.setLog(pos, x == 0 && z == 0 ? Direction.Axis.Y : x >= z ? Direction.Axis.X : Direction.Axis.Z);
        }
    }

    /** @return -1 when nothing is in the way, else the distance of the obstacle */
    private int checkBlockLine(BlockPos from, BlockPos to) {
        int length = from.distChessboard(to);
        for (int step = 0; length > 0 && step <= length; step++) {
            if (!this.canGrowInto(this.level.getBlockState(onLine(from, to, step)))) {
                return step;
            }
        }
        return -1;
    }

    /** 1.12 WorldGenAbstractTree.isReplaceable; grasses and flowers do not stop the trees of today. */
    private boolean canGrowInto(BlockState state) {
        return state.isAir() || state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.LOGS) || state.is(BlockTags.SAPLINGS)
                || state.is(BlockTags.DIRT) || state.is(BlockTags.GRASS_BLOCKS);
    }
}
