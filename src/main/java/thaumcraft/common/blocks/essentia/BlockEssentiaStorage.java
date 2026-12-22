package thaumcraft.common.blocks.essentia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.blocks.ILabelable;
import thaumcraft.common.tiles.essentia.TileEssentiaStorage;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

/** Labels and emptying by hand, the same for the jars and the alembic in 1.12.2. */
public abstract class BlockEssentiaStorage extends BaseEntityBlock implements ILabelable {
    protected BlockEssentiaStorage(Properties properties) {
        super(properties);
    }

    /** Side a label used on {@code side} ends up on, null when it cannot go there. */
    protected abstract @Nullable Direction labelSide(Player player, Direction side);

    protected abstract void playLabelSound(Level level, BlockPos pos);

    /** The label takes the aspect of the contents; on an empty container a marked label brings its own. */
    @Override
    public boolean applyLabel(Player player, BlockPos pos, Direction side, ItemStack labelstack) {
        Level level = player.level();
        Direction facing = this.labelSide(player, side);
        if (facing == null || !(level.getBlockEntity(pos) instanceof TileEssentiaStorage tile) || tile.aspectFilter != null) {
            return false;
        }

        AspectList marked = labelstack.get(ModDataComponents.ASPECTS);
        if (tile.amount > 0) {
            tile.aspectFilter = tile.aspect;
        } else if (marked != null && marked.size() > 0) {
            tile.aspectFilter = marked.getAspects()[0];
        } else {
            return false;
        }

        tile.facing = facing;
        tile.sync();
        BlockTube.refresh(level, pos);
        this.playLabelSound(level, pos);
        return true;
    }

    /** Sneak + empty hand: take the label off, or pour the contents out into the aura. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof TileEssentiaStorage tile)) {
            return InteractionResult.SUCCESS;
        }

        Direction side = hit.getDirection();
        if (tile.aspectFilter != null && side == tile.facing) {
            level.playSound(player, pos, ModSounds.PAGE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            if (!level.isClientSide()) {
                tile.aspectFilter = null;
                tile.sync();
                BlockTube.refresh(level, pos);
                level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5 + side.getStepX() / 3.0, pos.getY() + 0.5,
                        pos.getZ() + 0.5 + side.getStepZ() / 3.0, new ItemStack(ModItems.LABEL.get())));
            }
        } else {
            level.playSound(player, pos, ModSounds.JAR.get(), SoundSource.BLOCKS, 0.4F, 1.0F);
            level.playSound(player, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.5F,
                    1.0F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.3F);
            if (!level.isClientSide() && tile.amount > 0) {
                AuraHelper.polluteAura(level, pos, tile.amount, true);
                tile.takeFromContainer(tile.aspect, tile.amount);
            }
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof TileEssentiaStorage tile ? tile.comparatorSignal() : 0;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        Containers.updateNeighboursAfterDestroy(state, level, pos);
    }
}
