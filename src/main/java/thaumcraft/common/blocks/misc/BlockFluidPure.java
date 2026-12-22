package thaumcraft.common.blocks.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.api.capabilities.PlayerWarp;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.init.ModFluids;
import thaumcraft.init.ModMobEffects;

/** Port of 1.12.2 BlockFluidPure: a bath in it keeps warp away for a while, the shorter the more permanent warp there is. */
public class BlockFluidPure extends BlockFluid {
    public BlockFluidPure(Properties properties) {
        super(ModFluids.PURIFYING_FLUID.get(), properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        super.entityInside(state, level, pos, entity, effectApplier, isPrecise);
        // the block may be gone by now: a player is in two of them at once
        if (!level.isClientSide() && level.getBlockState(pos).is(this) && level.getFluidState(pos).isSource()
                && entity instanceof Player player && !player.hasEffect(ModMobEffects.WARP_WARD)) {
            int warp = ThaumcraftCapabilities.getWarp(player).get(PlayerWarp.WarpType.PERMANENT);
            int divisor = Math.max(1, (int) Math.sqrt(warp));
            player.addEffect(new MobEffectInstance(ModMobEffects.WARP_WARD, Math.min(32_000, 200_000 / divisor), 0, true, true));
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) == 0) {
            FXDispatcher.INSTANCE.pureBubble(pos.getX() + random.nextFloat(), pos.getY() + 0.125F * state.getFluidState().getAmount(),
                    pos.getZ() + random.nextFloat());
        }
        pop(level, pos, 0.5, random);
    }
}
