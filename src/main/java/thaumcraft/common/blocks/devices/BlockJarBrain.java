package thaumcraft.common.blocks.devices;

import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.essentia.BlockJar;
import thaumcraft.common.tiles.devices.TileJarBrain;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 BlockJar with a TileJarBrain: stores experience and helps enchanting as much as five bookshelves. */
public class BlockJarBrain extends BaseEntityBlock {
    private static final MapCodec<BlockJarBrain> CODEC = simpleCodec(BlockJarBrain::new);

    public BlockJarBrain(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileJarBrain(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.JAR_BRAIN.get(), TileJarBrain::tick);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BlockJar.SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof TileJarBrain brain) {
            brain.eatDelay = 40;
            level.playLocalSound(pos, ModSounds.JAR.get(), SoundSource.BLOCKS, 0.2F, 1.0F, false);
            if (level instanceof ServerLevel server) {
                ExperienceOrb.award(server, pos.getCenter(), brain.release());
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public float getEnchantPowerBonus(BlockState state, BlockGetter level, BlockPos pos) {
        return 5.0F;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof TileJarBrain brain && brain.xp >= TileJarBrain.MAX_XP) {
            FXDispatcher.INSTANCE.spark(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 3.0F,
                    0.2F + random.nextFloat() * 0.2F, 1.0F, 0.3F + random.nextFloat() * 0.2F, 0.5F);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof TileJarBrain brain ? brain.comparatorSignal() : 0;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        Containers.updateNeighboursAfterDestroy(state, level, pos);
    }

    /** 1.12 BlockJarBrainItem. */
    public static class Item extends BlockItem {
        public Item(Block block, Properties properties) {
            super(block, properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
            Integer xp = stack.get(ModDataComponents.BRAIN_XP);
            if (xp != null) {
                builder.accept(Component.literal(xp + " xp").withStyle(ChatFormatting.GREEN));
            }
            super.appendHoverText(stack, context, display, builder, flag);
        }
    }
}
