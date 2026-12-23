package thaumcraft.common.items.tools;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.ThaumcraftMaterials;
import thaumcraft.api.items.IArchitect;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.init.ModDataComponents;

/** Port of 1.12.2 ItemElementalShovel: lays 3x3 more of the block it is used on, in one of three directions. */
public class ItemElementalShovel extends ShovelItem implements IArchitect {
    public ItemElementalShovel(Properties properties) {
        super(ThaumcraftMaterials.TOOLMAT_ELEMENTAL, 1.5F, -3.0F, properties);
    }

    public static int getOrientation(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.ORIENTATION.get(), 0);
    }

    public static void setOrientation(ItemStack stack, int orientation) {
        stack.set(ModDataComponents.ORIENTATION.get(), orientation % 3);
    }

    /** The 3x3 places on that side: facing the player, across, or lying flat; on a floor they stand along or across. */
    private static List<BlockPos> places(ItemStack stack, BlockPos pos, Direction side, Player player) {
        int orientation = getOrientation(stack);
        boolean onFloor = side.getAxis() == Direction.Axis.Y;
        boolean alongX = onFloor ? player.getDirection().getAxis() == Direction.Axis.Z : side.getAxis() == Direction.Axis.X;
        List<BlockPos> places = new ArrayList<>();
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                int x = 0;
                int y = 0;
                int z = 0;
                if (orientation == 0 && onFloor || orientation == 2 && !onFloor) {
                    x = a;
                    z = b;
                } else {
                    y = b;
                    // on a floor 2 stands across 1; in 1.12 both did the same
                    if (orientation == 0 ? side.getAxis() == Direction.Axis.Z : alongX == (orientation == 1)) {
                        x = a;
                    } else {
                        z = a;
                    }
                }
                places.add(pos.relative(side).offset(x, y, z));
            }
        }
        return places;
    }

    private static boolean canPlace(Level level, BlockPos pos, BlockState state) {
        return level.getBlockState(pos).canBeReplaced() && state.canSurvive(level, pos);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (player == null || level.getBlockEntity(pos) != null) {
            return InteractionResult.FAIL;
        }
        BlockState state = level.getBlockState(pos);
        ItemStack stack = context.getItemInHand();
        boolean did = false;
        for (BlockPos place : places(stack, pos, context.getClickedFace(), player)) {
            if (!canPlace(level, place, state)) {
                continue;
            }
            BlockState laid = state;
            if (!takes(player, state)) {
                // dirt does for grass
                laid = Blocks.DIRT.defaultBlockState();
                if (!state.is(Blocks.GRASS_BLOCK) || !takes(player, laid)) {
                    continue;
                }
            }
            level.playSound(player, place, state.getSoundType(level, pos, player).getBreakSound(), SoundSource.BLOCKS,
                    0.6F, 0.9F + level.getRandom().nextFloat() * 0.2F);
            level.setBlockAndUpdate(place, laid);
            did = true;
            stack.hurtAndBreak(1, player, context.getHand().asEquipmentSlot());
            if (level.isClientSide()) {
                FXDispatcher.INSTANCE.drawBamf(place, 0x803200, false, false, context.getClickedFace());
            }
            player.swing(context.getHand());
            if (stack.isEmpty()) {
                break;
            }
        }
        // 1.12 always failed, and told no one of the blocks; the client would now take them back
        return did ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }

    private static boolean takes(Player player, BlockState state) {
        return player.getAbilities().instabuild || InventoryUtils.consumePlayerItem(player, new ItemStack(state.getBlock()), false);
    }

    @Override
    public List<BlockPos> getArchitectBlocks(ItemStack stack, Level level, BlockPos pos, Direction side, Player player) {
        if (!player.isShiftKeyDown()) {
            return List.of();
        }
        BlockState state = level.getBlockState(pos);
        return places(stack, pos, side, player).stream().filter(place -> canPlace(level, place, state)).toList();
    }
}
