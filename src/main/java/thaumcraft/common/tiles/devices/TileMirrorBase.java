package thaumcraft.common.tiles.devices;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModDataComponents;

/** The link between two mirrors, the same for items and essentia in 1.12.2 (TileMirror, TileMirrorEssentia). */
public abstract class TileMirrorBase extends TileThaumcraft {
    private static final int SHORTEST_CHECK = 40;
    private static final int LONGEST_CHECK = 600;

    public boolean linked;
    /** Stays when the other mirror is gone, so that a new one in its place is linked again. */
    public @Nullable GlobalPos link;
    /** Use of the mirror; too much of it leaks flux. */
    protected int instability;
    protected int count;
    private int checkInterval = SHORTEST_CHECK;

    protected TileMirrorBase(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Points of instability that become one point of flux. */
    protected abstract int fluxThreshold();

    public static void serverTick(Level level, BlockPos pos, BlockState state, TileMirrorBase tile) {
        tile.serverTick();
    }

    protected void serverTick() {
        if (this.instability > this.fluxThreshold()) {
            AuraHelper.polluteAura(this.level, this.worldPosition, 1.0F, true);
            this.instability -= this.fluxThreshold();
            this.setChanged();
        }
        if (this.instability > 0 && this.count % 100 == 0) {
            this.instability--;
        }
        if (this.count++ % this.checkInterval == 0) {
            if (this.isLinkIntact()) {
                this.checkInterval = SHORTEST_CHECK;
            } else {
                if (this.checkInterval < LONGEST_CHECK) {
                    this.checkInterval += 20;
                }
                this.restoreLink();
            }
        }
    }

    // ------------------------------------------------------------------ link

    private GlobalPos here() {
        return GlobalPos.of(this.level.dimension(), this.worldPosition);
    }

    /** The mirror of the same kind at the other end; loads its chunk. */
    protected @Nullable TileMirrorBase target() {
        ServerLevel there = this.targetLevel();
        return there != null && there.getBlockEntity(this.link.pos()) instanceof TileMirrorBase mirror && mirror.getType() == this.getType()
                ? mirror : null;
    }

    private @Nullable ServerLevel targetLevel() {
        return this.link != null && this.level instanceof ServerLevel here ? here.getServer().getLevel(this.link.dimension()) : null;
    }

    private void setLinked(boolean linked) {
        if (this.linked != linked) {
            this.linked = linked;
            this.sync();
        }
    }

    /** 1.12 isLinkValid: both ends know each other. Gives the link up when they do not. */
    public boolean isLinkValid() {
        if (!this.linked) {
            return false;
        }
        TileMirrorBase target = this.target();
        this.setLinked(target != null && target.linked && this.here().equals(target.link));
        return this.linked;
    }

    /** 1.12 isLinkValidSimple, without loading the other chunk every time: a mirror that is removed says so itself. */
    private boolean isLinkIntact() {
        if (!this.linked) {
            return false;
        }
        ServerLevel there = this.targetLevel();
        if (this.count > 1 && there != null && !there.isLoaded(this.link.pos())) {
            return true;
        }
        TileMirrorBase target = this.target();
        return target != null && target.linked && this.here().equals(target.link);
    }

    /** Links both ends, unless the other mirror already leads elsewhere. */
    public void restoreLink() {
        TileMirrorBase target = this.target();
        if (target == null) {
            this.setLinked(false);
        } else if (!target.isLinkValid()) {
            target.link = this.here();
            target.linked = true;
            target.sync();
            this.linked = true;
            this.sync();
        }
    }

    /** Called when this mirror is taken away. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        ServerLevel there = this.linked ? this.targetLevel() : null;
        if (there != null && there.isLoaded(this.link.pos())) {
            TileMirrorBase target = this.target();
            if (target != null) {
                target.setLinked(false);
            }
        }
    }

    // ------------------------------------------------------------------ mirror item

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (this.linked && this.link != null) {
            components.set(ModDataComponents.MIRROR_LINK, this.link);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        this.link = components.get(ModDataComponents.MIRROR_LINK);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("linked", this.linked);
        output.storeNullable("link", GlobalPos.CODEC, this.link);
        output.putInt("instability", this.instability);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.linked = input.getBooleanOr("linked", false);
        this.link = input.read("link", GlobalPos.CODEC).orElse(null);
        this.instability = input.getIntOr("instability", 0);
    }
}
