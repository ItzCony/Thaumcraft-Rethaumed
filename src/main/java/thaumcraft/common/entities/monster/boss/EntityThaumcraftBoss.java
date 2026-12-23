package thaumcraft.common.entities.monster.boss;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 EntityThaumcraftBoss: heals, remembers who hurt it how much, and a hard hit only makes it furious. */
public abstract class EntityThaumcraftBoss extends Monster {
    private static final EntityDataAccessor<Integer> AGGRO = SynchedEntityData.defineId(EntityThaumcraftBoss.class, EntityDataSerializers.INT);
    /** The most that a single hit does. */
    static final float MAX_DAMAGE = 35.0F;
    /** For how long such a hit makes it furious. */
    static final int ANGER = 200;
    private final ServerBossEvent bossEvent = new ServerBossEvent(Mth.createInsecureUUID(this.random), this.getDisplayName(),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    /** Damage done to it, by entity id. */
    private final Map<Integer, Integer> aggro = new HashMap<>();
    /** Nothing hurts it before this is over. */
    protected int spawnTimer;

    protected EntityThaumcraftBoss(EntityType<? extends EntityThaumcraftBoss> type, Level level) {
        super(type, level);
        this.xpReward = 50;
        this.bossEvent.setDarkenScreen(true);
    }

    protected static AttributeSupplier.Builder createBossAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 0.95).add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(AGGRO, 0);
    }

    public int getAnger() {
        return this.entityData.get(AGGRO);
    }

    public void setAnger(int anger) {
        this.entityData.set(AGGRO, anger);
    }

    /** 1.12 generateName: only a champion has a name of its own. There its key was wrong, and the key was all one saw. */
    public abstract Component getChampionName(Component modifier);

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData groupData) {
        this.setHomeTo(this.blockPosition(), 24);
        this.bossEvent.setName(this.getDisplayName());
        return groupData;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (this.spawnTimer == 0) {
            super.customServerAiStep(level);
        }
        if (this.getTarget() != null && !this.getTarget().isAlive()) {
            this.setTarget(null);
        }
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.spawnTimer > 0) {
            this.spawnTimer--;
        }
        if (this.getAnger() > 0) {
            this.setAnger(this.getAnger() - 1);
        }
        if (this.level().isClientSide()) {
            if (this.getAnger() > 0) {
                showAnger(this);
            }
        } else {
            if (this.tickCount % 30 == 0) {
                this.heal(1.0F);
            }
            if (this.getTarget() != null && this.tickCount % 20 == 0) {
                this.chooseTarget(this.getTarget());
            }
        }
    }

    /** sic: 1.12 looks up the one it found before, not the one it looks at, and compares damage with an id. */
    private void chooseTarget(LivingEntity target) {
        List<Integer> gone = new ArrayList<>();
        int players = 0;
        int chosen = target.getId();
        int least = this.aggro.getOrDefault(chosen, 0);
        int most = least;
        Entity found = null;
        for (Map.Entry<Integer, Integer> entry : this.aggro.entrySet()) {
            int damage = entry.getValue();
            if (damage > least + 25 && damage > least * 1.1 && damage > most) {
                found = this.level().getEntity(chosen);
                if (found != null && !found.isRemoved() && this.distanceToSqr(found) <= 16384.0) {
                    chosen = entry.getKey();
                    most = chosen;
                    if (found instanceof Player) {
                        players++;
                    }
                } else {
                    gone.add(entry.getKey());
                }
            }
        }
        gone.forEach(this.aggro::remove);
        if (found instanceof LivingEntity living && chosen != target.getId()) {
            this.setTarget(living);
        }
        this.growFor(players - 1);
    }

    /** 50 more health and half a point of damage for each player after the first, five at most. */
    private void growFor(int others) {
        float before = this.getMaxHealth();
        AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH);
        AttributeInstance damage = this.getAttribute(Attributes.ATTACK_DAMAGE);
        for (int i = 0; i < 5; i++) {
            Identifier id = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "boss_buff_" + (i + 1));
            health.removeModifier(id);
            damage.removeModifier(id);
            if (i < others) {
                health.addPermanentModifier(new AttributeModifier(id, 50.0, AttributeModifier.Operation.ADD_VALUE));
                damage.addPermanentModifier(new AttributeModifier(id, 0.5, AttributeModifier.Operation.ADD_VALUE));
            }
        }
        if (this.getMaxHealth() != before) {
            this.setHealth(this.getHealth() * this.getMaxHealth() / before);
        }
    }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return super.isInvulnerableTo(level, source) || this.spawnTimer > 0;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (source.getEntity() instanceof LivingEntity attacker) {
            this.aggro.merge(attacker.getId(), (int) damage, Integer::sum);
        }
        if (damage > MAX_DAMAGE && this.getAnger() == 0) {
            enrage(this, source, damage);
            this.setAnger(ANGER);
        }
        return super.hurtServer(level, source, Math.min(damage, MAX_DAMAGE));
    }

    static void enrage(Mob boss, DamageSource source, float damage) {
        boss.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, (int) (damage / 15.0F)));
        boss.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, (int) (damage / 10.0F)));
        boss.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, (int) (damage / 40.0F)));
        if (source.getEntity() instanceof Player player) {
            player.sendOverlayMessage(Component.empty().append(boss.getName()).append(" ").append(Component.translatable("tc.boss.enrage")));
        }
    }

    static void showAnger(Mob boss) {
        RandomSource random = boss.getRandom();
        if (random.nextInt(15) == 0) {
            boss.level().addParticle(ParticleTypes.ANGRY_VILLAGER, boss.getRandomX(0.5), boss.getY() + boss.getBbHeight() + random.nextFloat() * 0.5,
                    boss.getRandomZ(0.5), random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        EntityUtils.dropSpecialItem(this, level, new ItemStack(ModItems.PRIMORDIAL_PEARL.get()), this.getBbHeight() / 2.0F);
        this.dropLootBag(level);
    }

    protected final void dropLootBag(ServerLevel level) {
        this.spawnAtLocation(level, new ItemStack(ModItems.LOOT_BAG_RARE.get()), 1.5F);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return super.isPushable() && !this.isInvulnerable() && this.spawnTimer <= 0;
    }

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 speedMultiplier) {}

    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }
}
