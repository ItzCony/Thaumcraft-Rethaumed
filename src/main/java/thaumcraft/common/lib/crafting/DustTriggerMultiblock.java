package thaumcraft.common.lib.crafting;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.crafting.IDustTrigger;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;

/**
 * Port of 1.12.2 DustTriggerMultiblock: Salis Mundus on any block of a finished structure turns it into a device.
 * shortcut: the blueprint is not rotated, which is fine for the infusion altars (the same from all four sides);
 * rotate it once a lopsided structure such as the infernal furnace is ported.
 */
public class DustTriggerMultiblock implements IDustTrigger {
    /** A block of the structure and what it becomes; null when it stays. */
    public record Part(Supplier<? extends Block> source, @Nullable Supplier<BlockState> target) {}

    private final String research;
    /** [layer from the top][x][z], null where anything goes. */
    private final @Nullable Part[][][] blueprint;

    public DustTriggerMultiblock(String research, @Nullable Part[][][] blueprint) {
        this.research = research;
        this.blueprint = blueprint;
    }

    public Part[][][] blueprint() {
        return this.blueprint;
    }

    public String research() {
        return this.research;
    }

    @FunctionalInterface
    private interface PartVisitor {
        /** Return false to stop. */
        boolean visit(BlockPos pos, Part part);
    }

    /** {@code corner} is the lowest corner of the structure (least x, y and z). */
    private boolean forEachPart(BlockPos corner, PartVisitor visitor) {
        for (int layer = 0; layer < this.blueprint.length; layer++) {
            for (int x = 0; x < this.blueprint[layer].length; x++) {
                for (int z = 0; z < this.blueprint[layer][x].length; z++) {
                    Part part = this.blueprint[layer][x][z];
                    if (part != null && !visitor.visit(corner.offset(x, this.blueprint.length - 1 - layer, z), part)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static BlockPos corner(BlockPos pos, Placement placement) {
        return pos.offset(placement.xOffset(), placement.yOffset(), placement.zOffset());
    }

    @Override
    public @Nullable Placement getValidFace(Level level, Player player, BlockPos pos, Direction face) {
        if (!ThaumcraftCapabilities.getKnowledge(player).isResearchKnown(this.research)) {
            return null;
        }
        for (int y = -this.blueprint.length; y <= 0; y++) {
            for (int x = -this.blueprint[0].length; x <= 0; x++) {
                for (int z = -this.blueprint[0][0].length; z <= 0; z++) {
                    if (this.forEachPart(pos.offset(x, y, z), (p, part) -> level.getBlockState(p).is(part.source().get()))) {
                        return new Placement(x, y, z, Direction.SOUTH);
                    }
                }
            }
        }
        return null;
    }

    @Override
    public void execute(ServerLevel level, Player player, BlockPos pos, Placement placement, Direction face) {
        this.forEachPart(corner(pos, placement), (p, part) -> {
            if (part.target() != null) {
                DustTriggerSimple.scheduleSwap(level, player, p, part.target(), () -> {});
            }
            return true;
        });
    }

    @Override
    public List<BlockPos> sparkle(Level level, Player player, BlockPos pos, Placement placement) {
        List<BlockPos> out = new ArrayList<>();
        this.forEachPart(corner(pos, placement), (p, part) -> out.add(p));
        return out;
    }
}
