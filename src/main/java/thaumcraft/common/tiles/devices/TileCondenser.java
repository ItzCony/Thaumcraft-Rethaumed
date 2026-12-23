package thaumcraft.common.tiles.devices;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.devices.BlockCondenser;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 TileCondenser: burns essentia to turn the flux of the aura into essentia, the faster the more lattice is on it. */
public class TileCondenser extends TileThaumcraft implements IEssentiaTransport {
    public static final double RANGE_SQR = 74.0;
    private static final int MAX = 100;

    private int essentia;
    private int flux;
    private int count;
    private final List<BlockPos> lattice = new ArrayList<>();
    private final List<BlockPos> unclogged = new ArrayList<>();
    /** Below zero: to be counted again. */
    private float latticeCount = -1.0F;
    /** Ticks for one point of flux, 0 without a lattice. */
    public int interval;
    /** Essentia for one point of flux. */
    public int cost;

    public TileCondenser(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONDENSER.get(), pos, state);
    }

    /** Runs on both sides. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileCondenser tile) {
        if (tile.latticeCount < 0.0F) {
            tile.countLattice(level);
        }
        tile.count++;
        if (!state.getValue(BlockCondenser.ENABLED) || tile.latticeCount <= 0.0F) {
            return;
        }
        if (level.isClientSide()) {
            tile.sparkle(level.getRandom());
            return;
        }
        if (tile.count % 5 == 0 && tile.essentia < MAX) {
            tile.fill(level);
        }
        if (tile.interval > 0 && tile.essentia >= tile.cost && tile.flux < MAX && tile.count % tile.interval == 0
                && AuraHelper.getFlux(level, pos) >= 1.0F) {
            AuraHelper.drainFlux(level, pos, 1.0F, false);
            tile.essentia -= tile.cost;
            tile.flux++;
            if (level.getRandom().nextInt(50) == 0) {
                tile.clogLattice(level);
            }
            tile.sync();
        }
    }

    private void sparkle(RandomSource random) {
        if (this.essentia > 0 && !this.unclogged.isEmpty() && this.count % Math.max(3, this.interval / 50) == 0) {
            BlockPos at = this.unclogged.get(random.nextInt(this.unclogged.size()));
            FXDispatcher.INSTANCE.spark(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 4.5F + random.nextFloat(),
                    0.33F + random.nextFloat() * 0.66F, 0.33F + random.nextFloat() * 0.66F, 0.33F + random.nextFloat() * 0.66F, 0.8F);
        }
    }

    private void clogLattice(Level level) {
        if (this.unclogged.isEmpty()) {
            return;
        }
        RandomSource random = level.getRandom();
        int i = random.nextInt(this.unclogged.size());
        if (i == 0) { // the piece right above the condenser stops everything, so it gets a second chance
            i = random.nextInt(this.unclogged.size());
        }
        BlockPos pos = this.unclogged.get(i);
        BlockState state = level.getBlockState(pos);
        if (state.is(ModBlocks.CONDENSER_LATTICE)) {
            level.setBlock(pos, ModBlocks.CONDENSER_LATTICE_DIRTY.get().withPropertiesOf(state), Block.UPDATE_ALL);
        }
    }

    private void fill(Level level) {
        for (int i = 0; i < 4; i++) {
            Direction face = Direction.from2DDataValue(i);
            Direction back = face.getOpposite();
            IEssentiaTransport source = IEssentiaTransport.connectable(level, this.worldPosition, face);
            if (source == null) {
                continue;
            }
            if (!source.canOutputTo(back)) {
                continue;
            }
            Aspect aspect = source.getEssentiaAmount(back) > 0 && source.getSuctionAmount(back) < this.getSuctionAmount(face)
                    && this.getSuctionAmount(face) >= source.getMinimumSuction() ? source.getEssentiaType(back) : null;
            if (aspect == null) {
                continue;
            }
            if (aspect == Aspect.FLUX) {
                if (source.takeEssentia(aspect, 1, back) > 0) { // 1.12 left it in the tube
                    this.clogLattice(level);
                }
            } else {
                this.essentia += source.takeEssentia(aspect, 1, back);
            }
            this.sync();
            if (this.essentia >= MAX) {
                return;
            }
        }
    }

    // ---------------------------------------------------------------- lattice

    /** The lattice has changed. */
    public void recount() {
        this.latticeCount = -1.0F;
    }

    private void countLattice(Level level) {
        this.lattice.clear();
        this.unclogged.clear();
        this.latticeCount = 0.0F;
        this.interval = 0;
        this.count(level, this.worldPosition, true, false, new HashSet<>());
        if (this.latticeCount <= 0.0F) {
            this.latticeCount = 0.0F;
        } else {
            this.latticeCount = Math.min(this.latticeCount, 40.0F);
            this.interval = Math.max(5, Math.round(600.0F - this.latticeCount * 15.0F));
            this.cost = (int) (4.0 + Math.sqrt(this.lattice.size()));
        }
    }

    /**
     * 1.12 performCheck. A piece with others behind it counts, less so when it is crowded; nothing counts behind a clogged one.
     *
     * @param first only look up from the condenser
     */
    private void count(Level level, BlockPos pos, boolean first, boolean clogged, Set<BlockPos> history) {
        if (this.latticeCount < 0.0F) {
            return;
        }
        history.add(pos);
        boolean found = false;
        int sides = 0;
        for (Direction face : first ? new Direction[] {Direction.UP} : Direction.values()) {
            BlockPos next = pos.relative(face);
            BlockState state = level.getBlockState(next);
            boolean clean = state.is(ModBlocks.CONDENSER_LATTICE);
            boolean dirty = state.is(ModBlocks.CONDENSER_LATTICE_DIRTY);
            if (first && dirty) {
                clogged = true;
            }
            if (clean || dirty) {
                sides++;
            }
            if (history.contains(next)) {
                continue;
            }
            if (face == Direction.DOWN && state.is(ModBlocks.CONDENSER)) {
                this.latticeCount = -99.0F; // two condensers can not share a lattice
                return;
            }
            if (this.worldPosition.getY() < next.getY() && this.worldPosition.distSqr(next) <= RANGE_SQR && (clean || dirty)) {
                this.lattice.add(next);
                if (clean) {
                    this.unclogged.add(next);
                }
                found = true;
                this.count(level, next, false, clogged || dirty, history);
            }
        }
        if (found && !clogged) {
            this.latticeCount += 1.0F - 0.15F * sides;
        }
    }

    // ---------------------------------------------------------------- transport

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.flux > 0 && this.level instanceof ServerLevel) {
            AuraHelper.polluteAura(this.level, pos, this.flux, true);
        }
    }

    @Override
    public boolean isConnectable(@Nullable Direction face) {
        return face != Direction.UP;
    }

    @Override
    public boolean canInputFrom(@Nullable Direction face) {
        return face != Direction.UP && face != Direction.DOWN;
    }

    @Override
    public boolean canOutputTo(@Nullable Direction face) {
        return face == Direction.DOWN;
    }

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {}

    @Override
    public @Nullable Aspect getSuctionType(@Nullable Direction face) {
        return null;
    }

    @Override
    public int getSuctionAmount(@Nullable Direction face) {
        return face != Direction.DOWN && this.essentia < MAX ? 128 : 0;
    }

    @Override
    public int takeEssentia(@Nullable Aspect aspect, int amount, @Nullable Direction face) {
        int taken = this.canOutputTo(face) && (aspect == null || aspect == Aspect.FLUX) ? Math.min(amount, this.flux) : 0;
        if (taken > 0) {
            this.flux -= taken;
            this.sync();
        }
        return taken;
    }

    /** 1.12 took it and forgot to store it. */
    @Override
    public int addEssentia(@Nullable Aspect aspect, int amount, @Nullable Direction face) {
        return this.canInputFrom(face) ? Math.min(amount, MAX - this.essentia) : 0;
    }

    @Override
    public @Nullable Aspect getEssentiaType(@Nullable Direction face) {
        return Aspect.FLUX;
    }

    @Override
    public int getEssentiaAmount(@Nullable Direction face) {
        return this.flux;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    // ---------------------------------------------------------------- persistence

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putShort("essentia", (short) this.essentia);
        output.putShort("flux", (short) this.flux);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.essentia = input.getShortOr("essentia", (short) 0);
        this.flux = input.getShortOr("flux", (short) 0);
        this.recount(); // in 1.12 the client looked only once and then sparkled where the lattice had been
    }
}
