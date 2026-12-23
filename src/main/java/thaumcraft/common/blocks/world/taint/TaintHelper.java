package thaumcraft.common.blocks.world.taint;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.phys.AABB;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeed;
import thaumcraft.common.world.aura.AuraHandler;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModConfig;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModMobEffects;

/** Port of 1.12.2 TaintHelper: where the taint seeds are, and how fibres spread around them. */
public final class TaintHelper {
    private static final Map<ResourceKey<Level>, List<BlockPos>> SEEDS = new ConcurrentHashMap<>();

    public static void addTaintSeed(Level level, BlockPos pos) {
        SEEDS.computeIfAbsent(level.dimension(), key -> new CopyOnWriteArrayList<>()).add(pos);
    }

    public static void removeTaintSeed(Level level, BlockPos pos) {
        seeds(level).remove(pos);
    }

    /** 1.12 kept the seeds of one world for the next. */
    public static void onLevelUnload(ServerLevel level) {
        SEEDS.remove(level.dimension());
    }

    public static List<BlockPos> seeds(Level level) {
        return SEEDS.getOrDefault(level.dimension(), new CopyOnWriteArrayList<>());
    }

    public static boolean isNearTaintSeed(Level level, BlockPos pos) {
        double area = Math.pow(ModConfig.TAINT_SPREAD_AREA.get(), 2.0);
        for (BlockPos seed : seeds(level)) {
            if (seed.distSqr(pos) <= area) {
                if (entitiesNear(level, seed, EntityTaintSeed.class, 1.0).isEmpty()) {
                    removeTaintSeed(level, seed);
                    continue; // 1.12 gave up here, also with another seed near
                }
                return true;
            }
        }
        return false;
    }

    public static boolean isAtTaintSeedEdge(Level level, BlockPos pos) {
        double area = Math.pow(ModConfig.TAINT_SPREAD_AREA.get(), 2.0);
        double fringe = Math.pow(ModConfig.TAINT_SPREAD_AREA.get() * 0.8, 2.0);
        for (BlockPos seed : seeds(level)) {
            double distance = seed.distSqr(pos);
            if (distance < area && distance > fringe) {
                return true;
            }
        }
        return false;
    }

    /** 1.12 EntityUtils.getEntitiesInRange: a cube around the middle of the block. */
    public static <T extends Entity> List<T> entitiesNear(Level level, BlockPos pos, Class<T> type, double range) {
        return level.getEntitiesOfClass(type, AABB.ofSize(pos.getCenter(), 0.0, 0.0, 0.0).inflate(range));
    }

    // ---- what 1.12 asked the material of a block ----

    /** Material.TAINT */
    public static boolean isTaint(BlockState state) {
        return state.getBlock() instanceof ITaintBlock || state.is(ModBlocks.FLUX_GOO);
    }

    public static boolean isReplaceable(BlockState state) {
        return state.is(ModBlocks.FLUX_GOO) ? state.getValue(BlockFluxGoo.LEVEL) < 4 : state.canBeReplaced();
    }

    /** The logs of the taint are no longer in the tag, so that they can not be crafted into charcoal. */
    static boolean isWoodLog(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(ModBlocks.TAINT_LOG);
    }

    /** Material.WOOD, GOURD, CACTUS, CORAL, SPONGE. The note block still tells wood and rock apart. */
    private static boolean becomesCrust(BlockState state) {
        return state.instrument() == NoteBlockInstrument.BASS || state.is(BlockTags.CORAL_BLOCKS)
                || state.is(Blocks.RED_MUSHROOM_BLOCK) || state.is(Blocks.BROWN_MUSHROOM_BLOCK) || state.is(Blocks.MUSHROOM_STEM)
                || state.is(Blocks.PUMPKIN) || state.is(Blocks.CARVED_PUMPKIN) || state.is(Blocks.JACK_O_LANTERN) || state.is(Blocks.MELON)
                || state.is(Blocks.CACTUS) || state.is(Blocks.SPONGE) || state.is(Blocks.WET_SPONGE);
    }

