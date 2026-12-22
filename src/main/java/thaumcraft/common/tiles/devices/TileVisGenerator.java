package thaumcraft.common.tiles.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.blocks.devices.BlockVisGenerator;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileVisGenerator: one vis gives 1000 FE, 20 of them a tick for the block in front. */
public class TileVisGenerator extends TileThaumcraft {
    private static final int CAPACITY = 1000;
    private static final int MAX_EXTRACT = 20;

    /** Only shown: the generator gives by itself. */
    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, 0, 0);

    public TileVisGenerator(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VIS_GENERATOR.get(), pos, state);
    }

    /** Runs on the server. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileVisGenerator tile) {
        if (!state.getValue(BlockVisGenerator.ENABLED)) {
            return;
        }
        int stored = tile.energy.getAmountAsInt();
        if (stored == 0) {
            stored = (int) (AuraHelper.drainVis(level, pos, 1.0F, false) * CAPACITY);
            if (stored > 0) {
                tile.energy.set(stored);
                tile.sync();
            }
        }
        int given = push(level, pos, state.getValue(BlockVisGenerator.FACING), Math.min(stored, MAX_EXTRACT), false);
        if (given > 0) {
            tile.energy.set(stored - given);
            tile.setChanged();
            if (given == stored) {
                tile.sync();
            }
        }
    }

    /** How much the block on that side of a generator at pos takes. */
    public static int push(Level level, BlockPos pos, Direction face, int amount, boolean simulate) {
        EnergyHandler target = level.getCapability(Capabilities.Energy.BLOCK, pos.relative(face), face.getOpposite());
        if (target == null || amount <= 0) {
            return 0;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int given = target.insert(amount, transaction);
            if (!simulate) {
                transaction.commit();
            }
            return given;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        this.energy.serialize(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.energy.deserialize(input);
    }
}
