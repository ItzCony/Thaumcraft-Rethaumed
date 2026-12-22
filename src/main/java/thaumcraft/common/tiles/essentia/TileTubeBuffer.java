package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.tiles.devices.TileBellows;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 TileTubeBuffer: holds up to ten points of any aspects. Its suction is 1, or 32 for each bellows; a
 * side can be choked to a suction of 1 or of none.
 */
public class TileTubeBuffer extends TileTube implements IAspectContainer {
    public static final int MAX_AMOUNT = 10;

    public AspectList aspects = new AspectList();
    /** By side: 0 free, 1 weak, 2 none. */
    public byte[] chokedSides = new byte[6];
    private int bellows = -1;

    public TileTubeBuffer(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TUBE_BUFFER.get(), pos, state);
    }

    @Override
    public void update() {
        this.count++;
        if (this.bellows < 0 || this.count % 20 == 0) {
            this.bellows = TileBellows.getBellows(this.level, this.worldPosition, Direction.values());
        }
        if (!this.level.isClientSide() && this.count % 5 == 0 && this.aspects.visSize() < MAX_AMOUNT) {
            this.fillBuffer();
        }
    }

    private void fillBuffer() {
        for (Direction dir : Direction.values()) {
            IEssentiaTransport ic = this.canInputFrom(dir) ? IEssentiaTransport.connectable(this.level, this.worldPosition, dir) : null;
            if (ic != null && ic.getEssentiaAmount(dir.getOpposite()) > 0
                    && ic.getSuctionAmount(dir.getOpposite()) < this.getSuctionAmount(dir)
                    && this.getSuctionAmount(dir) >= ic.getMinimumSuction()) {
                Aspect ta = ic.getEssentiaType(dir.getOpposite());
                this.addToContainer(ta, ic.takeEssentia(ta, 1, dir.getOpposite()));
                return;
            }
        }
    }

    public int comparatorSignal() {
        return Mth.floor(this.aspects.visSize() / (float) MAX_AMOUNT * 14.0F) + (this.aspects.visSize() > 0 ? 1 : 0);
    }

    // ---------------------------------------------------------------- container

    @Override
    public AspectList getAspects() {
        return this.aspects;
    }

    @Override
    public void setAspects(AspectList aspects) {}

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return true;
    }

    /** One point at a time only. */
    @Override
    public int addToContainer(Aspect tag, int amount) {
        if (amount != 1 || this.aspects.visSize() >= MAX_AMOUNT) {
            return amount;
        }
        this.aspects.add(tag, amount);
        this.sync();
        return 0;
    }

    @Override
    public boolean takeFromContainer(@Nullable Aspect tag, int amount) {
        if (tag == null || this.aspects.getAmount(tag) < amount) {
            return false;
        }
        this.aspects.remove(tag, amount);
        this.sync();
        return true;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        return this.aspects.getAmount(tag) >= amount;
    }

    @Override
    public int containerContains(Aspect tag) {
        return this.aspects.getAmount(tag);
    }

    // ---------------------------------------------------------------- transport

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {}

    @Override
    public @Nullable Aspect getSuctionType(@Nullable Direction face) {
        return null;
    }

    @Override
    public int getSuctionAmount(@Nullable Direction face) {
        int choke = this.chokedSides[face.ordinal()];
        return choke == 2 ? 0 : this.bellows > 0 && choke != 1 ? this.bellows * 32 : 1;
    }

    /** Any of the aspects inside, so tubes get to draw all of them. */
    @Override
    public @Nullable Aspect getEssentiaType(@Nullable Direction face) {
        return this.aspects.size() > 0 ? this.aspects.getAspects()[this.level.getRandom().nextInt(this.aspects.size())] : null;
    }

    @Override
    public int getEssentiaAmount(@Nullable Direction face) {
        return this.aspects.visSize();
    }

    /** Gives nothing while another side pulls harder. */
    @Override
    public int takeEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        if (aspect == null || !this.canOutputTo(face)) {
            return 0;
        }
        IEssentiaTransport ic = IEssentiaTransport.connectable(this.level, this.worldPosition, face);
        int suction = ic == null ? 0 : ic.getSuctionAmount(face.getOpposite());
        for (Direction dir : Direction.values()) {
            IEssentiaTransport other = dir != face && this.canOutputTo(dir)
                    ? IEssentiaTransport.connectable(this.level, this.worldPosition, dir) : null;
            if (other != null) {
                int sa = other.getSuctionAmount(dir.getOpposite());
                Aspect su = other.getSuctionType(dir.getOpposite());
                if ((su == aspect || su == null) && suction < sa && this.getSuctionAmount(dir) < sa) {
                    return 0;
                }
            }
        }
        amount = Math.min(amount, this.aspects.getAmount(aspect));
        return this.takeFromContainer(aspect, amount) ? amount : 0;
    }

    @Override
    public int addEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        return aspect != null && this.canInputFrom(face) ? amount - this.addToContainer(aspect, amount) : 0;
    }

    // ---------------------------------------------------------------- caster

    @Override
    public boolean onCasterRightClick(Level level, ItemStack caster, Player player, BlockPos pos, Direction side, InteractionHand hand) {
        int hit = this.subHit(player);
        if (hit < 0 || hit == CORE) {
            return false;
        }
        if (player.isShiftKeyDown()) {
            this.playToolSound(ModSounds.SQUEEK.get(), 0.6F, 2.0F);
            if (!level.isClientSide()) {
                this.chokedSides[hit] = (byte) ((this.chokedSides[hit] + 1) % 3);
                this.sync();
            }
        } else {
            this.playToolSound(ModSounds.TOOL.get(), 0.5F, 0.9F);
            if (!level.isClientSide()) {
                this.toggleSide(Direction.values()[hit]);
            }
        }
        return true;
    }

    @Override
    protected AABB core() {
        return new AABB(0.25, 0.25, 0.25, 0.75, 0.75, 0.75);
    }

    @Override
    protected double armEnd() {
        return 0.5;
    }

    // ---------------------------------------------------------------- persistence

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Aspects", AspectList.CODEC, this.aspects);
        int choke = 0;
        for (int i = 0; i < 6; i++) {
            choke |= this.chokedSides[i] << i * 2;
        }
        output.putInt("choke", choke);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.aspects = input.read("Aspects", AspectList.CODEC).orElseGet(AspectList::new);
        int choke = input.getIntOr("choke", 0);
        for (int i = 0; i < 6; i++) {
            this.chokedSides[i] = (byte) (choke >> i * 2 & 3);
        }
    }
}
