package thaumcraft.common.tiles.devices;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.devices.BlockMirror;
import thaumcraft.init.ModBlockEntities;

/**
 * Port of 1.12.2 TileMirror: whatever is thrown or piped in comes out of the mirror it is linked to, one item a tick.
 * As a container it is always empty and swallows what is put in.
 */
public class TileMirror extends TileMirrorBase implements Container {
    /** Ticks before a mirror that was just loaded lets anything out. */
    private static final int EJECT_DELAY = 20;
    /** An item that came out does not fall back in for this long. */
    private static final int REENTRY_DELAY = 20;
    private static final int EVENT_SPARKLE = 1;

    private final List<ItemStack> output = new ArrayList<>();
    /** For pipes. */
    public final ResourceHandler<ItemResource> itemHandler = new Handler();

    public TileMirror(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MIRROR.get(), pos, state);
    }

    @Override
    protected int fluxThreshold() {
        return 128;
    }

    @Override
    protected void serverTick() {
        this.eject();
        super.serverTick();
    }

    private Direction facing() {
        return this.getBlockState().getValue(BlockMirror.FACING);
    }

    // ------------------------------------------------------------------ in

    /** An item that touches the glass. */
    public void transport(ItemEntity item) {
        if (this.isLinkValid()) {
            this.send(item.getItem());
            item.discard();
        }
    }

    private void send(ItemStack stack) {
        TileMirror target = (TileMirror) this.target();
        target.receive(stack);
        this.instability += stack.getCount();
        this.setChanged();
        // sent to the level of the other mirror, as in 1.12: only seen when both are in the same dimension
        target.getLevel().blockEvent(this.worldPosition, this.getBlockState().getBlock(), EVENT_SPARKLE, 0);
    }

    /** Puts a stack behind the glass, to come out here. */
    public void receive(ItemStack stack) {
        this.output.add(stack.copy());
        this.setChanged();
        this.keepLoaded();
    }

    /** 1.12 left a chunk loaded once something had looked at it, so the items came out with nobody around. */
    private void keepLoaded() {
        ((ServerLevel) this.level).getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(this.worldPosition), 3);
    }

    // ------------------------------------------------------------------ out

    private void eject() {
        if (this.output.isEmpty() || this.count <= EJECT_DELAY) {
            return;
        }
        if (this.count % 100 == 0) {
            this.keepLoaded();
        }
        int i = this.level.getRandom().nextInt(this.output.size());
        this.spawn(this.output.get(i).split(1));
        if (this.output.get(i).isEmpty()) {
            this.output.remove(i);
        }
        this.instability++;
        this.setChanged();
        this.level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), EVENT_SPARKLE, 0);
    }

    private void spawn(ItemStack stack) {
        Direction face = this.facing();
        ItemEntity item = new ItemEntity(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.25, this.worldPosition.getZ() + 0.5,
                stack, face.getStepX() * 0.15F, face.getStepY() * 0.15F, face.getStepZ() * 0.15F);
        item.setPortalCooldown(REENTRY_DELAY);
        this.level.addFreshEntity(item);
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id != EVENT_SPARKLE) {
            return super.triggerEvent(id, param);
        }
        if (this.level.isClientSide()) {
            RandomSource random = this.level.getRandom();
            Direction face = this.facing();
            FXDispatcher.INSTANCE.drawWispyMotes(
                    this.worldPosition.getX() + 0.33 + random.nextFloat() * 0.33F - face.getStepX() / 2.0,
                    this.worldPosition.getY() + 0.33 + random.nextFloat() * 0.33F - face.getStepY() / 2.0,
                    this.worldPosition.getZ() + 0.33 + random.nextFloat() * 0.33F - face.getStepZ() / 2.0,
                    face.getStepX() / 50.0 + random.nextGaussian() * 0.01,
                    face.getStepY() / 50.0 + random.nextGaussian() * 0.01,
                    face.getStepZ() / 50.0 + random.nextGaussian() * 0.01,
                    Mth.nextInt(random, 10, 30), random.nextFloat() / 3.0F, 0.0F, random.nextFloat() / 2.0F, (float) (random.nextGaussian() * 0.01));
        }
        return true;
    }

    // ------------------------------------------------------------------ container

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return false;
    }

    @Override
    public ItemStack getItem(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return this.target() != null;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (this.target() != null) {
            this.send(stack);
        } else {
            this.spawn(stack.copy());
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return false;
    }

    @Override
    public void clearContent() {}

    /** The vanilla wrapper puts items in and takes them back when a transaction fails, so the mirror needs its own. */
    private class Handler extends SnapshotJournal<List<ItemStack>> implements ResourceHandler<ItemResource> {
        private List<ItemStack> inserted = List.of();

        @Override
        public int size() {
            return 1;
        }

        @Override
        public ItemResource getResource(int index) {
            return ItemResource.EMPTY;
        }

        @Override
        public long getAmountAsLong(int index) {
            return 0L;
        }

        @Override
        public long getCapacityAsLong(int index, ItemResource resource) {
            return resource.isEmpty() ? Item.ABSOLUTE_MAX_STACK_SIZE : resource.getMaxStackSize();
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return TileMirror.this.target() != null;
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            int taken = Math.min(amount, resource.getMaxStackSize());
            if (taken <= 0 || !this.isValid(index, resource)) {
                return 0;
            }
            this.updateSnapshots(transaction);
            this.inserted = new ArrayList<>(this.inserted);
            this.inserted.add(resource.toStack(taken));
            return taken;
        }

        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        protected List<ItemStack> createSnapshot() {
            return this.inserted;
        }

        @Override
        protected void revertToSnapshot(List<ItemStack> snapshot) {
            this.inserted = snapshot;
        }

        @Override
        protected void onRootCommit(List<ItemStack> originalState) {
            List<ItemStack> sent = this.inserted;
            this.inserted = List.of();
            sent.forEach(stack -> TileMirror.this.setItem(0, stack));
        }
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput.TypedOutputList<ItemStack> items = output.list("Items", ItemStack.CODEC);
        this.output.forEach(items::add);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.output.clear();
        input.listOrEmpty("Items", ItemStack.CODEC).forEach(this.output::add);
    }
}
