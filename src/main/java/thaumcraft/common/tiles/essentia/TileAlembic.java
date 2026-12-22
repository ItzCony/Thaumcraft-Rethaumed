package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileAlembic. Tubes connect to every side but the bottom and the one with the label. */
public class TileAlembic extends TileEssentiaStorage {
    public TileAlembic(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ALEMBIC.get(), pos, state, 128);
    }

    /** Nothing, as in 1.12. */
    @Override
    public void setAspects(AspectList aspects) {}

    /** Put one point into the stack of alembics above {@code pos}; one that already holds the aspect goes first. */
    public static boolean processAlembics(Level level, BlockPos pos, Aspect aspect) {
        for (boolean started : new boolean[] {true, false}) {
            for (int deep = 1; level.getBlockEntity(pos.above(deep)) instanceof TileAlembic alembic; deep++) {
                if ((!started || alembic.amount > 0) && alembic.addToContainer(aspect, 1) == 0) {
                    return true;
                }
            }
        }

        return false;
    }

    // ---------------------------------------------------------------- transport

    @Override
    public boolean isConnectable(Direction face) {
        return face != Direction.DOWN && (this.aspectFilter == null || face != this.facing);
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
    public @Nullable Aspect getSuctionType(@Nullable Direction face) {
        return null;
    }

    @Override
    public int getSuctionAmount(@Nullable Direction face) {
        return 0;
    }

    @Override
    public int addEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        return 0;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.amount > 0 && this.level instanceof ServerLevel) {
            AuraHelper.polluteAura(this.level, pos, this.amount, true);
        }
    }
}
