package thaumcraft.common.blocks.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.blocks.crafting.BlockGolemBuilder;
import thaumcraft.common.blocks.devices.BlockInfernalFurnace;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 BlockPlaceholder: an unseen part of an infernal furnace or a golem press, which falls apart with it. */
public class BlockPlaceholder extends Block {
    public BlockPlaceholder(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    private boolean isFurnace() {
        return this == ModBlocks.PLACEHOLDER_BRICK.get() || this == ModBlocks.PLACEHOLDER_OBSIDIAN.get();
    }

    /** Where the block is that this one is a part of. */
    private @Nullable BlockPos findMain(Level level, BlockPos pos) {
        Block main = this.isFurnace() ? ModBlocks.INFERNAL_FURNACE.get() : ModBlocks.GOLEM_BUILDER.get();
        return BlockPos.betweenClosedStream(pos.offset(-1, -1, -1), pos.offset(1, 1, 1)).filter(p -> level.getBlockState(p).is(main))
                .findFirst().map(BlockPos::immutable).orElse(null);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos main = this.isFurnace() ? null : this.findMain(level, pos);
        return main == null ? InteractionResult.PASS : BlockGolemBuilder.open(level, main, player);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        BlockPos main = this.findMain(level, pos);
        if (main == null) {
            return;
        }
        if (this.isFurnace()) {
            BlockInfernalFurnace.destroyFurnace(level, main, level.getBlockState(main));
        } else {
            BlockGolemBuilder.destroy(level, main, true);
        }
    }
}
