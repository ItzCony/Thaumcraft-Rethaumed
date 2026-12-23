package thaumcraft.common.blocks.basic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.EventHooks;
import thaumcraft.api.items.IScribeTools;
import thaumcraft.common.blocks.crafting.BlockResearchTable;
import thaumcraft.common.tiles.crafting.TileResearchTable;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 BlockTable. Scribing tools turn the wooden one into a research table. */
public class BlockTable extends Block {
    private static final VoxelShape TOP = Block.box(0, 12, 0, 16, 16, 16);

    public BlockTable(Properties properties) {
        super(properties);
    }

    /** Only the top is solid. */
    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return TOP;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        boolean tools = this == ModBlocks.TABLE_WOOD.get() && stack.getItem() instanceof IScribeTools;
        if (!level.isClientSide() && tools) {
            level.setBlockAndUpdate(pos, ModBlocks.RESEARCH_TABLE.get().defaultBlockState().setValue(BlockResearchTable.FACING, player.getDirection()));
            if (level.getBlockEntity(pos) instanceof TileResearchTable tile) {
                tile.setItem(0, stack.copy());
                player.setItemInHand(hand, ItemStack.EMPTY);
                EventHooks.firePlayerCraftingEvent(player, new ItemStack(ModBlocks.RESEARCH_TABLE.get()), new SimpleContainer(1));
            }
        }
        return tools ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND; // 1.12 let nothing be placed against a table
    }
}
