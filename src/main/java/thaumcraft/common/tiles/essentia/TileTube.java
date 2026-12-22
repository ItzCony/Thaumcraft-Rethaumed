package thaumcraft.common.tiles.essentia;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.casters.IInteractWithCaster;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.essentia.BlockTube;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 TileTube. Suction spreads from tube to tube and loses one point on each; essentia moves one point at
 * a time towards the stronger suction. Equal suction for different aspects makes the tube vent and stop.
 */
public class TileTube extends TileThaumcraft implements IEssentiaTransport, IInteractWithCaster {
    /** Index of the middle in {@link #subHit}; 0 to 5 are the arms. */
    public static final int CORE = 6;
    /** Thickness of the arms, in blocks. */
    protected static final double ARM_MIN = 0.375, ARM_MAX = 0.625;
    private static final int DEFAULT_VENT_COLOR = 0xAAAAAA;

    public Direction facing = Direction.NORTH;
    public final boolean[] openSides = {true, true, true, true, true, true};
    private @Nullable Aspect essentiaType;
    private int essentiaAmount;
    private @Nullable Aspect suctionType;
    private int suction;
    private int venting;
    protected int count;
    private int ventColor;

    public TileTube(BlockPos pos, BlockState state) {
        this(ModBlockEntities.TUBE.get(), pos, state);
    }

