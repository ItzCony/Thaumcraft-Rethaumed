package thaumcraft.common.tiles.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import thaumcraft.common.blocks.devices.BlockDioptra;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.common.world.aura.AuraChunk;
import thaumcraft.common.world.aura.AuraHandler;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileDioptra: looks up the aura of 13x13 chunks once a second. */
public class TileDioptra extends TileThaumcraft {
    public static final int SIZE = 13;
    private static final int MAX = 64;

    /** From 0 to 64 for each chunk, x first. */
    private int[] grid = new int[SIZE * SIZE];
    private int counter;

    public TileDioptra(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DIOPTRA.get(), pos, state);
    }

    public int[] getGrid() {
        return this.grid;
    }

    /** Runs on the server. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileDioptra tile) {
        if (++tile.counter % 20 != 0) {
            return;
        }
        boolean vis = state.getValue(BlockDioptra.ENABLED);
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                AuraChunk aura = AuraHandler.getAuraChunk(level, pos.offset(x * 16 - SIZE / 2 * 16, 0, z * 16 - SIZE / 2 * 16));
                float amount = aura == null ? 0.0F : vis ? aura.getVis() : aura.getFlux();
                tile.grid[x + z * SIZE] = (int) Math.min(MAX, amount / AuraHandler.AURA_CEILING * MAX);
            }
        }
        tile.sync();
    }

    public int getSignal() {
        float part = this.grid[SIZE * SIZE / 2] / (float) MAX;
        return Mth.floor(part * 14.0F) + (part > 0.0F ? 1 : 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putIntArray("grid_a", this.grid);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.getIntArray("grid_a").filter(g -> g.length == SIZE * SIZE).ifPresent(g -> this.grid = g);
    }
}
