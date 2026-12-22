package thaumcraft.common.blocks.devices;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.crafting.IInfusionStabiliser;
import thaumcraft.common.tiles.devices.TileStabilizer;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 BlockStabilizer. */
public class BlockStabilizer extends BaseEntityBlock implements IInfusionStabiliser {
    private static final MapCodec<BlockStabilizer> CODEC = simpleCodec(BlockStabilizer::new);

    public BlockStabilizer(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileStabilizer(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.STABILIZER.get(), TileStabilizer::tick);
    }

    @Override
    public float getStabilizationAmount(Level level, BlockPos pos) {
        return 0.25F;
    }
}
