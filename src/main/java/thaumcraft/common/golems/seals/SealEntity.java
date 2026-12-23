package thaumcraft.common.golems.seals;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.seals.ISeal;
import thaumcraft.api.golems.seals.ISealConfigArea;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealConfigToggles.SealToggle;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.common.golems.tasks.TaskHandler;
import thaumcraft.common.lib.network.SealPayload;

/** Port of 1.12.2 SealEntity. */
public class SealEntity implements ISealEntity {
    private final SealPos sealPos;
    private final ISeal seal;
    private byte priority;
    private byte color;
    private boolean locked;
    private boolean redstone;
    private String owner = "";
    private boolean stopped;
    private BlockPos area = new BlockPos(1, 1, 1);

    public SealEntity(SealPos sealPos, ISeal seal) {
        this.sealPos = sealPos;
        this.seal = seal;
        if (seal instanceof ISealConfigArea) {
            Direction face = sealPos.face();
            this.area = new BlockPos(face.getStepX() == 0 ? 3 : 1, face.getStepY() == 0 ? 3 : 1, face.getStepZ() == 0 ? 3 : 1);
        }
    }

    @Override
    public void tickSealEntity(ServerLevel level) {
        if (this.isStoppedByRedstone(level)) {
            if (!this.stopped) {
                suspendTasks(level, this.sealPos);
            }
            this.stopped = true;
            return;
        }
        this.stopped = false;
        this.seal.tickSeal(level, this);
    }

    static void suspendTasks(ServerLevel level, SealPos pos) {
        for (Task task : TaskHandler.getTasks(level).values()) {
            if (pos.equals(task.getSealPos())) {
                task.setSuspended(true);
            }
        }
    }

    @Override
    public boolean isStoppedByRedstone(Level level) {
        return this.redstone && (level.hasNeighborSignal(this.sealPos.pos()) || level.hasNeighborSignal(this.sealPos.pos().relative(this.sealPos.face())));
    }

    @Override
    public ISeal getSeal() {
        return this.seal;
    }

    @Override
    public SealPos getSealPos() {
        return this.sealPos;
    }

    @Override
    public byte getPriority() {
        return this.priority;
    }

    @Override
    public void setPriority(byte priority) {
        this.priority = priority;
    }

    @Override
    public byte getColor() {
        return this.color;
    }

    @Override
    public void setColor(byte color) {
        this.color = color;
    }

    @Override
    public String getOwner() {
        return this.owner;
    }

    @Override
    public void setOwner(String owner) {
        this.owner = owner;
    }

    @Override
    public boolean isLocked() {
        return this.locked;
    }

    @Override
    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    @Override
    public boolean isRedstoneSensitive() {
        return this.redstone;
    }

    @Override
    public void setRedstoneSensitive(boolean redstone) {
        this.redstone = redstone;
    }

    @Override
    public BlockPos getArea() {
        return this.area;
    }

    @Override
    public void setArea(BlockPos area) {
        this.area = area;
    }

    // ------------------------------------------------------------ saving

    /** @return null for a seal of a mod that is gone */
    public static @Nullable SealEntity create(ValueInput input) {
        ISeal seal = SealHandler.createSeal(input.getStringOr("type", ""));
        BlockPos pos = input.read("pos", BlockPos.CODEC).orElse(null);
        if (seal == null || pos == null) {
            return null;
        }
        SealEntity entity = new SealEntity(new SealPos(pos, Direction.from3DDataValue(input.getByteOr("face", (byte) 0))), seal);
        entity.read(input);
        return entity;
    }

    /** The settings; which seal it is and where does not change. */
    public void read(ValueInput input) {
        this.priority = input.getByteOr("priority", (byte) 0);
        this.color = input.getByteOr("color", (byte) 0);
        this.locked = input.getBooleanOr("locked", false);
        this.redstone = input.getBooleanOr("redstone", false);
        this.owner = input.getStringOr("owner", "");
        this.seal.readCustomNBT(input);
        if (this.seal instanceof ISealConfigArea) {
            this.area = input.read("area", BlockPos.CODEC).orElse(this.area);
        }
        if (this.seal instanceof ISealConfigToggles config) {
            for (SealToggle toggle : config.getToggles()) {
                toggle.value = input.getBooleanOr(toggle.key, toggle.value);
            }
        }
    }

    public void write(ValueOutput output) {
        output.store("pos", BlockPos.CODEC, this.sealPos.pos());
        output.putByte("face", (byte) this.sealPos.face().get3DDataValue());
        output.putString("type", this.seal.getKey());
        output.putByte("priority", this.priority);
        output.putByte("color", this.color);
        output.putBoolean("locked", this.locked);
        output.putBoolean("redstone", this.redstone);
        output.putString("owner", this.owner);
        this.seal.writeCustomNBT(output);
        if (this.seal instanceof ISealConfigArea) {
            output.store("area", BlockPos.CODEC, this.area);
        }
        if (this.seal instanceof ISealConfigToggles config) {
            for (SealToggle toggle : config.getToggles()) {
                output.putBoolean(toggle.key, toggle.value);
            }
        }
    }

    public SealPayload payload(HolderLookup.Provider registries) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        this.write(output);
        CompoundTag tag = output.buildResult();
        return new SealPayload(this.sealPos, Optional.of(tag));
    }

    /** Everyone in the dimension is told, as in 1.12. */
    @Override
    public void syncToClient(ServerLevel level) {
        PacketDistributor.sendToPlayersInDimension(level, this.payload(level.registryAccess()));
    }
}
