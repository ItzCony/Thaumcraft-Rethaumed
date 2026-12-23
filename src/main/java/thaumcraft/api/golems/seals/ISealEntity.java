package thaumcraft.api.golems.seals;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Port of 1.12.2 ISealEntity: a seal that was placed somewhere, with its settings. */
public interface ISealEntity {
    void tickSealEntity(ServerLevel level);

    ISeal getSeal();

    SealPos getSealPos();

    byte getPriority();

    void setPriority(byte priority);

    /** 0 for golems of any colour, otherwise one more than the id of the dye. */
    byte getColor();

    void setColor(byte color);

    /** The UUID of who placed it. */
    String getOwner();

    void setOwner(String owner);

    /** Whether it is only for golems of its owner. */
    boolean isLocked();

    void setLocked(boolean locked);

    boolean isRedstoneSensitive();

    void setRedstoneSensitive(boolean redstone);

    boolean isStoppedByRedstone(Level level);

    /** Blocks along each axis: across the side of the seal it is that far to both ways, so 3 are 5 blocks. */
    BlockPos getArea();

    void setArea(BlockPos area);

    void syncToClient(ServerLevel level);
}
