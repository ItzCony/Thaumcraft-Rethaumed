package thaumcraft.common.tiles.devices;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.NoteBlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.common.blocks.devices.BlockArcaneEar;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TileArcaneEar: listens for note blocks within 64 blocks that play its note on its instrument. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public class TileArcaneEar extends TileThaumcraft {
    private static final double RANGE = 64.0;

    private record Heard(BlockPos pos, int instrument, int note) {}

    /** The notes of this tick. */
    private static final Map<Level, List<Heard>> NOTES = new WeakHashMap<>();

    public int note;
    /** Ordinal of the instrument, which depends on the block behind as with a note block. */
    public int tone;
    private int redstoneSignal;

    public TileArcaneEar(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARCANE_EAR.get(), pos, state);
    }

    @SubscribeEvent
    static void onNote(NoteBlockEvent.Play event) {
        if (event.getLevel() instanceof Level level && !level.isClientSide()) {
            NOTES.computeIfAbsent(level, l -> new ArrayList<>())
                    .add(new Heard(event.getPos().immutable(), event.getInstrument().ordinal(), event.getVanillaNoteId()));
        }
    }

    @SubscribeEvent
    static void onTick(LevelTickEvent.Post event) {
        NOTES.remove(event.getLevel());
    }

    /** Runs on the server. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileArcaneEar tile) {
        if (tile.redstoneSignal > 0 && --tile.redstoneSignal == 0) {
            tile.setSignal(false);
        }
        for (Heard heard : NOTES.getOrDefault(level, List.of())) {
            if (heard.instrument == tile.tone && heard.note == tile.note && heard.pos.distSqr(pos) <= RANGE * RANGE) {
                tile.triggerNote();
                if (((BlockArcaneEar) state.getBlock()).toggle) {
                    tile.setSignal(!tile.getBlockState().getValue(BlockArcaneEar.ENABLED));
                } else {
                    tile.redstoneSignal = 10;
                    tile.setSignal(true);
                }
                break;
            }
        }
    }

    /** Also through the block it sits on. */
    private void setSignal(boolean on) {
        BlockState state = this.getBlockState();
        this.level.setBlockAndUpdate(this.worldPosition, state.setValue(BlockArcaneEar.ENABLED, on));
        this.level.updateNeighborsAt(this.behind(), state.getBlock());
    }

    private BlockPos behind() {
        Direction facing = this.getBlockState().getValue(BlockArcaneEar.FACING);
        return this.worldPosition.relative(facing.getOpposite());
    }

    public void updateTone() {
        NoteBlockInstrument instrument = this.level.getBlockState(this.behind()).instrument();
        this.tone = (instrument.worksAboveNoteBlock() ? NoteBlockInstrument.HARP : instrument).ordinal();
        this.setChanged();
    }

    public void changePitch() {
        this.note = (this.note + 1) % 25;
        this.sync(); // for goggles
    }

    public void triggerNote() {
        this.level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), this.tone, this.note);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("note", this.note);
        output.putInt("tone", this.tone);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.note = Math.clamp(input.getIntOr("note", 0), 0, 24);
        this.tone = input.getIntOr("tone", 0);
    }
}
