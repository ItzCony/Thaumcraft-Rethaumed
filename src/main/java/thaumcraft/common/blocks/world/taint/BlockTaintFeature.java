package thaumcraft.common.blocks.world.taint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.entities.monster.tainted.EntityTaintCrawler;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModEntities;

/** Port of 1.12.2 BlockTaintFeature: swollen taint, a glowing growth on tainted logs. A crawler or flux comes out when it is gone. */
public class BlockTaintFeature extends Block implements ITaintBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    private static final VoxelShape[] SHAPES = {
        Shapes.box(0.125, 0.625, 0.125, 0.875, 1.0, 0.875), Shapes.box(0.125, 0.0, 0.125, 0.875, 0.375, 0.875),
        Shapes.box(0.125, 0.125, 0.625, 0.875, 0.875, 1.0), Shapes.box(0.125, 0.125, 0.0, 0.875, 0.875, 0.375),
        Shapes.box(0.625, 0.125, 0.125, 1.0, 0.875, 0.875), Shapes.box(0.0, 0.125, 0.125, 0.375, 0.875, 0.875)
    };

    public BlockTaintFeature(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    @Override
    public void die(Level level, BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, ModBlocks.FLUX_GOO.get().defaultBlockState());
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!TaintHelper.isNearTaintSeed(level, pos) && random.nextInt(10) == 0) {
            this.die(level, pos, state);
            return;
        }
        TaintHelper.spreadFibres(level, pos);
        BlockState below = level.getBlockState(pos.below());
        if (below.is(ModBlocks.TAINT_LOG) && below.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y && level.getRandom().nextInt(100) == 0) {
            level.setBlockAndUpdate(pos, ModBlocks.TAINT_GEYSER.get().defaultBlockState());
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {
        if (!level.isClientSide() && !TaintHelper.isSolid(level, pos, state.getValue(FACING).getOpposite())) {
            level.removeBlock(pos, false);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        if (level.getRandom().nextFloat() < 0.333F) {
            EntityTaintCrawler crawler = new EntityTaintCrawler(ModEntities.TAINT_CRAWLER.get(), level);
            crawler.snapTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, level.getRandom().nextInt(360), 0.0F);
            level.addFreshEntity(crawler);
        } else {
            AuraHelper.polluteAura(level, pos, 1.0F, true);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }
}
