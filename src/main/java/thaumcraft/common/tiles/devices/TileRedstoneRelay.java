package thaumcraft.common.tiles.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileRedstoneRelay: both signals go from 1 to 15 and round again. */
public class TileRedstoneRelay extends TileThaumcraft {
    private int in = 1;
    private int out = 15;

    public TileRedstoneRelay(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REDSTONE_RELAY.get(), pos, state);
    }

    public int getIn() {
        return this.in;
    }

    public int getOut() {
        return this.out;
    }

    public void increaseIn() {
        this.in = this.in % 15 + 1;
        this.sync();
    }

    public void increaseOut() {
        this.out = this.out % 15 + 1;
        this.sync();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("in", this.in);
        output.putInt("out", this.out);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.in = input.getIntOr("in", 1);
        this.out = input.getIntOr("out", 15);
    }
}
