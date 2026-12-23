package thaumcraft.api.golems;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;

/** Port of 1.12.2 ProvisionRequest: a stack that golems should bring from a provider seal to a seal, an entity or a block. */
public class ProvisionRequest {
    private static final long SEAL_TIME = 10000L;
    private static final long ORDER_TIME = 120000L;

    private final @Nullable ISealEntity seal;
    private final @Nullable Entity entity;
    private final @Nullable BlockPos pos;
    private final @Nullable Direction side;
    private final ItemStack stack;
    private final boolean anyDamage;
    private final int id;
    private int ui;
    private @Nullable Task linkedTask;
    private boolean invalid;
    private long timeout = System.currentTimeMillis() + SEAL_TIME;

    private ProvisionRequest(@Nullable ISealEntity seal, @Nullable Entity entity, @Nullable BlockPos pos, @Nullable Direction side, ItemStack stack,
            boolean anyDamage, Object target) {
        this.seal = seal;
        this.entity = entity;
        this.pos = pos;
        this.side = side;
        this.stack = stack.copy();
        this.anyDamage = anyDamage;
        this.id = Objects.hash(target, side, stack.getCount(), ItemStack.hashItemAndComponents(stack), anyDamage);
    }

    /** @param anyDamage whether an item of another damage will do, 1.12 asked for the damage 32767 */
    ProvisionRequest(ISealEntity seal, ItemStack stack, boolean anyDamage) {
        this(seal, null, null, null, stack, anyDamage, seal.getSealPos());
    }

    ProvisionRequest(BlockPos pos, Direction side, ItemStack stack) {
        this(null, null, pos, side, stack, false, pos);
    }

    ProvisionRequest(Entity entity, ItemStack stack) {
        this(null, entity, null, null, stack, false, entity.getId());
    }

    public long getTimeout() {
        return this.timeout;
    }

    public int getId() {
        return this.id;
    }

    public int getUI() {
        return this.ui;
    }

    /** @param ui not 0 for what a player asks for: each order counts, and nobody will ask again when it is forgotten */
    public void setUI(int ui) {
        this.ui = ui;
        if (ui != 0) {
            this.timeout = System.currentTimeMillis() + ORDER_TIME;
        }
    }

    public @Nullable ISealEntity getSeal() {
        return this.seal;
    }

    public @Nullable Entity getEntity() {
        return this.entity;
    }

    public ItemStack getStack() {
        return this.stack;
    }

    public boolean isAnyDamage() {
        return this.anyDamage;
    }

    public @Nullable BlockPos getPos() {
        return this.pos;
    }

    public @Nullable Direction getSide() {
        return this.side;
    }

    public @Nullable Task getLinkedTask() {
        return this.linkedTask;
    }

    public void setLinkedTask(@Nullable Task linkedTask) {
        this.linkedTask = linkedTask;
        if (linkedTask != null || this.ui == 0) {
            this.timeout = System.currentTimeMillis() + (linkedTask != null ? ORDER_TIME : SEAL_TIME);
        }
    }

    /** Whether no golem is to bring it, or none any more. */
    public boolean isOpen() {
        return this.linkedTask == null || this.linkedTask.isSuspended();
    }

    public boolean isInvalid() {
        return this.invalid;
    }

    public void setInvalid(boolean invalid) {
        this.invalid = invalid;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ProvisionRequest request && this.id == request.id && this.ui == request.ui;
    }

    @Override
    public int hashCode() {
        return this.id;
    }
}
