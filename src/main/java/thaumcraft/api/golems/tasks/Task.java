package thaumcraft.api.golems.tasks;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.GolemHelper;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.ProvisionRequest;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.SealPos;

/** Port of 1.12.2 Task: something at a block (type 0) or an entity (type 1) for a golem to do. */
public class Task {
    /** 1.12 made the ids from the clock and the place. */
    private static final AtomicInteger IDS = new AtomicInteger();

    private final int id = IDS.incrementAndGet();
    private final byte type;
    private final @Nullable SealPos sealPos;
    private final @Nullable BlockPos pos;
    private final @Nullable Entity entity;
    private @Nullable UUID golemUUID;
    private boolean reserved;
    private boolean suspended;
    private boolean completed;
    private int data;
    private @Nullable ProvisionRequest linkedProvision;
    /** In seconds. */
    private short lifespan = 300;
    private byte priority;

    public Task(@Nullable SealPos sealPos, BlockPos pos) {
        this.type = 0;
        this.sealPos = sealPos;
        this.pos = pos;
        this.entity = null;
    }

    public Task(@Nullable SealPos sealPos, Entity entity) {
        this.type = 1;
        this.sealPos = sealPos;
        this.pos = null;
        this.entity = entity;
    }

    public byte getPriority() {
        return this.priority;
    }

    public void setPriority(byte priority) {
        this.priority = priority;
    }

    public boolean isCompleted() {
        return this.completed;
    }

    public void setCompletion(boolean fulfilled) {
        this.completed = fulfilled;
        this.lifespan++;
    }

    public @Nullable UUID getGolemUUID() {
        return this.golemUUID;
    }

    /** Only that golem may take it. */
    public void setGolemUUID(@Nullable UUID golemUUID) {
        this.golemUUID = golemUUID;
    }

    public BlockPos getPos() {
        return this.entity != null ? BlockPos.containing(this.entity.getX(), this.entity.getY() + 0.5, this.entity.getZ()) : this.pos;
    }

    public byte getType() {
        return this.type;
    }

    public @Nullable Entity getEntity() {
        return this.entity;
    }

    public int getId() {
        return this.id;
    }

    /** Whether a golem has taken it. */
    public boolean isReserved() {
        return this.reserved;
    }

    public void setReserved(boolean reserved) {
        this.reserved = reserved;
        this.lifespan += 120;
    }

    public boolean isSuspended() {
        return this.suspended;
    }

    public void setSuspended(boolean suspended) {
        this.linkedProvision = null;
        this.suspended = suspended;
    }

    public @Nullable SealPos getSealPos() {
        return this.sealPos;
    }

    public short getLifespan() {
        return this.lifespan;
    }

    public void setLifespan(short lifespan) {
        this.lifespan = lifespan;
    }

    public boolean canGolemPerformTask(IGolemAPI golem) {
        ISealEntity seal = GolemHelper.getSealEntity(golem.getGolemWorld(), this.sealPos);
        if (seal == null) {
            return true;
        }
        boolean otherColor = golem.getGolemColor() > 0 && seal.getColor() > 0 && golem.getGolemColor() != seal.getColor();
        return !otherColor && seal.getSeal().canGolemPerformTask(golem, this);
    }

    /** For the seal to use as it likes. */
    public int getData() {
        return this.data;
    }

    public void setData(int data) {
        this.data = data;
    }

    public @Nullable ProvisionRequest getLinkedProvision() {
        return this.linkedProvision;
    }

    public void setLinkedProvision(@Nullable ProvisionRequest linkedProvision) {
        this.linkedProvision = linkedProvision;
    }
}
