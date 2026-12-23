package thaumcraft.common.entities.monster.mods;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.camel.Camel;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.common.entities.monster.tainted.EntityTaintCrawler;
import thaumcraft.common.lib.events.WarpEvents;
import thaumcraft.init.ModAttachments;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 ChampionModifier with its effects: what is special about a champion. Their order is what is saved with the mob. */
public enum ChampionModifier {
    BOLD("bold"),
    SPINED("spine"),
    ARMORED("armor"),
    MIGHTY("mighty"),
    GRIM("grim"),
    WARDED("warded"),
    WARPED("warp"),
    UNDYING("undying"),
    FIERY("fiery"),
    SICKLY("sickly"),
    VENOMOUS("venomous"),
    VAMPIRIC("vampiric"),
    INFESTED("infested"),
    TAINTED("tainted");

    /** Of a mob that has not entered the world yet. */
    public static final int UNDECIDED = -2;
    public static final int NONE = -1;
    /** What is left of a hit on {@link #ARMORED}. */
    public static final float ARMOR = 19.0F / 25.0F;
    private static final float CHANCE = 0.4F;

    private final String name;

    ChampionModifier(String name) {
        this.name = name;
    }

    /** 1.12 had no word for a tainted one in most languages. */
    public Component getName() {
        return Component.translatableWithFallback("champion.mod." + this.name, "Tainted");
    }

    public static int number(Entity mob) {
        Integer number = mob.getExistingDataOrNull(ModAttachments.CHAMPION);
        return number == null ? UNDECIDED : number;
    }

    public static @Nullable ChampionModifier of(Entity mob) {
        int number = number(mob);
        return number >= 0 && number < values().length ? values()[number] : null;
    }

    /** All the time. */
    public void tick(LivingEntity boss) {
        switch (this) {
            case WARDED -> {
                if (boss.invulnerableTime <= 0 && boss.tickCount % 25 == 0 && boss.getAbsorptionAmount() < ward(boss)) {
                    boss.setAbsorptionAmount(boss.getAbsorptionAmount() + 1.0F);
                }
            }
            case UNDYING -> {
                if (boss.tickCount % 20 == 0) {
                    boss.heal(1.0F);
                }
            }
            case TAINTED -> {
                // it lost the thoughts that end these, see EntityUtils.resetAI
                boss.getBrain().eraseMemory(MemoryModuleType.PLAY_DEAD_TICKS);
                if (boss instanceof Armadillo armadillo && armadillo.isScared()) {
                    armadillo.rollOut();
                } else if (boss instanceof Camel camel && camel.isCamelSitting()) {
                    camel.standUp();
                }
            }
            default -> {}
        }
    }

    /** The absorption that {@link #WARDED} grows back: half its health. */
    public static int ward(LivingEntity boss) {
        return (int) boss.getAttributeBaseValue(Attributes.MAX_HEALTH) / 2;
    }

    /** When something hurts it. */
    public void onHurt(ServerLevel level, LivingEntity boss, LivingEntity attacker, DamageSource source) {
        switch (this) {
            case SPINED -> {
                if (!source.is(DamageTypes.THORNS)) {
                    attacker.hurtServer(level, boss.damageSources().thorns(boss), 1 + boss.getRandom().nextInt(3));
                    attacker.playSound(SoundEvents.THORNS_HIT, 0.5F, 1.0F);
                }
            }
            case INFESTED -> {
                if (boss.getRandom().nextFloat() < CHANCE) {
                    EntityTaintCrawler crawler = new EntityTaintCrawler(ModEntities.TAINT_CRAWLER.get(), level);
                    crawler.snapTo(boss.getX(), boss.getY(0.5), boss.getZ(), boss.getRandom().nextFloat() * 360.0F, 0.0F);
                    level.addFreshEntity(crawler);
                    boss.playSound(ModSounds.GORE.get(), 0.5F, 1.0F);
                }
            }
            default -> {}
        }
    }

    /** When it hurts something. */
    public void onAttack(LivingEntity boss, LivingEntity target, float damage) {
        float roll = boss.getRandom().nextFloat();
        switch (this) {
            case GRIM -> afflict(roll, target, new MobEffectInstance(MobEffects.WITHER, 200));
            case SICKLY -> afflict(roll, target, new MobEffectInstance(MobEffects.HUNGER, 500));
            case VENOMOUS -> afflict(roll, target, new MobEffectInstance(MobEffects.POISON, 100));
            case WARPED -> {
                if (roll < 0.33F && target instanceof ServerPlayer player) {
                    WarpEvents.addWarp(player, WarpType.TEMPORARY, 1 + boss.getRandom().nextInt(3));
                }
            }
            case FIERY -> {
                if (roll < CHANCE) {
                    target.igniteForSeconds(4.0F);
                }
            }
            case VAMPIRIC -> boss.heal(Math.max(2.0F, damage / 2.0F));
            default -> {}
        }
    }

    private static void afflict(float roll, LivingEntity target, MobEffectInstance effect) {
        if (roll < CHANCE) {
            target.addEffect(effect);
        }
    }
}
