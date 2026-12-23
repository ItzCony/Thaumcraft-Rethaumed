package thaumcraft.common.golems.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.Target;

/** Port of 1.12.2 FlightNodeProcessor: any of the six neighbours that is free. */
public class FlightNodeProcessor extends NodeEvaluator {
    @Override
    public Node getStart() {
        return this.getNode(Mth.floor(this.mob.getBoundingBox().minX), Mth.floor(this.mob.getBoundingBox().minY + 0.5),
                Mth.floor(this.mob.getBoundingBox().minZ));
    }

    @Override
    public Target getTarget(double x, double y, double z) {
        return this.getTargetNodeAt(x - this.mob.getBbWidth() / 2.0F, y + 0.5, z - this.mob.getBbWidth() / 2.0F);
    }

    @Override
    public int getNeighbors(Node[] neighbors, Node pos) {
        int count = 0;
        for (Direction side : Direction.values()) {
            int x = pos.x + side.getStepX();
            int y = pos.y + side.getStepY();
            int z = pos.z + side.getStepZ();
            if (this.isFree(x, y, z)) {
                Node node = this.getNode(x, y, z);
                if (!node.closed) {
                    node.type = PathType.WALKABLE;
                    neighbors[count++] = node;
                }
            }
        }
        return count;
    }

    private boolean isFree(int startX, int startY, int startZ) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = startX; x < startX + this.entityWidth; x++) {
            for (int y = startY; y < startY + this.entityHeight; y++) {
                for (int z = startZ; z < startZ + this.entityDepth; z++) {
                    BlockState state = this.currentContext.getBlockState(pos.set(x, y, z));
                    if (!state.isAir() && !state.isPathfindable(PathComputationType.LAND)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    @Override
    public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
        return this.getPathType(context, x, y, z);
    }

    @Override
    public PathType getPathType(PathfindingContext context, int x, int y, int z) {
        return PathType.WATER;
    }
}
