package thaumcraft.common.lib.potions;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.init.ModMobEffects;

/** Port of the 1.12.2 potions that warp brings and that do something every now and then. */
public class WarpPotion extends MobEffect {
    /** What happens to the one who has it. */
    @FunctionalInterface
    public interface Action {
        void run(ServerLevel level, LivingEntity target, int amplifier);
    }

    private final int interval;
    private final Action action;

    public WarpPotion(int color, int interval, Action action) {
        super(MobEffectCategory.HARMFUL, color);
        this.interval = interval;
        this.action = action;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tickCount, int amplification) {
        return tickCount % this.interval == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplification) {
        this.action.run(level, mob, amplification);
        return true;
    }

    public static void unnaturalHunger(ServerLevel level, LivingEntity target, int amplifier) {
        if (target instanceof Player player) {
            player.causeFoodExhaustion(0.025F * (amplifier + 1));
        }
    }

    public static void sunScorned(ServerLevel level, LivingEntity target, int amplifier) {
        float light = target.getLightLevelDependentMagicValue();
        if (light > 0.5F && level.getRandom().nextFloat() * 30.0F < (light - 0.4F) * 2.0F && level.canSeeSky(target.blockPosition())) {
            target.igniteForSeconds(4.0F);
        } else if (light < 0.25F && level.getRandom().nextFloat() > light * 2.0F) {
            target.heal(1.0F);
        }
    }

    /** The Flux Phage jumps to others, weaker each time, until it is a mere Flux Flu. */
    public static void infectiousVisExhaust(ServerLevel level, LivingEntity target, int amplifier) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(4.0))) {
            if (!e.hasEffect(ModMobEffects.INFECTIOUS_VIS_EXHAUST)) {
                e.addEffect(amplifier > 0
                        ? new MobEffectInstance(ModMobEffects.INFECTIOUS_VIS_EXHAUST, 6000, amplifier - 1, false, true)
                        : new MobEffectInstance(ModMobEffects.VIS_EXHAUST, 6000, 0, false, true));
            }
        }
    }

    public static void thaumarhia(ServerLevel level, LivingEntity target, int amplifier) {
        BlockPos pos = target.blockPosition();
        if (level.getRandom().nextInt(15) == 0 && level.isEmptyBlock(pos)) {
            // shortcut: 1.12 left a full block of flux goo, which evaporates into about 8 flux; place it once it is ported
            AuraHelper.polluteAura(level, pos, 8.0F, true);
        }
    }
}