    protected TileTube(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // ---------------------------------------------------------------- ticking

    /** Runs on both sides. */
    public void update() {
        if (this.venting > 0) {
            this.venting--;
        }
        if (this.count == 0) {
            this.count = this.level.getRandom().nextInt(10);
        }
        if (!this.level.isClientSide()) {
            if (this.venting <= 0) {
                if (++this.count % 2 == 0) {
                    this.calculateSuction(null, false, false);
                    this.checkVenting();
                    if (this.essentiaType != null && this.essentiaAmount == 0) {
                        this.essentiaType = null;
                    }
                }
                if (this.count % 5 == 0 && this.suction > 0) {
                    this.equalizeWithNeighbours(false);
                }
            }
        } else if (this.venting > 0) {
            Random r = new Random(this.hashCode() * 4L);
            float rp = r.nextFloat() * 360.0F * Mth.DEG_TO_RAD;
            float ry = r.nextFloat() * 360.0F * Mth.DEG_TO_RAD;
            FXDispatcher.INSTANCE.drawVentParticles(
                    this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5,
                    -Mth.sin(ry) * Mth.cos(rp) / 5.0, -Mth.sin(rp) / 5.0, Mth.cos(ry) * Mth.cos(rp) / 5.0, this.ventColor);
        }
    }

    protected void calculateSuction(@Nullable Aspect filter, boolean restrict, boolean directional) {
        this.suction = 0;
        this.suctionType = null;
        for (Direction loc : Direction.values()) {
            if (directional && this.facing != loc.getOpposite() || !this.isConnectable(loc)) {
                continue;
            }
            IEssentiaTransport ic = IEssentiaTransport.connectable(this.level, this.worldPosition, loc);
            if (ic == null) {
                continue;
            }
            Aspect wanted = ic.getSuctionType(loc.getOpposite());
            Aspect held = this.getEssentiaAmount(loc) > 0 ? this.getEssentiaType(loc) : null;
            if (wanted != null && (filter != null && wanted != filter || held != null && wanted != held)) {
                continue;
            }
            int suck = ic.getSuctionAmount(loc.getOpposite());
            if (suck > 0 && suck > this.suction + 1) {
                this.setSuction(wanted == null ? filter : wanted, restrict ? suck / 2 : suck - 1);
            }
        }
    }

    private void checkVenting() {
        for (Direction loc : Direction.values()) {
            IEssentiaTransport ic = this.isConnectable(loc) ? IEssentiaTransport.connectable(this.level, this.worldPosition, loc) : null;
            if (ic == null) {
                continue;
            }
            int suck = ic.getSuctionAmount(loc.getOpposite());
            if (this.suction > 0 && (suck == this.suction || suck == this.suction - 1)
                    && this.suctionType != ic.getSuctionType(loc.getOpposite()) && !(ic instanceof TileTubeFilter)) {
                int color = this.suctionType == null ? -1 : List.copyOf(Aspect.aspects.values()).indexOf(this.suctionType);
                // as in 1.12 the event names the plain tube, so the other kinds stop without steam
                this.level.blockEvent(this.worldPosition, ModBlocks.TUBE.get(), 1, color);
                this.venting = 40;
            }
        }
    }

    protected void equalizeWithNeighbours(boolean directional) {
        if (this.essentiaAmount > 0) {
            return;
        }
        for (Direction loc : Direction.values()) {
            if (directional && this.facing == loc.getOpposite() || !this.isConnectable(loc)) {
                continue;
            }
            IEssentiaTransport ic = IEssentiaTransport.connectable(this.level, this.worldPosition, loc);
            if (ic == null || !ic.canOutputTo(loc.getOpposite())) {
                continue;
            }
            Aspect wanted = this.getSuctionType(null);
            Aspect offered = ic.getEssentiaType(loc.getOpposite());
            if (wanted != null && offered != null && wanted != offered
                    || this.getSuctionAmount(null) <= ic.getSuctionAmount(loc.getOpposite())
                    || this.getSuctionAmount(null) < ic.getMinimumSuction()) {
                continue;
            }
            Aspect a = wanted != null ? wanted : offered != null ? offered : ic.getEssentiaType(null);
            if (this.addEssentia(a, ic.takeEssentia(a, 1, loc.getOpposite()), loc) > 0) {
                if (this.level.getRandom().nextInt(100) == 0) {
                    this.level.blockEvent(this.worldPosition, ModBlocks.TUBE.get(), 0, 0);
                }
                return;
            }
        }
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        double x = this.worldPosition.getX() + 0.5, y = this.worldPosition.getY() + 0.5, z = this.worldPosition.getZ() + 0.5;
        if (id == 0) {
            this.level.playLocalSound(x, y, z, ModSounds.CREAK.get(), SoundSource.AMBIENT, 1.0F, 1.3F + this.level.getRandom().nextFloat() * 0.2F, false);
            return true;
        }
        if (id == 1) {
            if (this.level.isClientSide()) {
                if (this.venting <= 0) {
                    this.level.playLocalSound(x, y, z, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.1F,
                            1.0F + this.level.getRandom().nextFloat() * 0.1F, false);
                }
                this.venting = 50;
                this.ventColor = param >= 0 && param < Aspect.aspects.size()
                        ? List.copyOf(Aspect.aspects.values()).get(param).getColor() : DEFAULT_VENT_COLOR;
            }
            return true;
        }
        return super.triggerEvent(id, param);
    }

    /** 1.12 spilled the contents twice over: once for a tube and once for a block with essentia. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        int spilled = this.getEssentiaAmount(Direction.UP) * 2;
        if (spilled > 0 && this.level instanceof ServerLevel) {
            AuraHelper.polluteAura(this.level, pos, spilled, true);
        }
    }

    // ---------------------------------------------------------------- transport

    @Override
    public boolean isConnectable(Direction face) {
        return this.openSides[face.ordinal()];
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return this.openSides[face.ordinal()];
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return this.openSides[face.ordinal()];
    }

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {
        this.suctionType = aspect;
        this.suction = amount;
    }

    @Override
    public @Nullable Aspect getSuctionType(@Nullable Direction face) {
        return this.suctionType;
    }

    @Override
    public int getSuctionAmount(@Nullable Direction face) {
        return this.suction;
    }

    @Override
    public @Nullable Aspect getEssentiaType(@Nullable Direction face) {
        return this.essentiaType;
    }

    @Override
    public int getEssentiaAmount(@Nullable Direction face) {
        return this.essentiaAmount;
    }

    @Override
    public int takeEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        if (!this.canOutputTo(face) || this.essentiaType != aspect || this.essentiaAmount <= 0 || amount <= 0) {
            return 0;
        }
        this.essentiaAmount--;
        if (this.essentiaAmount <= 0) {
            this.essentiaType = null;
        }
        this.setChanged();
        return 1;
    }

    @Override
    public int addEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        if (!this.canInputFrom(face) || this.essentiaAmount != 0 || amount <= 0) {
            return 0;
        }
        this.essentiaType = aspect;
        this.essentiaAmount++;
        this.setChanged();
        return 1;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    // ---------------------------------------------------------------- caster

    @Override
    public boolean onCasterRightClick(Level level, ItemStack caster, Player player, BlockPos pos, Direction side, InteractionHand hand) {
        int hit = this.subHit(player);
        if (hit < 0) {
            return false;
        }
        this.playToolSound(ModSounds.TOOL.get(), 0.5F, 0.9F);
        if (!level.isClientSide()) {
            if (hit == CORE) {
                this.turn();
            } else {
                this.toggleSide(Direction.values()[hit]);
            }
        }
        return true;
    }

    /** Heard by the player who clicked only, as in 1.12. */
    protected void playToolSound(SoundEvent sound, float volume, float pitch) {
        this.level.playLocalSound(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5,
                sound, SoundSource.BLOCKS, volume, pitch + this.level.getRandom().nextFloat() * 0.2F, false);
    }

    /** Opens or closes an arm, on the tube behind it as well. */
    public void toggleSide(Direction dir) {
        boolean open = !this.openSides[dir.ordinal()];
        this.openSides[dir.ordinal()] = open;
        if (this.level.getBlockEntity(this.worldPosition.relative(dir)) instanceof TileTube other) {
            other.openSides[dir.getOpposite().ordinal()] = open;
            other.sync();
        }
        this.sync();
        BlockTube.refresh(this.level, this.worldPosition);
    }

    private void turn() {
        for (int a = this.facing.ordinal() + 1; a < 20; a++) {
            Direction dir = Direction.values()[a % 6];
            if (this.canFace(dir)) {
                this.facing = dir;
                this.sync();
                BlockTube.refresh(this.level, this.worldPosition);
                return;
            }
        }
    }

    protected boolean canFace(Direction dir) {
        return this.canConnectSide(dir.getOpposite()) && this.isConnectable(dir.getOpposite());
    }

    /** Whether there is anything to connect to, open or not. */
    public boolean canConnectSide(Direction side) {
        return this.level != null && this.level.getBlockEntity(this.worldPosition.relative(side)) instanceof IEssentiaTransport;
    }

    /** What a click can hit: the middle or an arm, as a box within the block; null for an arm that is not there. */
    public @Nullable AABB part(int index) {
        if (index == CORE) {
            return this.core();
        }
        Direction dir = Direction.values()[index];
        if (!this.canConnectSide(dir)) {
            return null;
        }
        double end = this.armEnd();
        return switch (dir) {
            case DOWN -> new AABB(ARM_MIN, 0.0, ARM_MIN, ARM_MAX, end, ARM_MAX);
            case UP -> new AABB(ARM_MIN, 1.0 - end, ARM_MIN, ARM_MAX, 1.0, ARM_MAX);
            case NORTH -> new AABB(ARM_MIN, ARM_MIN, 0.0, ARM_MAX, ARM_MAX, end);
            case SOUTH -> new AABB(ARM_MIN, ARM_MIN, 1.0 - end, ARM_MAX, ARM_MAX, 1.0);
            case WEST -> new AABB(0.0, ARM_MIN, ARM_MIN, end, ARM_MAX, ARM_MAX);
            case EAST -> new AABB(1.0 - end, ARM_MIN, ARM_MIN, 1.0, ARM_MAX, ARM_MAX);
        };
    }

    /** How far the arms reach in from the edge of the block. */
    protected double armEnd() {
        return ARM_MIN;
    }

    protected AABB core() {
        return new AABB(ARM_MIN, ARM_MIN, ARM_MIN, ARM_MAX, ARM_MAX, ARM_MAX);
    }

    /** 1.12 RayTracer.retraceBlock: index of the part the player looks at, or -1. */
    public int subHit(Player player) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getViewVector(1.0F).scale(player.blockInteractionRange()));
        int hit = -1;
        double best = Double.MAX_VALUE;
        for (int i = 0; i <= CORE; i++) {
            AABB part = this.part(i);
            if (part == null) {
                continue;
            }
            part = part.move(this.worldPosition);
            double distance = part.contains(from) ? 0.0 : part.clip(from, to).map(from::distanceToSqr).orElse(Double.MAX_VALUE);
            if (distance < best) {
                best = distance;
                hit = i;
            }
        }
        return hit;
    }

    // ---------------------------------------------------------------- persistence

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("type", Aspect.CODEC, this.essentiaType);
        output.putInt("amount", this.essentiaAmount);
        output.store("side", Direction.CODEC, this.facing);
        int open = 0;
        for (int i = 0; i < 6; i++) {
            open |= this.openSides[i] ? 1 << i : 0;
        }
        output.putInt("open", open);
        output.storeNullable("stype", Aspect.CODEC, this.suctionType);
        output.putInt("samount", this.suction);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.essentiaType = input.read("type", Aspect.CODEC).orElse(null);
        this.essentiaAmount = input.getIntOr("amount", 0);
        this.facing = input.read("side", Direction.CODEC).orElse(Direction.NORTH);
        int open = input.getIntOr("open", 63);
        for (int i = 0; i < 6; i++) {
            this.openSides[i] = (open & 1 << i) != 0;
        }
        this.suctionType = input.read("stype", Aspect.CODEC).orElse(null);
        this.suction = input.getIntOr("samount", 0);
    }
}
