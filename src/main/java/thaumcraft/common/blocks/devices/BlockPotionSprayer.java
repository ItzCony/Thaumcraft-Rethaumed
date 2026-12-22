package thaumcraft.common.blocks.devices;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.tiles.devices.TilePotionSprayer;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 BlockPotionSprayer. */
public class BlockPotionSprayer extends BlockDevice {
    private static final MapCodec<BlockPotionSprayer> CODEC = simpleCodec(BlockPotionSprayer::new);

    public BlockPotionSprayer(Properties properties) {
        super(Direction.UP, properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TilePotionSprayer(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.POTION_SPRAYER.get(),
                level.isClientSide() ? TilePotionSprayer::clientTick : TilePotionSprayer::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TilePotionSprayer sprayer) {
            player.openMenu(sprayer, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
