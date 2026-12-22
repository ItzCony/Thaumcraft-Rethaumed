package thaumcraft.common.blocks.devices;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.tiles.devices.TileVisGenerator;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 BlockVisGenerator: turns to a machine that takes energy, if there is one. */
public class BlockVisGenerator extends BlockDevice {
    private static final MapCodec<BlockVisGenerator> CODEC = simpleCodec(BlockVisGenerator::new);
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateAll(Block.box(4, 4, 0, 12, 12, 14));

    public BlockVisGenerator(Properties properties) {
        super(Direction.UP, properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileVisGenerator(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.VIS_GENERATOR.get(), TileVisGenerator::tick);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction face : Direction.values()) {
            if (TileVisGenerator.push(context.getLevel(), context.getClickedPos(), face, 1, true) > 0) {
                return this.defaultBlockState().setValue(FACING, face);
            }
        }
        return super.getStateForPlacement(context);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof TileVisGenerator tile && tile.energy.getAmountAsInt() > 0) {
            Direction face = state.getValue(FACING);
            FXDispatcher.INSTANCE.spark(pos.getX() + 0.5 + offset(face.getStepX(), random), pos.getY() + 0.5 + offset(face.getStepY(), random),
                    pos.getZ() + 0.5 + offset(face.getStepZ(), random), 0.66F + random.nextFloat(), 0.65F + random.nextFloat() * 0.1F, 1.0F, 1.0F, 0.8F);
        }
    }

    private static double offset(int step, RandomSource random) {
        return (step == 0 ? random.nextGaussian() : step) * 0.1;
    }
}
