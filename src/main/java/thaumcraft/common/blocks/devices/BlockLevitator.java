package thaumcraft.common.blocks.devices;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.tiles.devices.TileLevitator;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 BlockLevitator: the button on its back sets how far it reaches. */
public class BlockLevitator extends BlockDevice {
    private static final MapCodec<BlockLevitator> CODEC = simpleCodec(BlockLevitator::new);
    private static final Map<Direction, VoxelShape> BODY = Shapes.rotateAll(Block.box(0, 0, 0, 16, 16, 14));
    private static final Map<Direction, VoxelShape> BUTTON = Shapes.rotateAll(Block.box(6, 6, 14, 10, 10, 15));

    public BlockLevitator(Properties properties) {
        super(Direction.UP, properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileLevitator(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.LEVITATOR.get(), TileLevitator::tick);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return this.defaultBlockState().setValue(FACING, context.getClickedFace());
        }
        Direction facing = BlockUtils.directionFromEntity(context.getClickedPos(), player);
        return this.defaultBlockState().setValue(FACING, player.isShiftKeyDown() ? facing.getOpposite() : facing);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.or(BODY.get(state.getValue(FACING)), BUTTON.get(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BODY.get(state.getValue(FACING));
    }

    /** What the player points at: the button, also through the block as in 1.12, or all but the button. */
    public static AABB pointedAt(BlockState state, BlockPos pos, Player player) {
        AABB button = BUTTON.get(state.getValue(FACING)).bounds();
        return isOnButton(button.move(pos), player) ? button : BODY.get(state.getValue(FACING)).bounds();
    }

    private static boolean isOnButton(AABB button, Player player) {
        Vec3 from = player.getEyePosition();
        return button.clip(from, from.add(player.getViewVector(1.0F).scale(player.blockInteractionRange()))).isPresent();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TileLevitator levitator)
                || !isOnButton(BUTTON.get(state.getValue(FACING)).bounds().move(pos), player)) {
            return InteractionResult.PASS;
        }
        levitator.increaseRange(player);
        if (!level.isClientSide()) {
            level.playSound(null, pos, ModSounds.KEY.get(), SoundSource.BLOCKS, 0.5F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }
}
