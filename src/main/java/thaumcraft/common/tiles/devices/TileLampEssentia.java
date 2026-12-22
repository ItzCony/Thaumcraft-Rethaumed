package thaumcraft.common.tiles.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IEssentiaTransport;

/** The lamps of growth and fertility: both drink one essentia from the side they stand on. */
public abstract class TileLampEssentia extends TileLamp implements IEssentiaTransport {
    private final Aspect fuel;
    public int charges;
    private int drawDelay;

    protected TileLampEssentia(BlockEntityType<?> type, Aspect fuel, int charges, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.fuel = fuel;
        this.charges = charges;
    }

    @Override
    public boolean isFuelled() {
        return this.charges > 0;
    }

    /** How strongly it pulls from below. */
    protected abstract int suction();

    protected final boolean drawEssentia() {
        if (++this.drawDelay % 5 != 0) {
            return false;
        }
        Direction face = this.facing();
        IEssentiaTransport source = IEssentiaTransport.connectable(this.level, this.worldPosition, face);
        return source != null && source.canOutputTo(face.getOpposite()) && source.getSuctionAmount(face.getOpposite()) < this.suction()
                && source.takeEssentia(this.fuel, 1, face.getOpposite()) == 1;
    }

    @Override
    public boolean isConnectable(@Nullable Direction face) {
        return face == this.facing();
    }

    @Override
    public boolean canInputFrom(@Nullable Direction face) {
        return face == this.facing();
    }

    @Override
    public boolean canOutputTo(@Nullable Direction face) {
        return false;
    }

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {}

    @Override
    public @Nullable Aspect getSuctionType(@Nullable Direction face) {
        return this.fuel;
    }

    @Override
    public int getSuctionAmount(@Nullable Direction face) {
        return face == this.facing() ? this.suction() : 0;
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
    public int takeEssentia(Aspect aspect, int amount, @Nullable Direction face) {
        return 0;
    }

    @Override
    public int addEssentia(Aspect aspect, int amount, @Nullable Direction face) {
        return 0;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("charges", this.charges);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.charges = input.getIntOr("charges", 0);
    }
}
