package thaumcraft.common.lib.potions;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import thaumcraft.Thaumcraft;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.common.entities.monster.mods.ChampionModifier;

/** Port of 1.12.2 PotionFluxTaint: hurts the living through armor, and heals the mobs of the taint. */
public class PotionFluxTaint extends MobEffect {
    /** 1.12 DamageSourceThaumcraft.taint */
    public static final ResourceKey<DamageType> TAINT_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "taint"));

    public PotionFluxTaint() {
        super(MobEffectCategory.HARMFUL, 6697847);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplification) {
        if (mob instanceof ITaintedMob || ChampionModifier.of(mob) == ChampionModifier.TAINTED) {
            mob.heal(1.0F);
        } else if (!mob.isInvertedHealAndHarm()) {
            mob.hurtServer(level, new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(TAINT_DAMAGE)), 1.0F);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tickCount, int amplification) {
        int interval = 40 >> amplification;
        return interval == 0 || tickCount % interval == 0;
    }
}
