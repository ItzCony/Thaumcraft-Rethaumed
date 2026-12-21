package thaumcraft.common.blocks.crafting;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.tiles.crafting.TileCrucible;
import thaumcraft.init.ModBlockEntities;

/**
 * Port of 1.12.2 BlockCrucible. Right-click with a water bucket to fill it; heat it from below; drop items in
 * (or right-click the top with an item) to dissolve them. Sneak + empty hand dumps the contents into the aura.
 */
public class BlockCrucible extends BaseEntityBlock {
    public static final MapCodec<BlockCrucible> CODEC = simpleCodec(BlockCrucible::new);

    /** 1.12 collision: legs slab (5/16 high) plus four 2/16 thick walls; the selection box is the full block. */
    private static final VoxelShape COLLISION = Shapes.or(
            Block.box(0, 0, 0, 16, 5, 16),
            Block.box(0, 0, 0, 2, 16, 16),
            Block.box(0, 0, 0, 16, 16, 2),
            Block.box(14, 0, 0, 16, 16, 16),
            Block.box(0, 0, 14, 16, 16, 16));
    /** Items touching this volume (the basin) are dissolved; it overlaps the floor so resting items count. */
    private static final VoxelShape INSIDE = Block.box(2, 4, 2, 14, 16, 14);
    private static final VoxelShape INTERACTION = Shapes.join(Shapes.block(), INSIDE, BooleanOp.ONLY_FIRST);

    public BlockCrucible(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileCrucible(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != ModBlockEntities.CRUCIBLE.get()) {
            return null;
        }
        return level.isClientSide()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<TileCrucible>) TileCrucible::clientTick
                : (BlockEntityTicker<T>) (BlockEntityTicker<TileCrucible>) TileCrucible::serverTick;
    }

    // ------------------------------------------------------------------ shapes

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return INTERACTION;
    }

    @Override
    protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return INSIDE;
    }

    // ------------------------------------------------------------------ behaviour

    /** 1.12 onEntityCollision: dissolve dropped items; scald living things while boiling. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof TileCrucible tile) {
            if (entity instanceof ItemEntity item && !item.entityTags().contains(TileCrucible.EJECTED_TAG) && tile.isBoiling()) {
                tile.attemptSmelt(item);
            } else if (++tile.hurtDelay >= 10) {
                tile.hurtDelay = 0;
                if (entity instanceof LivingEntity && tile.isBoiling()) {
                    entity.hurtServer(serverLevel, level.damageSources().inFire(), 1.0F);
                    level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS,
                            0.4F, 2.0F + level.getRandom().nextFloat() * 0.4F);
                }
            }
        }
        super.entityInside(state, level, pos, entity, effectApplier, isPrecise);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TileCrucible tile)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        // 1.12: any container holding >= 1000 mB of water; here the water bucket (fills to the brim)
        if (stack.is(Items.WATER_BUCKET)) {
            if (tile.getWater() >= TileCrucible.CAPACITY) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide()) {
                tile.fillWater();
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.33F,
                        1.0F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.3F);
            }
            return InteractionResult.SUCCESS;
        }
        // TODO(casters): 1.12 skipped this for ICaster items (wands / gauntlets)
        if (!player.isShiftKeyDown() && !stack.isEmpty() && hit.getDirection() == Direction.UP && tile.isBoiling()) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            ItemStack single = stack.copyWithCount(1);
            if (tile.attemptSmelt(single, player).isEmpty()) {
                stack.consume(1, player);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof TileCrucible tile) {
            if (!level.isClientSide()) {
                tile.spillRemnants();
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof TileCrucible tile ? tile.comparatorSignal() : 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) == 0 && level.getBlockEntity(pos) instanceof TileCrucible tile && tile.isBoiling()) {
            level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(), SoundEvents.LAVA_POP, SoundSource.BLOCKS,
                    0.1F + random.nextFloat() * 0.1F, 1.2F + random.nextFloat() * 0.2F, false);
        }
    }
}
