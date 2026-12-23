package thaumcraft.common.blocks.crafting;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.tiles.crafting.TileGolemBuilder;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModBlocks;

/** Port of 1.12.2 BlockGolemBuilder: the piston of the golem press, whose renderer draws all of it. */
public class BlockGolemBuilder extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final MapCodec<BlockGolemBuilder> CODEC = simpleCodec(BlockGolemBuilder::new);
    /** The press is falling apart, so its parts need not start that again. */
    private static boolean ignore;

    public BlockGolemBuilder(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileGolemBuilder(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.GOLEM_BUILDER.get(),
                level.isClientSide() ? TileGolemBuilder::clientTick : TileGolemBuilder::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return open(level, pos, player);
    }

    /** Opens its window, also for the other parts. */
    public static InteractionResult open(Level level, BlockPos pos, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TileGolemBuilder press) {
            player.openMenu(press, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        destroy(level, pos, false);
    }

    /**
     * Turns what is left of the press back into its blocks.
     *
     * @param pos    of the piston
     * @param piston whether that is still there
     */
    public static void destroy(ServerLevel level, BlockPos pos, boolean piston) {
        if (ignore) {
            return;
        }
        ignore = true;
        try {
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1))) {
                BlockState part = level.getBlockState(p);
                if (part.is(ModBlocks.PLACEHOLDER_BARS.get())) {
                    level.setBlockAndUpdate(p, Block.updateFromNeighbourShapes(Blocks.IRON_BARS.defaultBlockState(), level, p));
                } else if (part.is(ModBlocks.PLACEHOLDER_ANVIL.get())) {
                    level.setBlockAndUpdate(p, Blocks.ANVIL.defaultBlockState()); // sic: as good as new
                } else if (part.is(ModBlocks.PLACEHOLDER_CAULDRON.get())) {
                    level.setBlockAndUpdate(p, Blocks.CAULDRON.defaultBlockState());
                } else if (part.is(ModBlocks.PLACEHOLDER_TABLE.get())) {
                    level.setBlockAndUpdate(p, ModBlocks.TABLE_STONE.get().defaultBlockState());
                }
            }
            if (piston) {
                level.setBlockAndUpdate(pos, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.UP));
            }
        } finally {
            ignore = false;
        }
    }
}
