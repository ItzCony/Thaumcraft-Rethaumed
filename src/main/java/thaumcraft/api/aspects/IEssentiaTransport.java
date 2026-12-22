package thaumcraft.api.aspects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 IEssentiaTransport: a block entity that essentia tubes connect to. */
public interface IEssentiaTransport {
    boolean isConnectable(Direction face);

    boolean canInputFrom(Direction face);

    boolean canOutputTo(Direction face);

    void setSuction(@Nullable Aspect aspect, int amount);

    /** Kind of essentia this side pulls, null for any. */
    @Nullable Aspect getSuctionType(@Nullable Direction face);

    int getSuctionAmount(@Nullable Direction face);

    /** Returns how much was taken. */
    int takeEssentia(@Nullable Aspect aspect, int amount, Direction face);

    /** Returns how much was accepted. */
    int addEssentia(@Nullable Aspect aspect, int amount, Direction face);

    @Nullable Aspect getEssentiaType(@Nullable Direction face);

    int getEssentiaAmount(@Nullable Direction face);

    /** Essentia only leaves towards a suction of at least this much. */
    int getMinimumSuction();

    /** 1.12 ThaumcraftApiHelper.getConnectableTile: the neighbour on that side, if it can be connected to from here. */
    static @Nullable IEssentiaTransport connectable(BlockGetter level, BlockPos pos, Direction face) {
        return level.getBlockEntity(pos.relative(face)) instanceof IEssentiaTransport transport
                && transport.isConnectable(face.getOpposite()) ? transport : null;
    }
}
