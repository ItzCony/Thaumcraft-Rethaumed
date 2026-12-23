package thaumcraft.common.lib.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/**
 * Port of BlockFluidClassic of Forge 1.12.2, the way in which these fluids flow. They lie on water and lava instead of
 * sinking into them, but water and lava wash them away.
 */
public final class ClassicFluid {
    private static final int FULL = 8;
    private static final int NOWHERE = 1000;

    public static class Source extends BaseFlowingFluid.Source {
        public Source(Properties properties) {
            super(properties);
        }

        @Override
        public void tick(ServerLevel level, BlockPos pos, BlockState block, FluidState state) {
            new Flow(level, this, this.getDropOff(level)).tick(pos, state);
        }

        @Override
        protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid other, Direction direction) {
            return !isClassic(other);
        }
    }

    public static class Flowing extends BaseFlowingFluid.Flowing {
        public Flowing(Properties properties) {
            super(properties);
        }

        @Override
        public void tick(ServerLevel level, BlockPos pos, BlockState block, FluidState state) {
            new Flow(level, this, this.getDropOff(level)).tick(pos, state);
        }

        @Override
        protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid other, Direction direction) {
            return !isClassic(other);
        }
    }

    private static boolean isClassic(Fluid fluid) {
        return fluid instanceof Source || fluid instanceof Flowing;
    }

    /** @param step what a block has less than the one that feeds it, of {@link #FULL} */
    private record Flow(ServerLevel level, FlowingFluid fluid, int step) {
        /** 1.12 quantaPerBlock. */
        private int quanta() {
            return FULL / this.step;
        }

        void tick(BlockPos pos, FluidState state) {
            int left = state.getAmount() / this.step;
            if (left < this.quanta()) {
                int expected = this.isSame(pos.above()) ? this.quanta() - 1 : this.mostAround(pos) - 1;
                if (expected != left) {
                    left = expected;
                    if (left <= 0) {
                        this.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    } else {
                        BlockState block = this.block(left);
                        this.level.setBlock(pos, block, Block.UPDATE_CLIENTS);
                        this.level.scheduleTick(pos, block.getFluidState().getType(), this.fluid.getTickDelay(this.level));
                        this.level.updateNeighborsAt(pos, block.getBlock());
                    }
                }
            }
            if (left > 0 && this.canDisplace(pos.below())) { // 1.12 let what had just dried up run down once more
                this.flowInto(pos.below(), this.quanta() - 1);
                return;
            }
            if (left <= 1 || !this.isSource(pos) && this.isFlowingDown(pos)) {
                return;
            }
            int[] costs = new int[4];
            int least = NOWHERE;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int cost = this.cost(pos.relative(side), 0, side);
                costs[side.get2DDataValue()] = cost;
                least = Math.min(least, cost);
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (costs[side.get2DDataValue()] == least) {
                    this.flowInto(pos.relative(side), this.isSame(pos.above()) ? this.quanta() - 1 : left - 1);
                }
            }
        }

        /** How far it is from there to a place where the fluid can fall. */
        private int cost(BlockPos pos, int depth, Direction from) {
            if (!this.canFlowInto(pos) || this.isSource(pos)) {
                return NOWHERE;
            }
            if (this.canFlowInto(pos.below())) {
                return depth;
            }
            int least = NOWHERE;
            if (depth < this.quanta() / 2) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (side != from.getOpposite()) {
                        least = Math.min(least, this.cost(pos.relative(side), depth + 1, side));
                    }
                }
            }
            return least;
        }

        private BlockState block(int left) {
            return this.fluid.getFlowing(left * this.step, false).createLegacyBlock();
        }

        private void flowInto(BlockPos pos, int left) {
            if (!this.canDisplace(pos)) {
                return;
            }
            drop(this.level.getBlockState(pos), this.level, pos);
            this.level.setBlockAndUpdate(pos, this.block(left));
        }

        private int mostAround(BlockPos pos) {
            int most = 0;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(side);
                if (this.isSame(next)) {
                    most = Math.max(most, this.isSame(next.above()) ? this.quanta() : this.level.getFluidState(next).getAmount() / this.step);
                }
            }
            return most;
        }

        private boolean isSame(BlockPos pos) {
            return this.level.getFluidState(pos).getType().isSame(this.fluid);
        }

        private boolean isSource(BlockPos pos) {
            return this.isSame(pos) && this.level.getFluidState(pos).isSource();
        }

        private boolean isFlowingDown(BlockPos pos) {
            return this.isSame(pos.below()) || this.isSame(pos) && this.canFlowInto(pos.below());
        }

        private boolean canFlowInto(BlockPos pos) {
            return this.isSame(pos) || this.canDisplace(pos);
        }

        private boolean canDisplace(BlockPos pos) {
            return ClassicFluid.canDisplace(this.level.getBlockState(pos));
        }
    }

    /** Neither other fluids, all of which are at least as dense, nor what stopped fluids in 1.12. */
    public static boolean canDisplace(BlockState state) {
        return state.isAir() || state.getFluidState().isEmpty() && !state.blocksMotion() && !state.is(BlockTags.DOORS)
                && !state.is(BlockTags.TRAPDOORS) && !state.is(BlockTags.PRESSURE_PLATES) && !state.is(BlockTags.ALL_SIGNS)
                && !state.is(BlockTags.BANNERS) && !state.is(Blocks.LADDER) && !state.is(Blocks.SUGAR_CANE)
                && !state.is(Blocks.NETHER_PORTAL) && !state.is(Blocks.END_PORTAL) && !state.is(Blocks.END_GATEWAY)
                && !state.is(Blocks.STRUCTURE_VOID);
    }

    /** What a fluid washes away drops, except snow. */
    public static void drop(BlockState old, ServerLevel level, BlockPos pos) {
        if (!old.isAir() && !old.is(Blocks.SNOW)) {
            Block.dropResources(old, level, pos, old.hasBlockEntity() ? level.getBlockEntity(pos) : null);
        }
    }

    private ClassicFluid() {}
}
