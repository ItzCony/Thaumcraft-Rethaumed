package thaumcraft.common.lib.crafting;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.crafting.IDustTrigger;
import thaumcraft.common.lib.events.ServerTasks;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 DustTriggerSimple / DustTriggerOre: Salis Mundus turns a block from {@code targets} into
 * {@code result}. As in 1.12 the swap happens 50 ticks later (once the sparkles have landed) and only if the block
 * is still the same and the player may still edit it.
 */
public class DustTriggerSimple implements IDustTrigger {
    private static final int SWAP_DELAY = 50;

    private final String research;
    private final TagKey<Block> targets;
    private final Supplier<? extends Block> result;

    public DustTriggerSimple(String research, TagKey<Block> targets, Supplier<? extends Block> result) {
        this.research = research;
        this.targets = targets;
        this.result = result;
    }

    public String research() {
        return this.research;
    }

    @Override
    public @Nullable Placement getValidFace(Level level, Player player, BlockPos pos, Direction face) {
        // TODO(research): 1.12 also required the player to know this.research
        return level.getBlockState(pos).is(this.targets) ? new Placement(0, 0, 0, null) : null;
    }

    @Override
    public void execute(ServerLevel level, Player player, BlockPos pos, Placement placement, Direction face) {
        // TODO(events): 1.12 fired the player crafting event for the result here
        scheduleSwap(level, player, pos, () -> this.result.get().defaultBlockState());
    }

    /** Turn the block into {@code target} once the sparkles have landed, if nobody has touched it by then. */
    static void scheduleSwap(ServerLevel level, Player player, BlockPos pos, Supplier<BlockState> target) {
        BlockState source = level.getBlockState(pos);
        ServerTasks.schedule(level, SWAP_DELAY, () -> {
            BlockState now = level.getBlockState(pos);
            if (now != source || now.getDestroySpeed(level, pos) < 0.0F || !level.mayInteract(player, pos)) {
                return;
            }
            level.setBlock(pos, target.get(), Block.UPDATE_ALL);
            // 1.12 PacketFXBlockBamf: a puff of smoke and a poof
            level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.02);
            level.playSound(null, pos, ModSounds.POOF.get(), SoundSource.BLOCKS, 0.4F, 1.0F + (float) level.getRandom().nextGaussian() * 0.05F);
        });
    }
}
