package thaumcraft.common.lib.crafting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.crafting.IDustTrigger;
import thaumcraft.common.blocks.misc.BlockPlaceholder;

/** Port of 1.12.2 DustTriggerMultiblock: Salis Mundus on any block of a finished structure turns it into a device. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public class DustTriggerMultiblock implements IDustTrigger {
    /** The order in which 1.12 tried the sides (EnumFacing.HORIZONTALS). */
    private static final Direction[] SIDES = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};
    /** Blocks that wait for the sparkles to land; nobody may break them till then (1.12 ToolEvents.blockedBlocks). */
    private static final Set<GlobalPos> BLOCKED = ConcurrentHashMap.newKeySet();

    /**
     * A block of the structure and what it becomes; null when it stays.
     *
     * @param shown      how the Thaumonomicon draws it
     */
    public record Part(Predicate<BlockState> source, Supplier<BlockState> shown, @Nullable Supplier<BlockState> target, Facing facing) {
        public Part(Supplier<? extends Block> source, @Nullable Supplier<BlockState> target, Facing facing) {
            this(state -> state.is(source.get()), () -> source.get().defaultBlockState(), target, facing);
        }

        public Part(Supplier<? extends Block> source, @Nullable Supplier<BlockState> target) {
            this(source, target, Facing.KEPT);
        }
    }

    /** Where the result looks: as it is given, along or against the direction the structure was found in, or to the clicked side or the player. */
    public enum Facing {
        KEPT, ALONG, AGAINST, PLAYER
    }

    private final String research;
    /** [layer from the top][x][z] as it stands when it faces east, null where anything goes. */
    private final @Nullable Part[][][] blueprint;

    public DustTriggerMultiblock(String research, @Nullable Part[][][] blueprint) {
        this.research = research;
        this.blueprint = blueprint;
    }

    public Part[][][] blueprint() {
        return this.blueprint;
    }

    /** What to build it of, as the Thaumonomicon lists it. */
    public List<ItemStack> ingredients() {
        Map<Block, Integer> count = new LinkedHashMap<>();
        this.parts().forEach(part -> count.merge(part.shown().get().getBlock(), 1, Integer::sum));
        return count.entrySet().stream()
                .map(e -> new ItemStack(e.getKey() == Blocks.LAVA ? Items.LAVA_BUCKET : e.getKey(), e.getValue())).toList();
    }

    /** The device it becomes, for an altar one of its pillars. The lowest one, as a Thaumatorium has two halves. */
    public ItemStack result() {
        return this.parts().map(Part::target).filter(Objects::nonNull).map(target -> target.get().getBlock())
                .filter(block -> !(block instanceof BlockPlaceholder)).map(ItemStack::new).filter(stack -> !stack.isEmpty())
                .reduce((above, below) -> below).orElse(ItemStack.EMPTY);
    }

    /** From the top down. */
    private Stream<Part> parts() {
        return Arrays.stream(this.blueprint).flatMap(Arrays::stream).flatMap(Arrays::stream).filter(Objects::nonNull);
    }

    public String research() {
        return this.research;
    }

    /** 1.12 Matrix.Rotate90DegRight. */
    private static @Nullable Part[][] rotate(@Nullable Part[][] layer, int times) {
        for (int a = 0; a < times; a++) {
            Part[][] turned = new Part[layer[0].length][layer.length];
            for (int i = 0; i < layer.length; i++) {
                for (int j = 0; j < layer[0].length; j++) {
                    turned[j][layer.length - i - 1] = layer[i][j];
                }
            }
            layer = turned;
        }
        return layer;
    }

    @FunctionalInterface
    private interface PartVisitor {
        /** Return false to stop. */
        boolean visit(BlockPos pos, Part part);
    }

    /** {@code corner} is the lowest corner of the structure (least x, y and z). */
    private boolean forEachPart(BlockPos corner, Direction facing, PartVisitor visitor) {
        for (int y = 0; y < this.blueprint.length; y++) {
            Part[][] layer = rotate(this.blueprint[y], 3 - facing.get2DDataValue());
            for (int x = 0; x < layer.length; x++) {
                for (int z = 0; z < layer[x].length; z++) {
                    if (layer[x][z] != null && !visitor.visit(corner.offset(x, this.blueprint.length - 1 - y, z), layer[x][z])) {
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
                    for (Direction side : SIDES) {
                        if (this.forEachPart(pos.offset(x, y, z), side, (p, part) -> part.source().test(level.getBlockState(p)))) {
                            return new Placement(x, y, z, side);
                        }
                    }
                }
            }
        }
        return null;
    }

    @Override
    public void execute(ServerLevel level, Player player, BlockPos pos, Placement placement, Direction face) {
        this.forEachPart(corner(pos, placement), placement.facing(), (p, part) -> {
            if (part.target() != null) {
                GlobalPos at = GlobalPos.of(level.dimension(), p);
                BLOCKED.add(at);
                Direction facing = switch (part.facing()) {
                    case KEPT -> null;
                    case ALONG -> placement.facing();
                    case AGAINST -> placement.facing().getOpposite();
                    case PLAYER -> face.getAxis().isHorizontal() ? face : player.getDirection().getOpposite();
                };
                Supplier<BlockState> target = facing == null ? part.target()
                        : () -> part.target().get().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
                DustTriggerSimple.scheduleSwap(level, player, p, target, false, () -> {}, () -> BLOCKED.remove(at));
            }
            return true;
        });
    }

    @Override
    public List<BlockPos> sparkle(Level level, Player player, BlockPos pos, Placement placement) {
        List<BlockPos> out = new ArrayList<>();
        this.forEachPart(corner(pos, placement), placement.facing(), (p, part) -> {
            for (Direction side : Direction.values()) {
                if (!level.getBlockState(p.relative(side)).isSolidRender()) {
                    out.add(p);
                    break;
                }
            }
            return true;
        });
        return out;
    }

    @SubscribeEvent
    static void onBreak(BreakBlockEvent event) {
        if (event.getLevel() instanceof Level level && BLOCKED.contains(GlobalPos.of(level.dimension(), event.getPos()))) {
            event.setCanceled(true);
            event.setNotifyClient(true);
        }
    }
}
