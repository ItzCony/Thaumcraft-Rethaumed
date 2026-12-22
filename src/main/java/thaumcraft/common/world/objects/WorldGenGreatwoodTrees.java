package thaumcraft.common.world.objects;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import thaumcraft.init.ModBlocks;

/**
 * Port of 1.12.2 WorldGenGreatwoodTrees (the old vanilla big oak with a 2x2 trunk): two crowns on top of each other,
 * made of leaf clusters joined to the trunk by branches. Natural trees can hide a cave spider dungeon.
 */
public class WorldGenGreatwoodTrees extends WorldGenTreeTC {
    private static final int HEIGHT_LIMIT = 11;
    /** Height of a leaf cluster. */
    private static final int CLUSTER_HEIGHT = 4;

    /** A leaf cluster and the height where its branch leaves the trunk. */
    private record LeafNode(BlockPos pos, int branchY) {}

    private final boolean spiders;
    private int heightLimit;

    public WorldGenGreatwoodTrees(WorldGenLevel level, RandomSource random, boolean spiders) {
        super(level, random, ModBlocks.LOG_GREATWOOD.get(), ModBlocks.LEAVES_GREATWOOD.get());
        this.spiders = spiders;
    }

    @Override
    public boolean generate(BlockPos pos) {
        this.heightLimit = HEIGHT_LIMIT + this.random.nextInt(HEIGHT_LIMIT);
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                if (!this.validTreeLocation(pos.offset(x, 0, z))) {
                    return false;
                }
            }
        }

        // 1.12 shortened the tree to the lowest obstacle above any of the four columns
        int height = Math.min((int) (this.heightLimit * 0.618), this.heightLimit - 1);
        this.generateCrown(pos, height, 1.2);
        this.generateCrown(pos.above(height), height, 1.66);
        this.connectLeaves();
        if (this.spiders) {
            this.generateSpiders(pos);
        }

        return true;
    }

    private boolean validTreeLocation(BlockPos pos) {
        if (!this.isSoilBelow(pos)) {
            return false;
        }

        int free = this.checkBlockLine(pos, pos.above(this.heightLimit - 1));
        if (free == -1) {
            return true;
        }
        if (free < 6) {
            return false;
        }

        this.heightLimit = free;
        return true;
    }

    private void generateCrown(BlockPos base, int height, double scaleWidth) {
        List<LeafNode> nodes = this.leafNodes(base, height, scaleWidth);
        for (LeafNode node : nodes) {
            this.generateLeafNode(node.pos());
        }
        for (LeafNode node : nodes) {
            if (node.branchY() - base.getY() >= this.heightLimit * 0.2) {
                this.placeBlockLine(base.atY(node.branchY()), node.pos());
            }
        }
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                this.placeBlockLine(base.offset(x, 0, z), base.offset(x, height, z));
            }
        }
    }

    private List<LeafNode> leafNodes(BlockPos base, int height, double scaleWidth) {
        List<LeafNode> nodes = new ArrayList<>();
        int perLayer = Math.max(1, (int) (1.382 + Math.pow(0.9 * this.heightLimit / 13.0, 2.0)));
        int trunkTop = base.getY() + height;
        int layer = this.heightLimit - CLUSTER_HEIGHT;
        nodes.add(new LeafNode(base.above(layer), trunkTop));
        for (int y = base.getY() + layer - 1; layer >= 0; y--, layer--) {
            float size = this.layerSize(layer);
            if (size < 0.0F) {
                continue;
            }

            for (int i = 0; i < perLayer; i++) {
                double radius = scaleWidth * size * (this.random.nextFloat() + 0.328);
                double angle = this.random.nextFloat() * 2.0 * Math.PI;
                BlockPos pos = new BlockPos(Mth.floor(radius * Math.sin(angle) + base.getX() + 0.5), y,
                        Mth.floor(radius * Math.cos(angle) + base.getZ() + 0.5));
                if (this.checkBlockLine(pos, pos.above(CLUSTER_HEIGHT)) != -1) {
                    continue;
                }

                double drop = Math.sqrt(Mth.square((double) base.getX() - pos.getX()) + Mth.square((double) base.getZ() - pos.getZ())) * 0.38;
                int branchY = y - drop > trunkTop ? trunkTop : (int) (y - drop);
                if (this.checkBlockLine(base.atY(branchY), pos) == -1) {
                    nodes.add(new LeafNode(pos, branchY));
                }
            }
        }
        return nodes;
    }

    /** Radius of the crown; negative below it. */
    private float layerSize(int layer) {
        if (layer < this.heightLimit * 0.3) {
            return -1.618F;
        }

        float half = this.heightLimit / 2.0F;
        float fromMiddle = half - layer;
        return Math.abs(fromMiddle) >= half ? 0.0F : (float) Math.sqrt(half * half - fromMiddle * fromMiddle) * 0.5F;
    }

    private void generateLeafNode(BlockPos pos) {
        for (int y = 0; y < CLUSTER_HEIGHT; y++) {
            int radius = y == 0 || y == CLUSTER_HEIGHT - 1 ? 2 : 3;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos leaf = pos.offset(x, y, z);
                    if (Mth.square(Math.abs(x) + 0.5) + Mth.square(Math.abs(z) + 0.5) <= radius * radius
                            && this.level.getBlockState(leaf).isAir()) {
                        this.setLeaves(leaf);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ lines

    private static int lineLength(BlockPos from, BlockPos to) {
        return from.distChessboard(to);
    }

    private static BlockPos onLine(BlockPos from, BlockPos to, int step, double round) {
        double part = lineLength(from, to);
        return new BlockPos(Mth.floor(from.getX() + step * ((to.getX() - from.getX()) / part) + round),
                Mth.floor(from.getY() + step * ((to.getY() - from.getY()) / part) + round),
                Mth.floor(from.getZ() + step * ((to.getZ() - from.getZ()) / part) + round));
    }

    /**
     * -1 when only air and greatwood leaves are in the way, else the distance of the obstacle.
     * Leaf litter is newer than 1.12 and covers forest floors, so it does not count; grass did and still does.
     */
    private int checkBlockLine(BlockPos from, BlockPos to) {
        int length = lineLength(from, to);
        for (int step = 0; length > 0 && step <= length; step++) {
            BlockState state = this.level.getBlockState(onLine(from, to, step, 0.0));
            if (!state.isAir() && !state.is(ModBlocks.LEAVES_GREATWOOD.get()) && !state.is(Blocks.LEAF_LITTER)) {
                return step;
            }
        }
        return -1;
    }

    private void placeBlockLine(BlockPos from, BlockPos to) {
        int length = lineLength(from, to);
        for (int step = 0; length > 0 && step <= length; step++) {
            BlockPos pos = onLine(from, to, step, 0.5);
            int x = Math.abs(pos.getX() - from.getX());
            int z = Math.abs(pos.getZ() - from.getZ());
            Direction.Axis axis = x == 0 && z == 0 ? Direction.Axis.Y : x >= z ? Direction.Axis.X : Direction.Axis.Z;
            if (this.isReplaceable(pos)) {
                this.setLog(pos, axis);
            }
        }
    }

    /** 1.12 WorldGenAbstractTree.isReplaceable */
    private boolean isReplaceable(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        return state.isAir() || state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.LOGS) || state.is(BlockTags.SAPLINGS)
                || state.is(BlockTags.DIRT) || state.is(Blocks.GRASS_BLOCK);
    }

    // ------------------------------------------------------------------ spiders

    private void generateSpiders(BlockPos pos) {
        this.level.setBlock(pos.below(), Blocks.SPAWNER.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (this.level.getBlockEntity(pos.below()) instanceof SpawnerBlockEntity spawner) {
            spawner.setEntityId(EntityType.CAVE_SPIDER, this.random);
        }

        for (int i = 0; i < 50; i++) {
            BlockPos web = pos.offset(this.random.nextInt(14) - 7, this.random.nextInt(10), this.random.nextInt(14) - 7);
            if (this.level.getBlockState(web).isAir() && this.touchesTree(web)) {
                this.level.setBlock(web, Blocks.COBWEB.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        this.level.setBlock(pos.below(2), Blocks.CHEST.defaultBlockState(), Block.UPDATE_CLIENTS);
        RandomizableContainer.setBlockEntityLootTable(this.level, this.random, pos.below(2), BuiltInLootTables.SIMPLE_DUNGEON);
    }

    private boolean touchesTree(BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockState state = this.level.getBlockState(pos.relative(direction));
            if (state.is(ModBlocks.LEAVES_GREATWOOD.get()) || state.is(ModBlocks.LOG_GREATWOOD.get())) {
                return true;
            }
        }
        return false;
    }
}
