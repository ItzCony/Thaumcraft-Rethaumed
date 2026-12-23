package thaumcraft.common.entities.monster;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.InteractGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveThroughVillageGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusMediumRoot;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.common.container.ContainerPech;
import thaumcraft.common.entities.ai.pech.AIPechItemEntityGoto;
import thaumcraft.common.entities.ai.pech.AIPechTradePlayer;
import thaumcraft.common.items.casters.foci.FocusEffectAir;
import thaumcraft.common.items.casters.foci.FocusEffectCurse;
import thaumcraft.common.items.casters.foci.FocusEffectEarth;
import thaumcraft.common.items.casters.foci.FocusEffectFire;
import thaumcraft.common.items.casters.foci.FocusEffectFlux;
import thaumcraft.common.items.casters.foci.FocusMediumProjectile;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityPech: a collector with a big pack. Whoever gives it something precious can trade with it, whoever hits it has them all to fight. */
public class EntityPech extends Monster implements RangedAttackMob {
    public static final int FORAGER = 0;
    public static final int MAGE = 1;
    public static final int STALKER = 2;
    private static final EntityDataAccessor<Integer> TYPE = SynchedEntityData.defineId(EntityPech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ANGER = SynchedEntityData.defineId(EntityPech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TAMED = SynchedEntityData.defineId(EntityPech.class, EntityDataSerializers.BOOLEAN);
    private static final byte MUMBLES = 16;
    private static final byte SPEAKS = 17;
    private static final byte HAPPY = 18;
    private static final byte ANGRY = 19;

    /** What it carries in the pack. */
    public final SimpleContainer loot = new SimpleContainer(9);
    public boolean trading;
    /** How much its jaw moves, on the client. */
    public float mumble;
    private int chargeCount;
    private final Goal arrowAttack = new RangedAttackGoal(this, 0.6, 20, 50, 15.0F);
    private final Goal meleeAttack = new MeleeAttackGoal(this, 0.6, false);
    private final Goal avoidPlayer = new AvoidEntityGoal<>(this, Player.class, 8.0F, 0.5, 0.6);

    public EntityPech(EntityType<? extends EntityPech> type, Level level) {
        super(type, level);
        this.xpReward = 8;
        this.setDropChance(EquipmentSlot.MAINHAND, 0.2F);
        this.setDropChance(EquipmentSlot.OFFHAND, 0.2F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.5).add(Attributes.ARMOR, 2.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new AIPechTradePlayer(this));
        this.goalSelector.addGoal(3, new AIPechItemEntityGoto(this));
        this.goalSelector.addGoal(5, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(6, new MoveTowardsRestrictionGoal(this, 0.5));
        this.goalSelector.addGoal(6, new MoveThroughVillageGoal(this, 1.0, false, 4, () -> false));
        this.goalSelector.addGoal(9, new RandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(9, new InteractGoal(this, Player.class, 3.0F, 1.0F));
        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F));
        this.goalSelector.addGoal(11, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return EntityPech.this.getAnger() != 0 && super.canUse();
            }
        });
    }

    private void setCombatTask() {
        if (this.level().isClientSide()) {
            return;
        }
        this.goalSelector.removeGoal(this.meleeAttack);
        this.goalSelector.removeGoal(this.arrowAttack);
        this.goalSelector.addGoal(2, this.getMainHandItem().is(Items.BOW) || this.getMainHandItem().is(ModItems.PECH_WAND) ? this.arrowAttack : this.meleeAttack);
        if (this.isTamed()) {
            this.goalSelector.removeGoal(this.avoidPlayer);
        } else {
            this.goalSelector.addGoal(4, this.avoidPlayer);
        }
    }

    @Override
    public void onEquipItem(EquipmentSlot slot, ItemStack oldStack, ItemStack stack) {
        super.onEquipItem(slot, oldStack, stack);
        if (slot == EquipmentSlot.MAINHAND) {
            this.setCombatTask();
        }
    }

