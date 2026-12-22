package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileTubeFilter: only passes the suction of one aspect. */
public class TileTubeFilter extends TileTube implements IAspectContainer {
    public @Nullable Aspect aspectFilter;

    public TileTubeFilter(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TUBE_FILTER.get(), pos, state);
    }

    @Override
    protected void calculateSuction(@Nullable Aspect filter, boolean restrict, boolean directional) {
        super.calculateSuction(this.aspectFilter, restrict, directional);
    }

    /** The filter's aspect, with an amount of -1: only to be displayed. */
    @Override
    public AspectList getAspects() {
        return this.aspectFilter == null ? new AspectList() : new AspectList().add(this.aspectFilter, -1);
    }

    @Override
    public void setAspects(AspectList aspects) {}

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return false;
    }

    @Override
    public int addToContainer(Aspect tag, int amount) {
        return 0;
    }

    @Override
    public boolean takeFromContainer(@Nullable Aspect tag, int amount) {
        return false;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        return false;
    }

    @Override
    public int containerContains(Aspect tag) {
        return 0;
    }

    /** The middle of the tube has the colour of the aspect, so the chunk has to be drawn again. */
    @Override
    public void onDataPacket(Connection connection, ValueInput input) {
        super.onDataPacket(connection, input);
        this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("AspectFilter", Aspect.CODEC, this.aspectFilter);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.aspectFilter = input.read("AspectFilter", Aspect.CODEC).orElse(null);
    }
}
