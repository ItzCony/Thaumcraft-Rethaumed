package thaumcraft.common.blocks.basic;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.items.consumables.ItemPhial;
import thaumcraft.common.tiles.misc.TileBanner;

/** Port of 1.12.2 BlockBannerTC: a tall banner. A phial paints its aspect on a dyed one, sneaking wipes it off. */
public class BlockBannerTC extends BaseEntityBlock {
    /** 0 looks south, 4 west, 8 north and 12 east. */
    public static final IntegerProperty FACING = BlockStateProperties.ROTATION_16;
    public static final BooleanProperty WALL = BooleanProperty.create("wall");
    private static final VoxelShape STANDING = box(5.28, 0.0, 5.28, 10.56, 32.0, 10.56);
    private static final VoxelShape[] ON_WALL = {
            box(0.0, -16.0, 0.0, 16.0, 16.0, 4.0), box(12.0, -16.0, 0.0, 16.0, 16.0, 16.0),
            box(0.0, -16.0, 12.0, 16.0, 16.0, 16.0), box(0.0, -16.0, 0.0, 4.0, 16.0, 16.0)};
    /** None for the banner of the Crimson Cult. */
    public final @Nullable DyeColor dye;

    public BlockBannerTC(@Nullable DyeColor dye, Properties properties) {
        super(properties);
        this.dye = dye;
        this.registerDefaultState(this.defaultBlockState().setValue(FACING, 0).setValue(WALL, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(p -> new BlockBannerTC(this.dye, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WALL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(WALL) ? ON_WALL[state.getValue(FACING) / 4] : STANDING;
    }

    /** It takes a solid block to put it up on. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        BlockPos on = context.getClickedPos().relative(side.getOpposite());
        if (side == Direction.DOWN || context.replacingClickedOnBlock() || !context.getLevel().getBlockState(on).isSolid()) {
            return null;
        }
        return side == Direction.UP
                ? this.defaultBlockState().setValue(FACING, RotationSegment.convertToSegment(context.getRotation() + 180.0F))
                : this.defaultBlockState().setValue(WALL, true).setValue(FACING, switch (side) {
                    case NORTH -> 8;
                    case WEST -> 4;
                    case EAST -> 12;
                    default -> 0;
                });
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean wipe = player.isShiftKeyDown();
        if (!level.isClientSide() && this.dye != null && (wipe || stack.getItem() instanceof ItemPhial)
                && level.getBlockEntity(pos) instanceof TileBanner banner) {
            if (wipe) {
                banner.aspect = null;
            } else if (stack.getItem() instanceof ItemPhial phial) {
                AspectList aspects = phial.getAspects(stack);
                if (aspects != null && aspects.size() > 0) {
                    banner.aspect = aspects.getAspects()[0];
                    stack.shrink(1);
                }
            }
            banner.sync();
            level.playSound(null, pos, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        ItemStack stack = super.getCloneItemStack(level, pos, state, includeData);
        if (level.getBlockEntity(pos) instanceof TileBanner banner) {
            stack.applyComponents(banner.collectComponents());
        }
        return stack;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING), 16));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING), 16));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileBanner(pos, state);
    }
}