    private void castAt(LivingEntity target) {
        FocusMediumRoot root = new FocusMediumRoot();
        root.setupFromCasterToTarget(this, target, this.distanceTo(target) / 6.0F);
        FocusMediumProjectile projectile = new FocusMediumProjectile();
        projectile.getSetting("speed").setValue(2);
        FocusPackage pack = new FocusPackage(this);
        pack.addNode(root);
        pack.addNode(projectile);
        if (this.random.nextBoolean()) {
            pack.addNode(this.random.nextBoolean() ? new FocusEffectCurse() : new FocusEffectFlux());
        } else if (this.random.nextBoolean()) {
            pack.addNode(new FocusEffectEarth());
        } else {
            pack.addNode(this.random.nextBoolean() ? new FocusEffectAir() : new FocusEffectFire());
        }
        FocusEngine.castFocusPackage(this, pack, true);
        this.swing(InteractionHand.MAIN_HAND);
    }

    /** One arrow in five is poisoned. */
    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (this.getPechType() == MAGE) {
            this.castAt(target);
            return;
        }
        if (this.getPechType() != STALKER || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack bow = this.getMainHandItem();
        ItemStack ammunition = new ItemStack(Items.ARROW);
        if (this.random.nextFloat() < 0.2) {
            ammunition = new ItemStack(Items.TIPPED_ARROW);
            ammunition.set(DataComponents.POTION_CONTENTS, PotionContents.EMPTY.withEffectAdded(new MobEffectInstance(MobEffects.POISON, 40)));
            ammunition.set(DataComponents.POTION_DURATION_SCALE, 1.0F);
        }
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, ammunition, power, bow);
        double x = target.getX() - this.getX();
        double y = target.getY(1.0 / 3.0) - arrow.getY();
        double z = target.getZ() - this.getZ();
        Projectile.spawnProjectileUsingShoot(arrow, level, ammunition, x, y + Math.sqrt(x * x + z * z) * 0.2, z, 1.6F, 14 - level.getDifficulty().getId() * 4);
        this.playSound(SoundEvents.ARROW_SHOOT, 1.0F, 1.0F / (this.random.nextFloat() * 0.4F + 0.8F));
    }

    // ------------------------------------------------------------------ data

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(TYPE, FORAGER);
        entityData.define(ANGER, 0);
        entityData.define(TAMED, false);
    }

    public int getPechType() {
        return this.entityData.get(TYPE);
    }

    public void setPechType(int type) {
        this.entityData.set(TYPE, type);
    }

    /** For how many ticks it is still angry. */
    public int getAnger() {
        return this.entityData.get(ANGER);
    }

    public void setAnger(int anger) {
        this.entityData.set(ANGER, anger);
    }

    public boolean isTamed() {
        return this.entityData.get(TAMED);
    }

    public void setTamed(boolean tamed) {
        this.entityData.set(TAMED, tamed);
        this.setCombatTask();
    }

    @Override
    protected Component getTypeName() {
        int type = this.getPechType();
        return type == FORAGER ? super.getTypeName() : Component.translatable(this.getType().getDescriptionId() + "." + type);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putByte("PechType", (byte) this.getPechType());
        output.putShort("Anger", (short) this.getAnger());
        output.putBoolean("Tamed", this.isTamed());
        ContainerHelper.saveAllItems(output, this.loot.getItems());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setPechType(input.getByteOr("PechType", (byte) FORAGER));
        this.setAnger(input.getShortOr("Anger", (short) 0));
        this.loot.clearContent();
        ContainerHelper.loadAllItems(input, this.loot.getItems());
        this.setTamed(input.getBooleanOr("Tamed", false));
    }

    // ------------------------------------------------------------------ spawning

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        super.populateDefaultEquipmentSlots(random, difficulty);
        ItemStack held = switch (random.nextInt(20)) {
            case 0, 12 -> new ItemStack(ModItems.PECH_WAND.get());
            case 1 -> new ItemStack(Items.STONE_SWORD);
            case 2, 4, 10, 11, 13 -> new ItemStack(Items.BOW);
            case 3 -> new ItemStack(Items.STONE_AXE);
            case 5 -> new ItemStack(Items.IRON_SWORD);
            case 6 -> new ItemStack(Items.IRON_AXE);
            case 7 -> new ItemStack(Items.FISHING_ROD);
            case 8 -> new ItemStack(Items.STONE_PICKAXE);
            case 9 -> new ItemStack(Items.IRON_PICKAXE);
            default -> ItemStack.EMPTY;
        };
        if (!held.isEmpty()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, held);
        }
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData groupData) {
        RandomSource random = level.getRandom();
        this.populateDefaultEquipmentSlots(random, difficulty);
        ItemStack held = this.getMainHandItem();
        if (held.is(ModItems.PECH_WAND)) {
            this.setPechType(MAGE);
            this.setDropChance(EquipmentSlot.MAINHAND, 0.1F);
        } else if (!held.isEmpty()) {
            if (held.is(Items.BOW)) {
                this.setPechType(STALKER);
            }
            this.populateDefaultEquipmentEnchantments(level, random, difficulty);
        }
        this.setCanPickUpLoot(random.nextFloat() < 0.75F * difficulty.getSpecialMultiplier());
        this.setCombatTask();
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
        Holder<Biome> biome = level.getBiome(this.blockPosition());
        return level.getEntitiesOfClass(EntityPech.class, this.getBoundingBox().inflate(16.0)).size() < 4
                && (this.level().dimension() == Level.OVERWORLD || biome.is(BiomeHandler.MAGICAL_FOREST) || biome.is(BiomeHandler.EERIE))
                && biome.is(Tags.Biomes.IS_MAGICAL) && super.checkSpawnRules(level, reason);
    }

    /** A full pack is not to be lost. */
    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return this.loot.getItems().stream().filter(stack -> !stack.isEmpty()).count() < 5;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        for (ItemStack stack : this.loot.getItems()) {
            if (!stack.isEmpty() && this.random.nextFloat() < 0.33F) {
                this.spawnAtLocation(level, stack.copy(), 1.5F);
            }
        }
        super.dropCustomDeathLoot(level, source, killedByPlayer);
    }

    // ------------------------------------------------------------------ mood

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case MUMBLES -> this.mumble = (float) Math.PI;
            case SPEAKS -> this.mumble = (float) (Math.PI * 2);
            case HAPPY -> this.moodParticles(ParticleTypes.HAPPY_VILLAGER, 5);
            case ANGRY -> {
                this.moodParticles(ParticleTypes.ANGRY_VILLAGER, 5);
                this.mumble = (float) (Math.PI * 2);
            }
            default -> super.handleEntityEvent(id);
        }
    }

    private void moodParticles(ParticleOptions particle, int amount) {
        for (int i = 0; i < amount; i++) {
            this.level().addParticle(particle, this.getX() + this.random.nextFloat() * this.getBbWidth() * 2.0F - this.getBbWidth(),
                    this.getY() + 0.5 + this.random.nextFloat() * this.getBbHeight(),
                    this.getZ() + this.random.nextFloat() * this.getBbWidth() * 2.0F - this.getBbWidth(),
                    this.random.nextGaussian() * 0.02, this.random.nextGaussian() * 0.02, this.random.nextGaussian() * 0.02);
        }
    }

    @Override
    public void tick() {
        if (this.level().isClientSide()) {
            this.mumble *= 0.75F;
            if (this.random.nextInt(15) == 0 && this.getAnger() > 0) {
                this.moodParticles(ParticleTypes.ANGRY_VILLAGER, 1);
            }
            if (this.random.nextInt(25) == 0 && this.isTamed()) {
                this.moodParticles(ParticleTypes.HAPPY_VILLAGER, 1);
            }
        } else if (this.getAnger() > 0) {
            this.setAnger(this.getAnger() - 1);
            if (this.getAnger() > 0 && this.getTarget() != null) {
                if (this.chargeCount > 0) {
                    this.chargeCount--;
                }
                if (this.chargeCount == 0) {
                    this.chargeCount = 100;
                    this.playSound(ModSounds.PECH_CHARGE.get(), this.getSoundVolume(), this.getVoicePitch());
                }
                this.level().broadcastEntityEvent(this, SPEAKS);
            }
        }
        super.tick();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.tickCount % 40 == 0) {
            this.heal(1.0F);
        }
    }

    private void becomeAngryAt(Player player) {
        if (player.isCreative()) {
            return;
        }
        if (this.getAnger() <= 0) {
            this.level().broadcastEntityEvent(this, ANGRY);
            this.playSound(ModSounds.PECH_CHARGE.get(), this.getSoundVolume(), this.getVoicePitch());
        }
        this.setTarget(player);
        this.setAnger(400 + this.random.nextInt(400));
        this.setTamed(false);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isInvulnerableTo(level, source)) {
            return false;
        }
        if (source.getEntity() instanceof Player player) {
            for (EntityPech other : level.getEntitiesOfClass(EntityPech.class, this.getBoundingBox().inflate(32.0, 16.0, 32.0))) {
                other.becomeAngryAt(player);
            }
        }
        return super.hurtServer(level, source, damage);
    }

    /** They chatter when they meet. */
    @Override
    public void playAmbientSound() {
        if (!this.level().isClientSide()) {
            List<EntityPech> others = this.random.nextInt(3) != 0 ? List.of()
                    : this.level().getEntitiesOfClass(EntityPech.class, this.getBoundingBox().inflate(4.0, 2.0, 4.0), other -> other != this);
            if (!others.isEmpty()) {
                this.level().broadcastEntityEvent(this, SPEAKS);
                this.playSound(ModSounds.PECH_TRADE.get(), this.getSoundVolume(), this.getVoicePitch());
                return;
            }
            this.level().broadcastEntityEvent(this, MUMBLES);
        }
        super.playAmbientSound();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 120;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.PECH_IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.PECH_HIT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.PECH_DEATH.get();
    }

    // ------------------------------------------------------------------ trade

    /** How much it gives for an item: half of the desire in it, and more for a pearl. */
    public static int getValue(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.is(Items.ENDER_PEARL)) {
            return 15;
        }
        AspectList aspects = AspectHelper.getObjectAspects(stack);
        return aspects == null ? 0 : Math.min(32, aspects.getAmount(Aspect.DESIRE) / 2);
    }

    public static boolean isValued(ItemStack stack) {
        return getValue(stack) > 0;
    }

    public boolean canPickup(ItemStack stack) {
        if (!this.isTamed() && stack.is(Items.ENDER_PEARL)) {
            return true;
        }
        return this.loot.getItems().stream().anyMatch(held -> held.isEmpty()
                || ItemStack.isSameItemSameComponents(held, stack) && held.getCount() + stack.getCount() <= held.getMaxStackSize());
    }

    /** @return what is left */
    public ItemStack pickupItem(ItemStack stack) {
        if (this.isTamed() || !isValued(stack)) {
            return this.loot.addItem(stack);
        }
        if (this.random.nextInt(10) < getValue(stack)) {
            this.setTamed(true);
            this.level().broadcastEntityEvent(this, HAPPY);
        }
        stack.shrink(1);
        return stack;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.isShiftKeyDown() || player.getItemInHand(hand).is(Items.NAME_TAG)) {
            return InteractionResult.PASS;
        }
        if (!this.isTamed()) {
            return super.mobInteract(player, hand);
        }
        if (!this.level().isClientSide()) {
            player.openMenu(new SimpleMenuProvider((id, inventory, _) -> new ContainerPech(id, inventory, this), this.getDisplayName()),
                    buffer -> buffer.writeVarInt(this.getId()));
        }
        return InteractionResult.SUCCESS;
    }
}
