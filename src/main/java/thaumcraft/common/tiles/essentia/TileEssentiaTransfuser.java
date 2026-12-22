package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.blocks.essentia.BlockEssentiaTransport;
import thaumcraft.common.lib.events.EssentiaHandler;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileEssentiaInput and TileEssentiaOutput: from tubes into jars up to 16 blocks ahead, and back. */
public abstract class TileEssentiaTransfuser extends TileThaumcraft implements IEssentiaTransport {
    private static final int RANGE = 16;
    private static final int STREAM_LENGTH = 5;

    private int count;

    protected TileEssentiaTransfuser(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public void serverTick() {
        if (++this.count % 5 == 0) {
            IEssentiaTransport ic = IEssentiaTransport.connectable(this.level, this.worldPosition, this.getFacing().getOpposite());
            if (ic != null) {
                this.transfer(ic, this.getFacing());
            }
        }
    }

    /** @param facing also the side of the tube that this is on */
    protected abstract void transfer(IEssentiaTransport ic, Direction facing);

    protected Direction getFacing() {
        return this.getBlockState().getValue(BlockEssentiaTransport.FACING);
    }

    @Override
    public boolean isConnectable(Direction face) {
        return face == this.getFacing().getOpposite();
    }

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {}

    @Override
    public @Nullable Aspect getSuctionType(@Nullable Direction face) {
        return null;
    }

    @Override
    public @Nullable Aspect getEssentiaType(@Nullable Direction face) {
        return null;
    }

    @Override
    public int getEssentiaAmount(@Nullable Direction face) {
        return 0;
    }

    @Override
    public int takeEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        return 0;
    }

    @Override
    public int addEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        return amount;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    public static class Input extends TileEssentiaTransfuser {
        public Input(BlockPos pos, BlockState state) {
            super(ModBlockEntities.ESSENTIA_INPUT.get(), pos, state);
        }

        @Override
        public boolean canInputFrom(Direction face) {
            return this.isConnectable(face);
        }

        @Override
        public boolean canOutputTo(Direction face) {
            return false;
        }

        @Override
        public int getSuctionAmount(@Nullable Direction face) {
            return 128;
        }

        @Override
        protected void transfer(IEssentiaTransport ic, Direction facing) {
            if (ic.canOutputTo(facing) && ic.getEssentiaAmount(facing) > 0
                    && ic.getSuctionAmount(facing) < this.getSuctionAmount(facing) && this.getSuctionAmount(facing) >= ic.getMinimumSuction()) {
                Aspect ta = ic.getEssentiaType(facing);
                if (EssentiaHandler.addEssentia(this, ta, facing, RANGE, false, STREAM_LENGTH)) {
                    ic.takeEssentia(ta, 1, facing);
                }
            }
        }
    }

    public static class Output extends TileEssentiaTransfuser {
        public Output(BlockPos pos, BlockState state) {
            super(ModBlockEntities.ESSENTIA_OUTPUT.get(), pos, state);
        }

        @Override
        public boolean canInputFrom(Direction face) {
            return false;
        }

        @Override
        public boolean canOutputTo(Direction face) {
            return this.isConnectable(face);
        }

        @Override
        public int getSuctionAmount(@Nullable Direction face) {
            return 0;
        }

        @Override
        protected void transfer(IEssentiaTransport ic, Direction facing) {
            Aspect ta = ic.getSuctionType(facing);
            if (ic.canInputFrom(facing) && ic.getSuctionAmount(facing) > 0 && ta != null) {
                EssentiaHandler.drainEssentia(this, ta, facing, RANGE, false, STREAM_LENGTH, () -> ic.addEssentia(ta, 1, facing) > 0);
            }
        }
    }
}
