package thaumcraft.common.blocks.devices;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import thaumcraft.api.crafting.IInfusionStabiliser;
import thaumcraft.common.tiles.crafting.TilePedestal;

/**
 * Port of 1.12.2 BlockPedestal: shows one item, for infusion. TODO(inlay): 1.12 pedestals also carried the charge of a
 * redstone inlay from an infusion stabilizer.
 */
public class BlockPedestal extends BaseEntityBlock implements IInfusionStabiliser {
    private static final MapCodec<BlockPedestal> CODEC = simpleCodec(p -> new BlockPedestal(0.0F, p));

    /** 0.1 for the eldritch pedestal, the others do not steady the altar by themselves. */
    private final float stabilization;

    public BlockPedestal(float stabilization, Properties properties) {
        super(properties);
        this.stabilization = stabilization;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TilePedestal(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof TilePedestal pedestal) || !pedestal.isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            pedestal.setTheItem(stack.split(1));
            playPickup(level, pos, 1.6F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TilePedestal pedestal) || pedestal.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY(0.5), player.getZ(), pedestal.removeTheItem()));
            playPickup(level, pos, 1.5F);
        }
        return InteractionResult.SUCCESS;
    }

    private static void playPickup(Level level, BlockPos pos, float pitch) {
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.2F,
                ((level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.7F + 1.0F) * pitch);
    }

    // ---- infusion

    @Override
    public float getStabilizationAmount(Level level, BlockPos pos) {
        return this.stabilization;
    }

    /** Both sides of the altar should hold an item, or neither. */
    @Override
    public boolean hasSymmetryPenalty(Level level, BlockPos pos1, BlockPos pos2) {
        return level.getBlockEntity(pos1) instanceof TilePedestal first && level.getBlockEntity(pos2) instanceof TilePedestal second
                && first.isEmpty() != second.isEmpty();
    }

    @Override
    public float getSymmetryPenalty(Level level, BlockPos pos) {
        return 0.1F;
    }
}
