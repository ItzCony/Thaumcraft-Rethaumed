package thaumcraft.common.tiles.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.entities.EntityFluxRift;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileStabilizer: spends its energy on calming flux rifts and on failing infusions. */
public class TileStabilizer extends TileThaumcraft {
    private static final int CAPACITY = 15;

    private int ticks;
    private int delay;
    private int energy;

    public TileStabilizer(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STABILIZER.get(), pos, state);
    }

    /** Runs on the server. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileStabilizer tile) {
        tile.ticks++;
        if (tile.energy < CAPACITY && tile.ticks % 20 == 0) {
            tile.energy++;
            AuraHelper.polluteAura(level, pos, 0.25F, true);
            tile.sync();
            level.updateNeighborsAt(pos, state.getBlock());
        }
        if (tile.energy > 0 && tile.delay <= 0 && tile.ticks % 5 == 0) {
            int before = tile.energy;
            tile.calmRifts(level);
            if (tile.energy != before) {
                tile.sync();
            }
        }
        if (tile.delay > 0) {
            tile.delay--;
        }
    }

    private void calmRifts(Level level) {
        for (EntityFluxRift rift : level.getEntitiesOfClass(EntityFluxRift.class, new AABB(this.worldPosition).inflate(8.0))) {
            if (rift.getStability() != EntityFluxRift.Stability.VERY_STABLE && this.mitigate(1)) {
                rift.addStability();
                this.delay += 5;
                if (this.energy <= 0) {
                    return;
                }
            }
        }
    }

    public int getEnergy() {
        return this.energy;
    }

    /** All or nothing. */
    public boolean mitigate(int amount) {
        if (this.energy < amount) {
            return false;
        }
        this.energy -= amount;
        this.level.updateNeighborsAt(this.worldPosition, this.getBlockState().getBlock());
        return true;
    }

    /** The colour shows the energy, so the chunk has to be drawn again. */
    @Override
    public void onDataPacket(Connection connection, ValueInput input) {
        super.onDataPacket(connection, input);
        this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("energy", this.energy);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.energy = Math.min(input.getIntOr("energy", 0), CAPACITY);
    }
}
