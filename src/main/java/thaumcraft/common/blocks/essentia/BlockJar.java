package thaumcraft.common.blocks.essentia;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.tiles.essentia.TileJarFillable;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 BlockJar for the warded and the void jar. The loot table keeps the contents and the label. */
public class BlockJar extends BlockEssentiaStorage {
    private static final MapCodec<BlockJar> CODEC = simpleCodec(BlockJar::new);
    public static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);

    public BlockJar(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileJarFillable(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.JAR.get(), TileJarFillable::serverTick);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** The label looks at the player. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (by != null && level.getBlockEntity(pos) instanceof TileJarFillable jar) {
            jar.facing = by.getDirection().getOpposite();
            jar.sync();
        }
    }

    @Override
    protected Direction labelSide(Player player, Direction side) {
        return player.getDirection().getOpposite();
    }

    @Override
    protected void playLabelSound(Level level, BlockPos pos) {
        level.playSound(null, pos, ModSounds.JAR.get(), SoundSource.BLOCKS, 0.4F, 1.0F);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.JAR_BRACE) || !(level.getBlockEntity(pos) instanceof TileJarFillable jar) || jar.blocked) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        level.playSound(player, pos, ModSounds.KEY.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        if (!level.isClientSide()) {
            jar.blocked = true;
            jar.sync();
            stack.consume(1, player);
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>(super.getDrops(state, params));
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof TileJarFillable jar && jar.blocked) {
            drops.add(new ItemStack(ModItems.JAR_BRACE.get()));
        }

        return drops;
    }
}
