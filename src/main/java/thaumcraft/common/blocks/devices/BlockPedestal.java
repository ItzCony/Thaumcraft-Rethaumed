package thaumcraft.common.blocks.devices;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.crafting.IInfusionStabiliser;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.tiles.crafting.TilePedestal;

/** Port of 1.12.2 BlockPedestal: shows one item, for infusion, and carries the charge of a redstone inlay. */
public class BlockPedestal extends BaseEntityBlock implements IInfusionStabiliser {
    private static final MapCodec<BlockPedestal> CODEC = simpleCodec(p -> new BlockPedestal(0.0F, p));

    /** 0.1 for the eldritch pedestal, the others do not steady the altar by themselves. */
    private final float stabilization;

    public BlockPedestal(float stabilization, Properties properties) {
        super(properties);
        this.stabilization = stabilization;
        this.registerDefaultState(this.stateDefinition.any().setValue(BlockInlay.CHARGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockInlay.CHARGE);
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

    static void playPickup(Level level, BlockPos pos, float pitch) {
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.2F,
                ((level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.7F + 1.0F) * pitch);
    }

    // ---- charge of an inlay

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) {
            BlockInlay.onAdded(level, pos, state);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BlockInlay.onRemoved(level, pos, state);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (!level.isClientSide()) {
            BlockInlay.updateCharge(level, pos, state);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(BlockInlay.CHARGE) > 0) {
            FXDispatcher.INSTANCE.blockRunes2(pos.getX(), pos.getY() - 0.375, pos.getZ(), 1.0F, 0.0F, 0.0F, 10, 0.0F);
        }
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
