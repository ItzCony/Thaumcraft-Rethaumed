package thaumcraft.common.items.casters.foci;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.FocusMedium;
import thaumcraft.api.casters.ICaster;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.api.items.IArchitect;
import thaumcraft.common.items.casters.CasterManager;
import thaumcraft.common.lib.utils.BlockUtils;

/** Port of 1.12.2 FocusMediumPlan: many blocks at once, in an area that is set at the gauntlet. */
public class FocusMediumPlan extends FocusMedium implements IArchitect {
    private static final double RANGE = 16.0;

    @Override
    public String getResearch() {
        return "FOCUSPLAN";
    }

    @Override
    public String getKey() {
        return "thaumcraft.PLAN";
    }

    @Override
    public int getComplexity() {
        return 4;
    }

    @Override
    public Aspect getAspect() {
        return Aspect.CRAFT;
    }

    @Override
    public boolean isExclusive() {
        return true;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {new NodeSetting("method", "focus.plan.method",
                new NodeSetting.NodeSettingIntList(new int[] {0, 1}, new String[] {"focus.plan.full", "focus.plan.surface"}))};
    }

    private boolean isFull() {
        return this.getSettingValue("method") == 0;
    }

    private static @Nullable BlockHitResult hit(Level level, Vec3 from, Vec3 direction) {
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(direction.normalize().scale(RANGE)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? null : hit;
    }

    /** The nearest first. */
    @Override
    public HitResult[] supplyTargets() {
        if (this.getParent() == null || !(this.getPackage().getCaster() instanceof Player player)) {
            return new HitResult[0];
        }
        ItemStack caster = player.getMainHandItem().getItem() instanceof ICaster ? player.getMainHandItem()
                : player.getOffhandItem().getItem() instanceof ICaster ? player.getOffhandItem() : ItemStack.EMPTY;
        Level level = this.getPackage().world;
        List<HitResult> targets = new ArrayList<>();
        for (Trajectory trajectory : this.getParent().supplyTrajectories()) {
            BlockHitResult hit = hit(level, trajectory.source(), trajectory.direction());
            if (hit != null) {
                this.getArchitectBlocks(caster, level, hit.getBlockPos(), hit.getDirection(), player).stream()
                        .sorted(Comparator.comparingDouble(hit.getBlockPos()::distSqr))
                        .forEach(pos -> targets.add(new BlockHitResult(Vec3.atCenterOf(pos), hit.getDirection(), pos, false)));
            }
        }
        return targets.toArray(HitResult[]::new);
    }

    // ------------------------------------------------------------------ the area

    @Override
    public @Nullable HitResult getArchitectMOP(ItemStack stack, Level level, Player player) {
        return hit(level, player.getEyePosition(), player.getLookAngle());
    }

    @Override
    public boolean useBlockHighlight(ItemStack stack) {
        return false;
    }

    @Override
    public boolean showAxis(ItemStack stack, Level level, Player player, Direction side, Direction.Axis axis) {
        int dim = CasterManager.getArea(stack).dim();
        if (this.isFull()) {
            return dim == 0 || dim == switch (axis) {
                case X -> 1;
                case Z -> 2;
                case Y -> 3;
            };
        }
        Direction.Axis first = side.getAxis() == Direction.Axis.Y ? Direction.Axis.X : Direction.Axis.Y;
        Direction.Axis second = side.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
        return axis == first && (dim == 0 || dim == 1) || axis == second && (dim == 0 || dim == 2);
    }

    @Override
    public List<BlockPos> getArchitectBlocks(ItemStack stack, Level level, BlockPos pos, Direction side, Player player) {
        List<BlockPos> out = new ArrayList<>();
        if (stack.isEmpty()) {
            return out;
        }
        CasterManager.Area area = CasterManager.getArea(stack);
        if (this.isFull()) {
            // from the side that was hit inwards
            BlockPos middle = pos.offset(-area.x() * side.getStepX(), -area.y() * side.getStepY(), -area.z() * side.getStepZ());
            for (BlockPos at : BlockPos.betweenClosed(middle.offset(-area.x(), -area.y(), -area.z()), middle.offset(area.x(), area.y(), area.z()))) {
                if (!level.getBlockState(at).isAir()) {
                    out.add(at.immutable());
                }
            }
        } else {
            this.surface(level, pos, level.getBlockState(pos), pos, side, area, new HashSet<>(), out);
        }
        return out;
    }

    /** All of the same block that hang together on that side and are open to the air. */
    private void surface(Level level, BlockPos from, BlockState state, BlockPos pos, Direction side, CasterManager.Area area,
            Set<BlockPos> checked, List<BlockPos> out) {
        if (!checked.add(pos)) {
            return;
        }
        int x = Math.abs(pos.getX() - from.getX());
        int y = Math.abs(pos.getY() - from.getY());
        int z = Math.abs(pos.getZ() - from.getZ());
        // on the walls the sizes go by the axes that the gauntlet shows, not by those of the world
        boolean inside = switch (side.getAxis()) {
            case Y -> x <= area.x() && z <= area.z();
            case Z -> x <= area.z() && y <= area.x();
            case X -> y <= area.x() && z <= area.z();
        };
        if (!inside || state.isAir() || level.getBlockState(pos) != state || !BlockUtils.isBlockExposed(level, pos)) {
            return;
        }
        out.add(pos);
        Arrays.stream(Direction.values()).filter(way -> way.getAxis() != side.getAxis())
                .forEach(way -> this.surface(level, from, state, pos.relative(way), side, area, checked, out));
    }
}
