package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileAlembic. TODO(tubes): output into tubes on the unlabelled sides, with the nozzle model. */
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

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.amount > 0 && this.level instanceof ServerLevel) {
            AuraHelper.polluteAura(this.level, pos, this.amount, true);
        }
    }
}
