package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 TileTubeValve: passes suction only while open. Turned by hand or closed by redstone. */
public class TileTubeValve extends TileTube {
    public boolean allowFlow = true;
    private boolean wasPoweredLastTick;
    /** Client: angle of the handle, 0 open to 360 closed. */
    public float rotation;

    public TileTubeValve(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TUBE_VALVE.get(), pos, state);
    }

    @Override
    public void update() {
        if (!this.level.isClientSide() && this.count % 5 == 0) {
            boolean powered = this.level.getBestNeighborSignal(this.worldPosition) > 0;
            boolean changed = powered != this.wasPoweredLastTick;
            this.wasPoweredLastTick = powered;
            if (changed && this.allowFlow == powered) {
                this.toggleFlow();
            }
        }
        if (this.level.isClientSide()) {
            if (!this.allowFlow && this.rotation < 360.0F) {
                this.rotation += 20.0F;
            } else if (this.allowFlow && this.rotation > 0.0F) {
                this.rotation -= 20.0F;
            }
        }
        super.update();
    }

    public void toggleFlow() {
        this.allowFlow = !this.allowFlow;
        this.level.playSound(null, this.worldPosition, ModSounds.SQUEEK.get(), SoundSource.BLOCKS, 0.7F, 0.9F + this.level.getRandom().nextFloat() * 0.2F);
        this.sync();
    }

    /** The handle is in the way on the side it faces, so it turns towards a free one. */
    @Override
    public boolean isConnectable(Direction face) {
        return face != this.facing && super.isConnectable(face);
    }

    @Override
    protected boolean canFace(Direction dir) {
        return !this.canConnectSide(dir);
    }

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {
        if (this.allowFlow) {
            super.setSuction(aspect, amount);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("flow", this.allowFlow);
        output.putBoolean("hadpower", this.wasPoweredLastTick);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.allowFlow = input.getBooleanOr("flow", true);
        this.wasPoweredLastTick = input.getBooleanOr("hadpower", false);
    }
}
