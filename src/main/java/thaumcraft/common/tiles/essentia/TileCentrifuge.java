package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 TileCentrifuge: draws a compound aspect from below and leaves one of its two components on top. */
public class TileCentrifuge extends TileThaumcraft implements IAspectContainer, IEssentiaTransport {
    private static final int PROCESS_TIME = 39;

    private @Nullable Aspect aspectOut;
    private @Nullable Aspect aspectIn;
    private int count;
    private int process;
    /** Client. */
    private float rotationSpeed;
    public float rotation;

    public TileCentrifuge(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CENTRIFUGE.get(), pos, state);
    }

    /** Runs on both sides. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileCentrifuge tile) {
        boolean powered = level.hasNeighborSignal(pos);
        if (level.isClientSide()) {
            tile.spin(powered);
        } else if (!powered) {
            if (tile.aspectOut == null && tile.aspectIn == null && ++tile.count % 5 == 0) {
                tile.drawEssentia();
            }
            if (tile.process > 0) {
                tile.process--;
            }
            if (tile.aspectOut == null && tile.aspectIn != null && tile.process == 0) {
                tile.aspectOut = tile.aspectIn.getComponents()[level.getRandom().nextInt(2)];
                tile.aspectIn = null;
                tile.sync();
            }
        }
    }

    private void spin(boolean powered) {
        boolean running = this.aspectIn != null && !powered;
        if (running && this.rotationSpeed < 20.0F) {
            this.rotationSpeed += 2.0F;
        }
        if (!running && this.rotationSpeed > 0.0F) {
            this.rotationSpeed -= 0.5F;
        }
        int before = (int) this.rotation;
        this.rotation += this.rotationSpeed;
        if (this.rotation % 180.0F <= 20.0F && before % 180 >= 160 && this.rotationSpeed > 0.0F) {
            this.level.playLocalSound(this.worldPosition, ModSounds.PUMP.get(), SoundSource.BLOCKS, 1.0F, 1.0F, false);
        }
    }

    private void drawEssentia() {
        IEssentiaTransport ic = IEssentiaTransport.connectable(this.level, this.worldPosition, Direction.DOWN);
        if (ic == null || !ic.canOutputTo(Direction.UP) || ic.getEssentiaAmount(Direction.UP) <= 0
                || ic.getSuctionAmount(Direction.UP) >= this.getSuctionAmount(Direction.DOWN)
                || this.getSuctionAmount(Direction.DOWN) < ic.getMinimumSuction()) {
            return;
        }
        Aspect ta = ic.getEssentiaType(Direction.UP);
        if (ta != null && !ta.isPrimal() && ic.takeEssentia(ta, 1, Direction.UP) == 1) {
            this.aspectIn = ta;
            this.process = PROCESS_TIME;
            this.sync();
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.aspectOut != null && this.level instanceof ServerLevel) {
            AuraHelper.polluteAura(this.level, pos, 1.0F, true);
        }
    }

    // ---------------------------------------------------------------- container

    @Override
    public AspectList getAspects() {
        return this.aspectOut == null ? new AspectList() : new AspectList().add(this.aspectOut, 1);
    }

    @Override
    public void setAspects(AspectList aspects) {}

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return true;
    }

    @Override
    public int addToContainer(Aspect tag, int amount) {
        if (amount > 0 && this.aspectOut == null) {
            this.aspectOut = tag;
            this.sync();
            amount--;
        }
        return amount;
    }

    @Override
    public boolean takeFromContainer(@Nullable Aspect tag, int amount) {
        if (this.aspectOut == null || tag != this.aspectOut) {
            return false;
        }
        this.aspectOut = null;
        this.sync();
        return true;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        return amount == 1 && tag == this.aspectOut;
    }

    @Override
    public int containerContains(Aspect tag) {
        return tag == this.aspectOut ? 1 : 0;
    }

    // ---------------------------------------------------------------- transport

    @Override
    public boolean isConnectable(Direction face) {
        return face.getAxis().isVertical();
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return face == Direction.DOWN;
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return face == Direction.UP;
    }

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {}

    @Override
    public @Nullable Aspect getSuctionType(@Nullable Direction face) {
        return null;
    }

    @Override
    public int getSuctionAmount(@Nullable Direction face) {
        return face != Direction.DOWN || this.level.hasNeighborSignal(this.worldPosition) ? 0 : this.aspectIn == null ? 128 : 64;
    }

    @Override
    public @Nullable Aspect getEssentiaType(@Nullable Direction face) {
        return this.aspectOut;
    }

    @Override
    public int getEssentiaAmount(@Nullable Direction face) {
        return this.aspectOut == null ? 0 : 1;
    }

    @Override
    public int takeEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        return this.canOutputTo(face) && this.takeFromContainer(aspect, amount) ? amount : 0;
    }

    @Override
    public int addEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        if (this.aspectIn != null || aspect == null || aspect.isPrimal()) {
            return 0;
        }
        this.aspectIn = aspect;
        this.process = PROCESS_TIME;
        this.sync();
        return 1;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    // ---------------------------------------------------------------- persistence

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("aspectIn", Aspect.CODEC, this.aspectIn);
        output.storeNullable("aspectOut", Aspect.CODEC, this.aspectOut);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.aspectIn = input.read("aspectIn", Aspect.CODEC).orElse(null);
        this.aspectOut = input.read("aspectOut", Aspect.CODEC).orElse(null);
    }
}
