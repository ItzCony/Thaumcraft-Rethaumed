package thaumcraft.common.tiles.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectSource;
import thaumcraft.common.blocks.devices.BlockMirror;
import thaumcraft.common.lib.events.EssentiaHandler;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileMirrorEssentia: stands for the jars up to 8 blocks in front of the mirror it is linked to. */
public class TileMirrorEssentia extends TileMirrorBase implements IAspectSource {
    private static final int RANGE = 8;
    private static final int STREAM_LENGTH = 5;

    public TileMirrorEssentia(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MIRROR_ESSENTIA.get(), pos, state);
    }

    @Override
    protected int fluxThreshold() {
        return 64;
    }

    private static Direction facing(TileMirrorBase mirror) {
        return mirror.getBlockState().getValue(BlockMirror.FACING);
    }

    /** Shows nothing, so it counts as an empty jar (1.12: null). */
    @Override
    public AspectList getAspects() {
        return new AspectList();
    }

    @Override
    public void setAspects(AspectList aspects) {}

    @Override
    public boolean isBlocked() {
        return false;
    }

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        TileMirrorBase target = this.target();
        return target == null || EssentiaHandler.canAcceptEssentia(target, tag, facing(target), RANGE, true);
    }

    @Override
    public int addToContainer(Aspect tag, int amount) {
        if (amount > 1 || !this.isLinkValid()) {
            return amount;
        }
        TileMirrorBase target = this.target();
        if (!EssentiaHandler.addEssentia(target, tag, facing(target), RANGE, true, STREAM_LENGTH)) {
            return 1;
        }
        this.instability += amount;
        this.setChanged();
        return 0;
    }

    @Override
    public boolean takeFromContainer(@Nullable Aspect tag, int amount) {
        if (tag == null || amount > 1 || !this.isLinkValid()) {
            return false;
        }
        TileMirrorBase target = this.target();
        if (!EssentiaHandler.drainEssentia(target, tag, facing(target), RANGE, true, STREAM_LENGTH, () -> true)) {
            return false;
        }
        this.instability += amount;
        this.setChanged();
        return true;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        if (amount > 1 || !this.isLinkValid()) {
            return false;
        }
        TileMirrorBase target = this.target();
        return EssentiaHandler.findEssentia(target, tag, facing(target), RANGE, true);
    }

    @Override
    public int containerContains(Aspect tag) {
        return 0;
    }
}
