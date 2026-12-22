package thaumcraft.common.blocks.world.taint;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;

/**
 * Port of 1.12.2 BlockTaintFibre: a thin layer on everything solid around it that is not taint. In one block of seven something also
 * grows on it: 1 a low and 2 a tall tuft, 3 a glowing cap with flux in it, 4 a tuft that hangs down.
 */
public class BlockTaintFibre extends Block implements ITaintBlock {
    public static final IntegerProperty GROWTH = IntegerProperty.create("growth", 0, 4);
    /** By the ordinals of the directions. */
    private static final AABB[] SHEETS = {
        new AABB(0.0, 0.0, 0.0, 1.0, 0.05F, 1.0), new AABB(0.0, 0.95F, 0.0, 1.0, 1.0, 1.0),
        new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 0.05F), new AABB(0.0, 0.0, 0.95F, 1.0, 1.0, 1.0),
        new AABB(0.0, 0.0, 0.0, 0.05F, 1.0, 1.0), new AABB(0.95F, 0.0, 0.0, 1.0, 1.0, 1.0)
    };
    private static final AABB[] GROWTHS = {
        null, new AABB(0.1F, 0.0, 0.1F, 0.9F, 0.4F, 0.9F), new AABB(0.2F, 0.0, 0.2F, 0.8F, 1.0, 0.8F),
        new AABB(0.25, 0.0, 0.25, 0.75, 0.3125, 0.75), new AABB(0.1F, 0.3F, 0.1F, 0.9F, 1.0, 0.9F)
    };
    private final Function<BlockState, VoxelShape> shapes;
    private final Function<BlockState, VoxelShape> collisions;

    public BlockTaintFibre(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(GROWTH, 0);
        for (Direction side : Direction.values()) {
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), false);
        }
        this.registerDefaultState(state);
        this.shapes = this.getShapeForEachState(s -> join(parts(s, true)));
        this.collisions = this.getShapeForEachState(s -> join(parts(s, false)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PipeBlock.PROPERTY_BY_DIRECTION.values().toArray(new net.minecraft.world.level.block.state.properties.Property[0])).add(GROWTH);
    }

    private static List<AABB> parts(BlockState state, boolean growth) {
        List<AABB> parts = new ArrayList<>();
        for (Direction side : Direction.values()) {
            if (state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side))) {
                parts.add(SHEETS[side.ordinal()]);
            }
        }
        if (growth && state.getValue(GROWTH) > 0) {
            parts.add(GROWTHS[state.getValue(GROWTH)]);
        }
        return parts;
    }

    private static VoxelShape join(List<AABB> parts) {
        VoxelShape shape = Shapes.empty();
        for (AABB part : parts) {
            shape = Shapes.or(shape, Shapes.create(part));
        }
        return shape;
    }

    /** 1.12 getActualState: what the fibres of a block hold on to. */
    public static BlockState stateAt(LevelReader level, BlockPos pos) {
        BlockState state = ModBlocks.TAINT_FIBRE.get().defaultBlockState();
        for (Direction side : Direction.values()) {
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), holdsOn(level, pos, side));
        }
        int roll = new Random(pos.asLong()).nextInt(50);
        int growth = 0;
        if (holdsOn(level, pos, Direction.DOWN)) {
            growth = roll < 4 ? 1 : roll < 6 ? 2 : roll == 6 ? 3 : 0;
        }
        if (holdsOn(level, pos, Direction.UP) && roll > 47) {
            growth = 4;
        }
        return state.setValue(GROWTH, growth);
    }

    private static boolean holdsOn(LevelReader level, BlockPos pos, Direction side) {
        BlockState next = level.getBlockState(pos.relative(side));
        return !next.is(ModBlocks.TAINT_FIBRE) && !next.is(ModBlocks.TAINT_FEATURE) && TaintHelper.isSolid(level, pos, side);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return stateAt(context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
            BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return stateAt(level, pos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes.apply(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.collisions.apply(state);
    }

    /** 1.12 getSelectedBoundingBox: the growth if there is one, else the layer that is looked at. */
    public static AABB pointedAt(BlockState state, BlockPos pos, Player player) {
        if (state.getValue(GROWTH) > 0) {
            return GROWTHS[state.getValue(GROWTH)];
        }
        Vec3 from = player.getEyePosition().subtract(Vec3.atLowerCornerOf(pos));
        Vec3 to = from.add(player.getLookAngle().scale(player.blockInteractionRange()));
        AABB nearest = null;
        double least = Double.MAX_VALUE;
        for (AABB part : parts(state, false)) {
            double distance = part.contains(from) ? 0.0 : part.clip(from, to).map(from::distanceToSqr).orElse(Double.MAX_VALUE);
            if (nearest == null || distance < least) {
                nearest = part;
                least = distance;
            }
        }
        return nearest == null ? new AABB(BlockPos.ZERO) : nearest;
    }

    @Override
    public void die(Level level, BlockPos pos, BlockState state) {
        level.removeBlock(pos, false);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (this.isLoose(level, pos) || !TaintHelper.isNearTaintSeed(level, pos)) {
            this.die(level, pos, state);
        } else {
            TaintHelper.spreadFibres(level, pos);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {
        if (!level.isClientSide() && this.isLoose(level, pos)) {
            level.removeBlock(pos, false);
        }
    }

    private boolean isLoose(Level level, BlockPos pos) {
        return stateAt(level, pos).getValue(GROWTH) == 0 && isOnlyAdjacentToTaint(level, pos);
    }

    /** Whether nothing solid but taint is around a block. */
    public static boolean isOnlyAdjacentToTaint(LevelReader level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            if (!TaintHelper.isTaint(level.getBlockState(pos.relative(side))) && TaintHelper.isSolid(level, pos, side)) {
                return false;
            }
        }
        return true;
    }

    /** Whether more sides of a block touch taint than are open. */
    public static boolean isHemmedByTaint(LevelReader level, BlockPos pos) {
        int count = 0;
        for (Direction side : Direction.values()) {
            BlockState next = level.getBlockState(pos.relative(side));
            if (TaintHelper.isTaint(next)) {
                count++;
            } else if (next.isAir() || !next.liquid() && !TaintHelper.isSolid(level, pos, side)) {
                count--;
            }
        }
        return count > 0;
    }

    /** The cap holds a crystal of flux; if that is not found, the flux gets out. */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        if (state.getValue(GROWTH) == 3) {
            int fortune = EnchantmentHelper.getItemEnchantmentLevel(
                    level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), tool);
            if (level.getRandom().nextInt(5) <= fortune) {
                Block.popResource(level, pos, ModItems.CRYSTAL_ESSENCE.get().makeStack(Aspect.FLUX));
            } else {
                AuraHelper.polluteAura(level, pos, 1.0F, true);
            }
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        TaintHelper.walkOn(level, entity, 750);
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int event, int value) {
        return TaintHelper.growSound(level, pos, event);
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 3;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 3;
    }
}
