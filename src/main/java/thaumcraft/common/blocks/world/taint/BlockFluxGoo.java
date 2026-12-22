package thaumcraft.common.blocks.world.taint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.entities.monster.EntityThaumicSlime;
import thaumcraft.common.lib.fluids.ClassicFluid;
import thaumcraft.common.lib.potions.Incurable;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModFluids;
import thaumcraft.init.ModMobEffects;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 BlockFluxGoo: thick, exhausts who is in it, and dries up into flux and fibres; now and then a slime crawls out.
 * Unlike other fluids it is a BlockFluidFinite of Forge 1.12: 8 parts that spread out and never become more. So the block moves, not
 * its fluid, which is only there to be seen and drained. Never removeBlock: that leaves the fluid.
 */
public class BlockFluxGoo extends Block {
    /** One less than the parts of goo in the block. */
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 7);
    /** The viscosity of 6000 / 200 */
    private static final int TICK_RATE = 30;

    public BlockFluxGoo(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LEVEL, 7));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    public static BlockState ofParts(int parts) {
        return ModBlocks.FLUX_GOO.get().defaultBlockState().setValue(LEVEL, parts - 1);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        int parts = state.getValue(LEVEL) + 1;
        return parts == 8 ? ModFluids.FLUX_GOO.get().getSource(false) : ModFluids.FLUX_GOO.get().getFlowing(parts, false);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return TaintHelper.isReplaceable(state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        level.scheduleTick(pos, this, TICK_RATE);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {
        level.scheduleTick(pos, this, TICK_RATE);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        int md = state.getValue(LEVEL);
        if (entity instanceof EntityThaumicSlime slime) {
            if (!level.isClientSide() && slime.getSize() < md && level.getRandom().nextBoolean()) {
                slime.setSize(slime.getSize() + 1, true);
                if (md > 1) {
                    level.setBlock(pos, state.setValue(LEVEL, md - 1), Block.UPDATE_CLIENTS);
                } else {
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
            }
            return;
        }
        double left = 1.0 - (md + 1) / 8.0;
        entity.setDeltaMovement(entity.getDeltaMovement().multiply(left, 1.0, left));
        if (!level.isClientSide() && entity instanceof LivingEntity living) {
            Incurable.add(living, new MobEffectInstance(ModMobEffects.VIS_EXHAUST, 600, md / 3, true, true));
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        this.tick(state, level, pos, random);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int md = state.getValue(LEVEL);
        if (md >= 2 && level.getBlockState(pos.above()).isAir() && random.nextInt(50) == 0) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            EntityThaumicSlime slime = new EntityThaumicSlime(ModEntities.THAUM_SLIME.get(), level);
            slime.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
            slime.setSize(md < 6 ? 1 : 2, true);
            level.addFreshEntity(slime);
            slime.playSound(ModSounds.GORE.get(), 1.0F, 1.0F);
        } else if (random.nextInt(4) == 0) {
            if (md == 0 && !random.nextBoolean()) {
                level.setBlockAndUpdate(pos, BlockTaintFibre.stateAt(level, pos));
                return;
            }
            AuraHelper.polluteAura(level, pos, 1.0F, true);
            if (md == 0) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            } else {
                level.setBlock(pos, state.setValue(LEVEL, md - 1), Block.UPDATE_CLIENTS);
            }
        } else {
            this.flow(level, pos, md + 1, random);
        }
    }

    // ---- BlockFluidFinite ----

    /** The parts of goo in a block; -1 where it can not be. */
    private int parts(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() ? 0 : state.is(this) ? state.getValue(LEVEL) + 1 : -1;
    }

    /** Clears what the goo washes away. The other fluids are all denser than it. */
    private boolean displace(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        boolean can = !state.is(this) && (state.is(ModBlocks.TAINT_FIBRE) || ClassicFluid.canDisplace(state));
        if (can && !state.isAir()) {
            ClassicFluid.drop(state, level, pos);
        }
        return can;
    }

    private void flow(ServerLevel level, BlockPos pos, int parts, RandomSource random) {
        int left = this.flowDown(level, pos, parts);
        if (left < 1) {
            return;
        }
        boolean changed = left != parts;
        if (left == 1) {
            if (changed) {
                level.setBlock(pos, ofParts(1), Block.UPDATE_CLIENTS);
            }
            return;
        }
        int total = left;
        int count = 1;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side);
            if (this.displace(level, next)) {
                level.setBlockAndUpdate(next, Blocks.AIR.defaultBlockState());
            }
            int there = this.parts(level, next);
            if (there >= 0 && there < left - 1) {
                count++;
                total += there;
            }
        }
        if (count == 1) {
            if (changed) {
                level.setBlock(pos, ofParts(left), Block.UPDATE_CLIENTS);
            }
            return;
        }
        int each = total / count;
        int rest = total % count;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side);
            int there = this.parts(level, next);
            if (there >= 0 && there < left - 1) {
                int then = each;
                if (rest == count || rest > 1 && random.nextInt(count - rest) != 0) {
                    then++;
                    rest--;
                }
                if (then != there) {
                    if (then == 0) {
                        level.setBlockAndUpdate(next, Blocks.AIR.defaultBlockState());
                    } else {
                        level.setBlock(next, ofParts(then), Block.UPDATE_CLIENTS);
                    }
                    level.scheduleTick(next, this, TICK_RATE);
                }
                count--;
            }
        }
        level.setBlock(pos, ofParts(rest > 0 ? each + 1 : each), Block.UPDATE_CLIENTS);
    }

    /** @return the parts that stay */
    private int flowDown(ServerLevel level, BlockPos pos, int parts) {
        BlockPos below = pos.below();
        if (level.isOutsideBuildHeight(below)) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            return 0;
        }
        int there = this.parts(level, below);
        if (there < 0 && this.displace(level, below)) {
            there = 0;
        }
        if (there < 0 || there >= 8) {
            return parts;
        }
        int sum = there + parts;
        level.setBlock(below, ofParts(Math.min(sum, 8)), Block.UPDATE_ALL);
        level.scheduleTick(below, this, TICK_RATE);
        if (sum > 8) {
            return sum - 8;
        }
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        return 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int md = state.getValue(LEVEL);
        if (random.nextInt(44) <= md) {
            FXDispatcher.INSTANCE.fluxGooBubble(pos.getX() + random.nextFloat(), pos.getY() + 0.125F * md, pos.getZ() + random.nextFloat());
        }
    }
}
