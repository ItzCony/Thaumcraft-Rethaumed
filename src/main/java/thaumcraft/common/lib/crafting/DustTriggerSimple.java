package thaumcraft.common.lib.crafting;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.crafting.IDustTrigger;
import thaumcraft.common.entities.EntitySpecialItem;
import thaumcraft.common.lib.events.ServerTasks;
import thaumcraft.common.lib.network.fx.BlockBamfPayload;

/**
 * Port of 1.12.2 DustTriggerSimple / DustTriggerOre: Salis Mundus turns a block from {@code targets} into
 * {@code result}. As in 1.12 the swap happens 50 ticks later (once the sparkles have landed) and only if the block
 * is still the same and the player may still edit it.
 */
public class DustTriggerSimple implements IDustTrigger {
    private static final int SWAP_DELAY = 50;

    private final String research;
    private final TagKey<Block> targets;
    /** A block, or an item that drops where the block was. */
    private final Supplier<? extends ItemLike> result;

    public DustTriggerSimple(String research, TagKey<Block> targets, Supplier<? extends ItemLike> result) {
        this.research = research;
        this.targets = targets;
        this.result = result;
    }

    public String research() {
        return this.research;
    }

    @Override
    public @Nullable Placement getValidFace(Level level, Player player, BlockPos pos, Direction face) {
        return level.getBlockState(pos).is(this.targets) && ThaumcraftCapabilities.getKnowledge(player).isResearchKnown(this.research) ? new Placement(0, 0, 0, null) : null;
    }

    @Override
    public void execute(ServerLevel level, Player player, BlockPos pos, Placement placement, Direction face) {
        ItemStack made = new ItemStack(this.result.get());
        EventHooks.firePlayerCraftingEvent(player, made, new SimpleContainer(0));
        if (this.result.get() instanceof Block block) {
            scheduleSwap(level, player, pos, block::defaultBlockState, true, () -> {}, () -> {});
        } else {
            scheduleSwap(level, player, pos, Blocks.AIR::defaultBlockState, true, () -> {
                EntitySpecialItem item = new EntitySpecialItem(level, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, made);
                item.setDeltaMovement(Vec3.ZERO);
                level.addFreshEntity(item);
            }, () -> {});
        }
    }

    /**
     * Turn the block into {@code target} once the sparkles have landed, if nobody has touched it by then.
     *
     * @param flair how rich the puff of smoke is
     * @param then  after the swap
     * @param last  in any case
     */
    static void scheduleSwap(ServerLevel level, Player player, BlockPos pos, Supplier<BlockState> target, boolean flair, Runnable then, Runnable last) {
        BlockState source = level.getBlockState(pos);
        ServerTasks.schedule(level, SWAP_DELAY, () -> {
            last.run();
            BlockState now = level.getBlockState(pos);
            // the connections of iron bars were not part of the state in 1.12
            boolean changed = now != source && Block.updateFromNeighbourShapes(now, level, pos)
                    != Block.updateFromNeighbourShapes(source, level, pos);
            if (changed || now.getDestroySpeed(level, pos) < 0.0F || !level.mayInteract(player, pos)
                    || EventHooks.onBlockPlace(player, BlockSnapshot.create(level.dimension(), level, pos), Direction.UP)) {
                return;
            }
            level.setBlock(pos, target.get(), Block.UPDATE_ALL);
            then.run();
            PacketDistributor.sendToPlayersNear(level, null, pos.getX(), pos.getY(), pos.getZ(), 32.0, new BlockBamfPayload(pos, true, flair));
        });
    }
}
