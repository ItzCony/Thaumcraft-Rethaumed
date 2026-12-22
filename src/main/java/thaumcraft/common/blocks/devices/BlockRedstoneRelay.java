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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.common.lib.utils.BlockUtils;
import thaumcraft.common.tiles.devices.TileRedstoneRelay;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 BlockRedstoneRelay: a repeater with one knob for the signal it needs and one for the signal it gives. */
public class BlockRedstoneRelay extends DiodeBlock implements EntityBlock {
    private static final MapCodec<BlockRedstoneRelay> CODEC = simpleCodec(BlockRedstoneRelay::new);
    private static final VoxelShape BASE = Block.box(0, 0, 0, 16, 2, 16);
    /** The knobs, for a relay that faces north. */
    private static final Map<Direction, VoxelShape> OUT = Shapes.rotateHorizontal(Block.box(10, 1, 10, 14, 4, 14));
    private static final Map<Direction, VoxelShape> IN = Shapes.rotateHorizontal(Block.box(6, 1, 2, 10, 4, 6));

    /** What a player can point at. */
    public enum Knob {
        IN, OUT, NONE
    }

    public BlockRedstoneRelay(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends DiodeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean sneaking = context.getPlayer() != null && context.getPlayer().isShiftKeyDown();
        return this.defaultBlockState().setValue(FACING,
                sneaking ? context.getHorizontalDirection() : context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileRedstoneRelay(pos, state);
    }

    // ---------------------------------------------------------------- the knobs

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.or(BASE, OUT.get(state.getValue(FACING)), IN.get(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BASE;
    }

    public static Knob knobAt(BlockState state, BlockPos pos, Player player) {
        if (BlockUtils.isLookingAt(OUT.get(state.getValue(FACING)).bounds().move(pos), player)) {
            return Knob.OUT;
        }
        return BlockUtils.isLookingAt(IN.get(state.getValue(FACING)).bounds().move(pos), player) ? Knob.IN : Knob.NONE;
    }

    /** The outline. */
    public static AABB pointedAt(BlockState state, BlockPos pos, Player player) {
        return (switch (knobAt(state, pos, player)) {
            case OUT -> OUT.get(state.getValue(FACING));
            case IN -> IN.get(state.getValue(FACING));
            case NONE -> BASE;
        }).bounds();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Knob knob = knobAt(state, pos, player);
        if (!player.getAbilities().mayBuild || knob == Knob.NONE || !(level.getBlockEntity(pos) instanceof TileRedstoneRelay relay)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (knob == Knob.OUT) {
                relay.increaseOut();
            } else {
                relay.increaseIn();
            }
            level.playSound(null, pos, ModSounds.KEY.get(), SoundSource.BLOCKS, 0.5F, 1.0F);
            this.checkTickOnNeighbor(level, pos, state);
            this.updateNeighborsInFront(level, pos, state);
        }
        return InteractionResult.SUCCESS;
    }

    // ---------------------------------------------------------------- redstone

    @Override
    protected int getDelay(BlockState state) {
        return 2;
    }

    @Override
    protected boolean shouldTurnOn(Level level, BlockPos pos, BlockState state) {
        int needed = level.getBlockEntity(pos) instanceof TileRedstoneRelay relay ? relay.getIn() : 1;
        return this.getInputSignal(level, pos, state) >= needed;
    }

    @Override
    protected int getOutputSignal(BlockGetter level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof TileRedstoneRelay relay ? relay.getOut() : 0;
    }
}
