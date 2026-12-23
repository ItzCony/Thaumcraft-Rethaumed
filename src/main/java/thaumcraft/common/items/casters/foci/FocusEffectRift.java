package thaumcraft.common.items.casters.foci;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.misc.BlockHole;
import thaumcraft.common.tiles.misc.TileHole;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 FocusEffectRift: a tunnel that closes again. */
public class FocusEffectRift extends FocusEffectBase {
    public FocusEffectRift() {
        super("RIFT", "FOCUSRIFT", Aspect.ELDRITCH);
    }

    @Override
    public int getComplexity() {
        return 3 + this.getSettingValue("duration") / 2 + this.getSettingValue("depth") / 4;
    }

    @Override
    public boolean execute(HitResult target, @Nullable Trajectory trajectory, float finalPower, int num) {
        if (!(target instanceof BlockHitResult hit)) {
            return false;
        }
        if (BiomeHandler.isOuterLands(this.level())) {
            this.level().playSound(null, hit.getBlockPos(), ModSounds.WANDFAIL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            return false;
        }
        float depth = this.getSettingValue("depth") * finalPower;
        int distance = 0;
        for (BlockPos pos = hit.getBlockPos(); distance < depth; distance++) {
            BlockState state = this.level().getBlockState(pos);
            if (state.isAir() || isSolidForever(this.level(), pos, state)) {
                break;
            }
            pos = pos.relative(hit.getDirection().getOpposite());
        }
        createHole(this.level(), hit.getBlockPos(), hit.getDirection(), distance + 1, 20 * this.getSettingValue("duration"));
        return true;
    }

    private static boolean isSolidForever(Level level, BlockPos pos, BlockState state) {
        return state.is(BlockHole.BLACKLIST) || state.is(Blocks.BEDROCK) || state.is(ModBlocks.HOLE) || state.getDestroySpeed(level, pos) == -1.0F;
    }

    /**
     * Takes a block away for a while.
     *
     * @param side  from where the hole goes on, null when it does not
     * @param count how much further it goes
     * @param ticks until the block is back
     * @return whether it could be done
     */
    public static boolean createHole(Level level, BlockPos pos, @Nullable Direction side, int count, int ticks) {
        BlockState state = level.getBlockState(pos);
        if (level.isClientSide() || level.getBlockEntity(pos) != null || isSolidForever(level, pos, state) || !state.isAir() && state.canBeReplaced()) {
            return false;
        }
        if (level.setBlock(pos, ModBlocks.HOLE.get().defaultBlockState(), Block.UPDATE_ALL) && level.getBlockEntity(pos) instanceof TileHole hole) {
            hole.open(state, side, count, ticks);
        }
        return true;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {
                new NodeSetting("depth", "focus.rift.depth",
                        new NodeSetting.NodeSettingIntList(new int[] {8, 16, 24, 32}, new String[] {"8", "16", "24", "32"})),
                range("duration", "focus.common.duration", 2, 10)};
    }

    @Override
    public void onCast(Entity caster) {
        castSound(caster, SoundEvents.ENCHANTMENT_TABLE_USE, 0.2F, 0.7F);
    }

    @Override
    public void renderParticleFX(Level level, double x, double y, double z, double motionX, double motionY, double motionZ) {
        RandomSource random = level.getRandom();
        FXDispatcher.GenPart part = new FXDispatcher.GenPart();
        part.age = 16 + random.nextInt(16);
        part.partStart = 384 + random.nextInt(16);
        part.slowDown = 0.75;
        part.alpha = new float[] {1.0F, 0.0F};
        part.scale = new float[] {(float) (0.7F + random.nextGaussian() * 0.3F)};
        part.redStart = 0.25F;
        part.greenStart = 0.25F;
        part.wander = new float[] {0.01F, 0.01F, 0.01F};
        FXDispatcher.INSTANCE.drawGenericParticles(x, y, z, motionX, motionY, motionZ, part);
    }
}
