package thaumcraft.common.blocks.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import thaumcraft.Thaumcraft;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.init.ModFluids;

/** Port of 1.12.2 BlockFluidDeath: dissolves the living, who may leave vis crystals behind (see EntityEvents). */
public class BlockFluidDeath extends BlockFluid {
    /** 1.12 DamageSourceThaumcraft.dissolve. */
    public static final ResourceKey<DamageType> DISSOLVE =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "dissolve"));

    public BlockFluidDeath(Properties properties) {
        super(ModFluids.LIQUID_DEATH.get(), properties);
    }

    /** 4 for a source, one less for each block it has flowed. */
    private static int quanta(BlockState state) {
        return state.getFluidState().getAmount() / 2;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        super.entityInside(state, level, pos, entity, effectApplier, isPrecise);
        if (level instanceof ServerLevel server && entity instanceof LivingEntity) {
            entity.hurtServer(server, level.damageSources().source(DISSOLVE), quanta(state) + 1);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(20) == 0) {
            FXDispatcher.INSTANCE.slimyBubble(pos.getX() + random.nextFloat(), pos.getY() + 0.1F + 0.225F * quanta(state),
                    pos.getZ() + random.nextFloat(), 0.075F + random.nextFloat() * 0.075F);
        }
        pop(level, pos, 0.0, random);
    }
}