    /** Material.SAND, GROUND, GRASS, CLAY; slime and the stones of silverfish were clay. */
    private static boolean becomesSoil(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_SHOVEL) && !state.is(BlockTags.SNOW)
                || state.is(Blocks.SLIME_BLOCK) || state.getBlock() instanceof InfestedBlock;
    }

    /** Material.ROCK */
    private static boolean becomesRock(BlockState state) {
        return state.instrument() == NoteBlockInstrument.BASEDRUM || state.is(Blocks.BONE_BLOCK);
    }

    /** 1.12 BlockUtils.isAdjacentToSolidBlock */
    public static boolean isAdjacentToSolidBlock(LevelReader level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            if (isSolid(level, pos, side)) {
                return true;
            }
        }
        return false;
    }

    static boolean isSolid(BlockGetter level, BlockPos pos, Direction side) {
        BlockPos next = pos.relative(side);
        return level.getBlockState(next).isFaceSturdy(level, next, side.getOpposite());
    }

    /** Whether fibres can grow in a block: it is empty or a plant, and something other than taint is there to grow on. */
    public static boolean canGrowFibre(LevelReader level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.is(BlockTags.LEAVES) && !state.liquid()
                && (state.isAir() || isReplaceable(state) || state.getBlock() instanceof VegetationBlock || state.getBlock() instanceof CactusBlock
                        || state.getBlock() instanceof SugarCaneBlock)
                && isAdjacentToSolidBlock(level, pos) && !BlockTaintFibre.isOnlyAdjacentToTaint(level, pos);
    }

    // ---- spreading ----

    public static void spreadFibres(ServerLevel level, BlockPos pos) {
        spreadFibres(level, pos, false);
    }

    /** @param ignore not left to chance, nor to the config */
    public static void spreadFibres(ServerLevel level, BlockPos pos, boolean ignore) {
        if (!ignore && ModConfig.WUSS_MODE.get()) {
            return;
        }
        RandomSource random = level.getRandom();
        float chance = 0.001F + AuraHandler.getFluxSaturation(level, pos) * 2.0F;
        float rate = ModConfig.TAINT_SPREAD_RATE.get().floatValue() / 100.0F;
        if (!ignore && random.nextFloat() > rate * chance || !isNearTaintSeed(level, pos)) {
            return;
        }
        BlockPos target = pos.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
        if (target.equals(pos)) {
            return;
        }
        BlockState state = level.getBlockState(target);
        float hardness = state.getDestroySpeed(level, target);
        if (hardness < 0.0F || hardness > 10.0F) {
            return;
        }
        if (canGrowFibre(level, target)) {
            taint(level, target, BlockTaintFibre.stateAt(level, target));
            return;
        }
        if (state.is(BlockTags.LEAVES)) {
            Direction log = random.nextFloat() < 0.6 ? touchingLog(level, target) : null;
            if (log != null) {
                level.setBlockAndUpdate(target, ModBlocks.TAINT_FEATURE.get().defaultBlockState().setValue(BlockTaintFeature.FACING, log.getOpposite()));
            } else {
                taint(level, target, BlockTaintFibre.stateAt(level, target));
            }
            return;
        }
        if (BlockTaintFibre.isHemmedByTaint(level, target) && hardness < 5.0F) {
            if (isWoodLog(state) && !isTaint(state)) {
                level.setBlockAndUpdate(target, ModBlocks.TAINT_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS,
                        state.getOptionalValue(BlockStateProperties.AXIS).orElse(Direction.Axis.Y)));
                return;
            }
            Block tainted = becomesCrust(state) ? ModBlocks.TAINT_CRUST.get()
                    : becomesSoil(state) ? ModBlocks.TAINT_SOIL.get()
                    : becomesRock(state) ? ModBlocks.TAINT_ROCK.get() : null;
            if (tainted != null) {
                taint(level, target, tainted.defaultBlockState());
                return;
            }
        }
        if ((state.is(ModBlocks.TAINT_SOIL) || state.is(ModBlocks.TAINT_ROCK)) && level.getBlockState(target.above()).isAir()
                && AuraHelper.getFlux(level, target) >= 5.0F && random.nextFloat() < rate * 0.33 && isAtTaintSeedEdge(level, target)) {
            EntityTaintSeed seed = new EntityTaintSeed(ModEntities.TAINT_SEED.get(), level);
            seed.snapTo(target.getX() + 0.5, target.getY() + 1.0, target.getZ() + 0.5, random.nextInt(360), 0.0F);
            if (seed.checkSpawnRules(level, EntitySpawnReason.MOB_SUMMONED)) {
                AuraHelper.drainFlux(level, target, 5.0F, false);
                level.addFreshEntity(seed);
            }
        }
    }

    private static Direction touchingLog(Level level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            if (level.getBlockState(pos.relative(side)).is(ModBlocks.TAINT_LOG)) {
                return side;
            }
        }
        return null;
    }

    private static void taint(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, state);
        level.blockEvent(pos, state.getBlock(), 1, 0);
        AuraHelper.drainFlux(level, pos, 0.01F, false);
    }

    /** The block event of {@link #taint}. */
    static boolean growSound(Level level, BlockPos pos, int event) {
        if (event != 1) {
            return false;
        }
        if (level.isClientSide()) {
            level.playLocalSound(pos, SoundEvents.CHORUS_FLOWER_DEATH, SoundSource.BLOCKS, 0.1F, 0.9F + level.getRandom().nextFloat() * 0.2F, false);
        }
        return true;
    }

    /** Whoever walks on the taint catches it now and then. */
    static void walkOn(Level level, Entity entity, int chance) {
        if (!level.isClientSide() && entity instanceof LivingEntity living && !living.isInvertedHealAndHarm() && level.getRandom().nextInt(chance) == 0) {
            living.addEffect(new MobEffectInstance(ModMobEffects.FLUX_TAINT, 200, 0, false, true));
        }
    }

    private TaintHelper() {}
}
