package thaumcraft.common.blocks.devices;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.tiles.devices.TileSpa;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 BlockSpa. */
public class BlockSpa extends BaseEntityBlock {
    private static final MapCodec<BlockSpa> CODEC = simpleCodec(BlockSpa::new);

    public BlockSpa(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileSpa(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.SPA.get(), TileSpa::tick);
    }

    /** Something with a fluid in it is emptied into the tank, or does nothing; anything else opens the GUI. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        FluidResource fluid = FluidResource.of(FluidUtil.getFirstStackContained(stack));
        if (fluid.isEmpty() || player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof TileSpa spa)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        FluidResource held = spa.tank.getResource(0);
        if (!level.isClientSide() && spa.tank.getAmountAsInt(0) < TileSpa.CAPACITY && (held.isEmpty() || held.equals(fluid))
                && FluidUtil.interactWithFluidHandler(player, hand, pos, spa.tank, null)) {
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.33F,
                    1.0F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.3F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && !player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof TileSpa spa) {
            player.openMenu(spa, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
