package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.tiles.TileThaumcraft;

/** The part 1.12.2 TileJarFillable and TileAlembic had in common: one kind of essentia and an optional label. */
public abstract class TileEssentiaStorage extends TileThaumcraft implements IAspectContainer, IEssentiaTransport {
    public final int capacity;
    public @Nullable Aspect aspect;
    /** Aspect on the label; nothing else is accepted while it is there. */
    public @Nullable Aspect aspectFilter;
    public int amount;
    /** Side the label is on. */
    public Direction facing = Direction.NORTH;

    protected TileEssentiaStorage(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity) {
        super(type, pos, state);
        this.capacity = capacity;
    }

    @Override
    public AspectList getAspects() {
        return this.aspect != null && this.amount > 0 ? new AspectList().add(this.aspect, this.amount) : new AspectList();
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int am) {
        return this.amount >= am && tag == this.aspect;
    }

    @Override
    public int containerContains(Aspect tag) {
        return tag == this.aspect ? this.amount : 0;
    }

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return this.aspectFilter == null || this.aspectFilter == tag;
    }

    /** Returns what did not fit. */
    @Override
    public int addToContainer(Aspect tag, int am) {
        if (am <= 0 || !this.doesContainerAccept(tag) || this.amount > 0 && tag != this.aspect) {
            return am;
        }

        int added = Math.min(am, this.capacity - this.amount);
        if (added > 0) {
            this.aspect = tag;
            this.amount += added;
            this.sync();
        }

        return am - added;
    }

    /** All or nothing. */
    @Override
    public boolean takeFromContainer(@Nullable Aspect tag, int am) {
        if (tag == null || tag != this.aspect || this.amount < am) {
            return false;
        }

        this.amount -= am;
        if (this.amount == 0) {
            this.aspect = null;
        }

        this.sync();
        return true;
    }

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {}

    @Override
    public @Nullable Aspect getEssentiaType(@Nullable Direction face) {
        return this.aspect;
    }

    @Override
    public int getEssentiaAmount(@Nullable Direction face) {
        return this.amount;
    }

    @Override
    public int takeEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        return this.canOutputTo(face) && this.takeFromContainer(aspect, amount) ? amount : 0;
    }

    public int comparatorSignal() {
        return Mth.floor((float) this.amount / this.capacity * 14.0F) + (this.amount > 0 ? 1 : 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("Aspect", Aspect.CODEC, this.aspect);
        output.storeNullable("AspectFilter", Aspect.CODEC, this.aspectFilter);
        output.putInt("Amount", this.amount);
        output.store("facing", Direction.CODEC, this.facing);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.aspect = input.read("Aspect", Aspect.CODEC).orElse(null);
        this.aspectFilter = input.read("AspectFilter", Aspect.CODEC).orElse(null);
        this.amount = this.aspect == null ? 0 : Mth.clamp(input.getIntOr("Amount", 0), 0, this.capacity);
        this.facing = input.read("facing", Direction.CODEC).orElse(Direction.NORTH);
    }
}
