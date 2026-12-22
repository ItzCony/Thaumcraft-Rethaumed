package thaumcraft.common.tiles.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectSource;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModDataComponents;

/** Port of 1.12.2 TileJarFillable and TileJarFillableVoid: fill themselves from a tube above. */
public class TileJarFillable extends TileEssentiaStorage implements IAspectSource {
    public static final int CAPACITY = 250;
    /** Closed with a jar brace: only tubes still reach the essentia. */
    public boolean blocked;
    private int count;

    public TileJarFillable(BlockPos pos, BlockState state) {
        super(ModBlockEntities.JAR.get(), pos, state, CAPACITY);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileJarFillable jar) {
        if (++jar.count % 5 == 0 && (jar.amount < CAPACITY || jar.isVoid())) {
            jar.fill();
        }
    }

    private void fill() {
        IEssentiaTransport ic = IEssentiaTransport.connectable(this.level, this.worldPosition, Direction.UP);
        if (ic == null || !ic.canOutputTo(Direction.DOWN) || ic.getSuctionAmount(Direction.DOWN) >= this.getSuctionAmount(Direction.UP)) {
            return;
        }
        Aspect ta = this.getSuctionType(Direction.UP);
        if (ta == null && ic.getEssentiaAmount(Direction.DOWN) > 0 && this.getSuctionAmount(Direction.UP) >= ic.getMinimumSuction()) {
            ta = ic.getEssentiaType(Direction.DOWN);
        }
        if (ta != null) {
            this.addToContainer(ta, ic.takeEssentia(ta, 1, Direction.DOWN));
        }
    }

    private boolean isVoid() {
        return this.getBlockState().is(ModBlocks.JAR_VOID);
    }

    // ---------------------------------------------------------------- transport

    @Override
    public boolean isConnectable(Direction face) {
        return face == Direction.UP;
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return face == Direction.UP;
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return face == Direction.UP;
    }

    @Override
    public int getMinimumSuction() {
        return this.aspectFilter == null ? 32 : this.isVoid() ? 48 : 64;
    }

    @Override
    public @Nullable Aspect getSuctionType(@Nullable Direction face) {
        return this.aspectFilter != null ? this.aspectFilter : this.aspect;
    }

    /** A labelled jar pulls harder. A full void jar still pulls, as hard as one without a label. */
    @Override
    public int getSuctionAmount(@Nullable Direction face) {
        return this.amount < CAPACITY ? this.getMinimumSuction() : this.isVoid() ? 32 : 0;
    }

    @Override
    public int addEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        return aspect != null && this.canInputFrom(face) ? amount - this.addToContainer(aspect, amount) : 0;
    }

    // ---------------------------------------------------------------- container

    @Override
    public boolean isBlocked() {
        return this.blocked;
    }

    @Override
    public void setAspects(AspectList aspects) {
        if (aspects.size() > 0) {
            this.aspect = aspects.getAspectsSortedByAmount()[0];
            this.amount = aspects.getAmount(this.aspect);
        }
    }

    /** The void jar swallows what does not fit; 1 in 250 overflows leaks a point of flux. */
    @Override
    public int addToContainer(Aspect tag, int am) {
        int left = super.addToContainer(tag, am);
        if (left > 0 && tag == this.aspect && this.isVoid()) {
            if (this.level != null && this.level.getRandom().nextInt(250) == 0) {
                AuraHelper.polluteAura(this.level, this.worldPosition, 1.0F, true);
            }

            return 0;
        }

        return left;
    }

    // ------------------------------------------------------------------ jar item

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (this.aspect != null && this.amount > 0) {
            components.set(ModDataComponents.ASPECTS, new AspectList().add(this.aspect, this.amount));
        }

        components.set(ModDataComponents.ASPECT_FILTER, this.aspectFilter);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        this.aspectFilter = components.get(ModDataComponents.ASPECT_FILTER);
        AspectList aspects = components.get(ModDataComponents.ASPECTS);
        if (aspects != null && aspects.size() > 0) {
            this.aspect = aspects.getAspectsSortedByAmount()[0];
            this.amount = Math.min(aspects.getAmount(this.aspect), CAPACITY);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("blocked", this.blocked);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.blocked = input.getBooleanOr("blocked", false);
    }
}
