package thaumcraft.common.blocks.world.taint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.entities.EntityFallingTaint;
import thaumcraft.common.entities.monster.tainted.EntityTaintSwarm;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModEntities;

/** Port of 1.12.2 BlockTaint: crust, which falls, soil, rock, which spreads, and geysers, which pollute the aura and send swarms. */
public class BlockTaint extends Block implements ITaintBlock {
    public BlockTaint(Properties properties) {
        super(properties);
    }

    @Override
    public void die(Level level, BlockPos pos, BlockState state) {
        Block left = this == ModBlocks.TAINT_ROCK.get() ? ModBlocks.STONE_POROUS.get()
                : this == ModBlocks.TAINT_SOIL.get() ? Blocks.DIRT : ModBlocks.FLUX_GOO.get();
        level.setBlockAndUpdate(pos, left.defaultBlockState());
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!TaintHelper.isNearTaintSeed(level, pos) && random.nextInt(10) == 0) {
            this.die(level, pos, state);
        } else if (this == ModBlocks.TAINT_ROCK.get()) {
            TaintHelper.spreadFibres(level, pos);
        } else if (this == ModBlocks.TAINT_CRUST.get()) {
            if (!this.tryToFall(level, pos, pos) && level.getBlockState(pos.above()).isAir()) {
                Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                for (int a = 1; a < 4; a++) {
                    if (!level.getBlockState(pos.relative(side).below(a)).isAir() || !level.getBlockState(pos.below(a)).is(this)) {
                        return;
                    }
                }
                this.tryToFall(level, pos, pos.relative(side));
            }
        } else if (this == ModBlocks.TAINT_GEYSER.get()) {
            if (level.getRandom().nextFloat() < 0.2 && level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 32.0)
                    && TaintHelper.entitiesNear(level, pos, EntityTaintSwarm.class, 32.0).isEmpty()) {
                EntityTaintSwarm swarm = new EntityTaintSwarm(ModEntities.TAINT_SWARM.get(), level);
                swarm.snapTo(pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5, level.getRandom().nextInt(360), 0.0F);
                level.addFreshEntity(swarm);
            } else if (AuraHelper.getFlux(level, pos) < 2.0F) {
                AuraHelper.polluteAura(level, pos, 0.25F, true);
            }
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        TaintHelper.walkOn(level, entity, 250);
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int event, int value) {
        return TaintHelper.growSound(level, pos, event);
    }

    public static boolean canFallBelow(Level level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (TaintHelper.isWoodLog(level.getBlockState(near))) {
                return false;
            }
        }
        BlockState state = level.getBlockState(pos);
        // goo of 5 to 8 parts holds it up; water and lava can be replaced
        return state.isAir() || TaintHelper.isReplaceable(state);
    }

    /** @param to where it falls from: it may slide off to the side first */
    private boolean tryToFall(ServerLevel level, BlockPos pos, BlockPos to) {
        if (!BlockTaintFibre.isOnlyAdjacentToTaint(level, pos) || !canFallBelow(level, to.below()) || to.getY() < level.getMinY()) {
            return false;
        }
        if (level.hasChunksAt(to.offset(-32, -32, -32), to.offset(32, 32, 32))) {
            level.addFreshEntity(new EntityFallingTaint(level, to.getX() + 0.5, to.getY() + 0.5, to.getZ() + 0.5, level.getBlockState(pos), pos));
            return true;
        }
        level.removeBlock(pos, false);
        while (canFallBelow(level, to.below()) && to.getY() > level.getMinY()) {
            to = to.below();
        }
        if (to.getY() > level.getMinY()) {
            level.setBlockAndUpdate(to, ModBlocks.TAINT_CRUST.get().defaultBlockState());
        }
        return false;
    }
}
