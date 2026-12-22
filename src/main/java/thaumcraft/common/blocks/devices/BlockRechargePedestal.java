package thaumcraft.common.blocks.devices;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.items.IRechargable;
import thaumcraft.common.tiles.devices.TileRechargePedestal;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 BlockRechargePedestal: takes only items that store vis. */
public class BlockRechargePedestal extends BaseEntityBlock {
    private static final MapCodec<BlockRechargePedestal> CODEC = simpleCodec(BlockRechargePedestal::new);

    public BlockRechargePedestal(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileRechargePedestal(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.RECHARGE_PEDESTAL.get(), TileRechargePedestal::tick);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof IRechargable) || !(level.getBlockEntity(pos) instanceof TileRechargePedestal pedestal) || !pedestal.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            pedestal.setTheItem(stack.split(1));
            BlockPedestal.playPickup(level, pos, 1.6F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TileRechargePedestal pedestal) || pedestal.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY(0.5), player.getZ(), pedestal.removeTheItem()));
            BlockPedestal.playPickup(level, pos, 1.5F);
        }
        return InteractionResult.SUCCESS;
    }
}
