package thaumcraft.common.lib.utils;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.lib.events.ServerTasks;
import thaumcraft.init.ModItems;

public final class BlockUtils {
    /** 1.12 EnumFacing.getDirectionFromEntityLiving: the side turned to whoever places the block. */
    public static Direction directionFromEntity(BlockPos pos, LivingEntity placer) {
        if (Math.abs(placer.getX() - (pos.getX() + 0.5)) < 2.0 && Math.abs(placer.getZ() - (pos.getZ() + 0.5)) < 2.0) {
            if (placer.getEyeY() - pos.getY() > 2.0) {
                return Direction.UP;
            }
            if (pos.getY() - placer.getEyeY() > 0.0) {
                return Direction.DOWN;
            }
        }
        return placer.getDirection().getOpposite();
    }

    /** Whether nothing solid is between the centres of two blocks. */
    public static boolean hasLOS(Level level, BlockPos source, BlockPos target) {
        return BlockGetter.traverseBlocks(source.getCenter(), target.getCenter(), level, (blocks, pos) -> {
            if (pos.equals(source) || pos.equals(target)) {
                return null;
            }
            return blocks.getBlockState(pos).getCollisionShape(blocks, pos).clip(source.getCenter(), target.getCenter(), pos) == null ? null : false;
        }, blocks -> true);
    }

    /** Whether the player points at a part of a block, even through the rest of it. */
    public static boolean isLookingAt(AABB part, Player player) {
        Vec3 from = player.getEyePosition();
        return part.clip(from, from.add(player.getViewVector(1.0F).scale(player.blockInteractionRange()))).isPresent();
    }

    /** Whether at least one side is open. */
    public static boolean isBlockExposed(Level level, BlockPos pos) {
        return Arrays.stream(Direction.values()).anyMatch(side -> !level.getBlockState(pos.relative(side)).isSolidRender());
    }

    /** Whether the block is still {@code source}. The connections of panes and fences were not part of the state in 1.12, so they may differ. */
    public static boolean isUnchanged(Level level, BlockPos pos, BlockState source) {
        BlockState now = level.getBlockState(pos);
        return now == source || now.is(source.getBlock())
                && Block.updateFromNeighbourShapes(now, level, pos) == Block.updateFromNeighbourShapes(source, level, pos);
    }

    public static boolean isWoodLog(BlockState state) {
        return state.is(BlockTags.LOGS);
    }

    public static boolean isOreBlock(BlockState state) {
        return state.is(Tags.Blocks.ORES);
    }

    /**
     * Breaks a block the way a player does with what is in the main hand, which does not wear from it.
     *
     * @param skipEvent no one gets to prevent it
     */
    public static boolean harvestBlock(ServerPlayer player, BlockPos pos, boolean skipEvent) {
        return harvestBlock(player, pos, false, false, 0, skipEvent);
    }

    /**
     * As above, but better than with the tool in hand.
     *
     * @param alwaysDrop even what that tool cannot harvest
     */
    public static boolean harvestBlock(ServerPlayer player, BlockPos pos, boolean alwaysDrop, boolean silk, int fortune, boolean skipEvent) {
        ServerLevel level = player.level();
        BlockState state = level.getBlockState(pos);
        if (!skipEvent && CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, state).isCanceled()) {
            return false;
        }
        if (state.getBlock() instanceof GameMasterBlock && !player.canUseGameMasterBlocks()) {
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
            return false;
        }
        BlockEntity tile = level.getBlockEntity(pos);
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        ItemStack tool = player.getMainHandItem().copy();
        boolean harvest = !player.isCreative() && (alwaysDrop || state.canHarvestBlock(level, pos, player));
        state = state.getBlock().playerWillDestroy(level, pos, state, player);
        if (!state.onDestroyedByPlayer(level, pos, player, tool, harvest, level.getFluidState(pos))) {
            return false;
        }
        state.getBlock().destroy(level, pos, state);
        if (harvest) {
            state.getBlock().playerDestroy(level, player, pos, state, tile, enchantedTool(level, tool, alwaysDrop, silk, fortune));
        }
        return true;
    }

    /** The tool with at least these enchantments, or something in its place that has them. */
    public static ItemStack enchantedTool(ServerLevel level, ItemStack tool, boolean replace, boolean silk, int fortune) {
        HolderLookup<Enchantment> enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Holder<Enchantment> fortunate = enchantments.getOrThrow(Enchantments.FORTUNE);
        if (!silk && fortune <= tool.getEnchantmentLevel(fortunate)) {
            return tool;
        }
        ItemEnchantments.Mutable better = new ItemEnchantments.Mutable(tool.getEnchantments());
        better.upgrade(fortunate, fortune);
        if (silk) {
            better.upgrade(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
        }
        ItemStack enchanted = replace || tool.isEmpty() ? new ItemStack(ModItems.ENCHANTED_PLACEHOLDER.get()) : tool;
        enchanted.set(DataComponents.ENCHANTMENTS, better.toImmutable());
        return enchanted;
    }

    /**
     * Breaks the end of the vein or trunk that is furthest from {@code pos}. The leaves around it are soon to follow,
     * but for those of the last log.
     */
    public static boolean breakFurthestBlock(ServerPlayer player, BlockPos pos, BlockState state) {
        ServerLevel level = player.level();
        BlockPos furthest = findFurthest(level, pos, state.getBlock(), isWoodLog(state) ? 2 : 1);
        boolean worked = harvestBlock(player, furthest, true);
        if (worked && isWoodLog(level.getBlockState(pos))) {
            for (BlockPos near : BlockPos.betweenClosed(furthest.offset(-3, -3, -3), furthest.offset(3, 3, 3))) {
                BlockPos at = near.immutable();
                Block block = level.getBlockState(at).getBlock();
                if (block instanceof LeavesBlock) {
                    ServerTasks.schedule(level, 50 + level.getRandom().nextInt(75), () -> {
                        BlockState now = level.getBlockState(at);
                        if (now.is(block) && now.isRandomlyTicking()) {
                            now.randomTick(level, at, level.getRandom());
                        }
                    });
                }
            }
        }
        return worked;
    }

    /** Goes from block to block as long as the next one is further away; not always the very furthest. */
    private static BlockPos findFurthest(Level level, BlockPos start, Block block, int reach) {
        BlockPos last = start;
        BlockPos next = start;
        while (next != null) {
            last = next;
            next = findFurther(level, start, last, block, reach);
        }
        return last;
    }

    private static @Nullable BlockPos findFurther(Level level, BlockPos start, BlockPos last, Block block, int reach) {
        for (int x = -reach; x <= reach; x++) {
            for (int y = reach; y >= -reach; y--) {
                for (int z = -reach; z <= reach; z++) {
                    BlockPos pos = last.offset(x, y, z);
                    if (Math.abs(pos.getX() - start.getX()) > 24 || Math.abs(pos.getY() - start.getY()) > 48 || Math.abs(pos.getZ() - start.getZ()) > 24) {
                        return null;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (state.is(block) && state.getDestroySpeed(level, pos) >= 0.0F && pos.distSqr(start) > last.distSqr(start)) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }

    private BlockUtils() {}
}
