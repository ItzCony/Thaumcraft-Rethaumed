package thaumcraft.common.golems;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.api.golems.IGolemProperties;
import thaumcraft.api.golems.parts.GolemPart;
import thaumcraft.api.golems.seals.ISealEntity;
import thaumcraft.api.golems.tasks.Task;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.entities.construct.EntityOwnedConstruct;
import thaumcraft.common.golems.ai.AIFollowOwner;
import thaumcraft.common.golems.ai.AIGotoBlock;
import thaumcraft.common.golems.ai.AIGotoEntity;
import thaumcraft.common.golems.ai.AIGotoHome;
import thaumcraft.common.golems.ai.AIOwnerHurtByTarget;
import thaumcraft.common.golems.ai.AIOwnerHurtTarget;
import thaumcraft.common.golems.ai.PathNavigateGolemAir;
import thaumcraft.init.ModConfig;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;
import thaumcraft.mixin.LivingEntityAccessor;

/** Port of 1.12.2 EntityThaumcraftGolem. */
public class EntityThaumcraftGolem extends EntityOwnedConstruct implements IGolemAPI, RangedAttackMob {
    private static final EntityDataAccessor<Long> PROPS = SynchedEntityData.defineId(EntityThaumcraftGolem.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Byte> COLOR = SynchedEntityData.defineId(EntityThaumcraftGolem.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(EntityThaumcraftGolem.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> CLIMBING = SynchedEntityData.defineId(EntityThaumcraftGolem.class, EntityDataSerializers.BOOLEAN);
    private static final int FOLLOWING = 1;
    private static final int COMBAT = 3;
    static final int MAX_RANK = 10;
    private static final byte EMOTE_FOLLOW = 5;
    /** Its way was too long or barred. */
    public static final byte EMOTE_CONFUSED = 6;
    private static final byte EMOTE_HAPPY = 7;
    private static final byte EMOTE_STAY = 8;
    private static final byte EMOTE_RANK = 9;
    /** What fits in a hand that holds nothing, as 1.12 saw it. */
    private static final int EMPTY_HAND = 64;

    public int rankXp;
    /** Client: how far the wheel has turned, in degrees. */
    public float wheelTurn;
    /** Client: how fast the grinders turn and how far they have, in degrees. */
    public float grinderSpeed;
    public float grinderTurn;
    private boolean firstRun = true;
    private @Nullable GolemProperties properties;
    /** What it is at, not saved. */
    private @Nullable Task task;

    public EntityThaumcraftGolem(EntityType<? extends EntityThaumcraftGolem> type, Level level) {
        super(type, level);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.MAX_HEALTH, 10.0).add(Attributes.ATTACK_DAMAGE, 0.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    /** The experience that takes a golem of this rank to the next. */
    public static int xpForRank(int rank) {
        return (rank + 1) * (rank + 1) * 1000;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(PROPS, 0L);
        entityData.define(COLOR, (byte) 0);
        entityData.define(FLAGS, (byte) 0);
        entityData.define(CLIMBING, false);
    }

    // ------------------------------------------------------------ what it is made of

    @Override
    public IGolemProperties getProperties() {
        long data = this.entityData.get(PROPS);
        if (this.properties == null || this.properties.toLong() != data) {
            this.properties = GolemProperties.fromLong(data);
        }
        return this.properties;
    }

    @Override
    public void setProperties(IGolemProperties properties) {
        this.entityData.set(PROPS, properties.toLong());
    }

    private boolean has(EnumGolemTrait trait) {
        return this.getProperties().hasTrait(trait);
    }

    private List<GolemPart<?>> parts() {
        IGolemProperties properties = this.getProperties();
        return List.of(properties.getHead(), properties.getArms(), properties.getLegs(), properties.getAddon());
    }

    private void updateEntityAttributes() {
        IGolemProperties properties = this.getProperties();
        int health = 10 + properties.getMaterial().healthMod;
        if (this.has(EnumGolemTrait.FRAGILE)) {
            health = (int) (health * 0.75);
        }
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health + properties.getRank());
        this.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(this.has(EnumGolemTrait.WHEELED) ? 0.5 : 0.6);
        this.setHome(this.getHomePosition().equals(BlockPos.ZERO) ? this.blockPosition() : this.getHomePosition());
        this.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(this.has(EnumGolemTrait.SCOUT) ? 56.0 : 40.0);
        this.navigation = this.getGolemNavigator();
        if (this.has(EnumGolemTrait.FLYER)) {
            this.moveControl = new FlyingMoveControl(this);
        }
        double damage = 0.0;
        if (this.has(EnumGolemTrait.FIGHTER)) {
            damage = properties.getMaterial().damage;
            if (this.has(EnumGolemTrait.BRUTAL)) {
                damage = Math.max(damage * 1.5, damage + 1.0);
            }
            damage += properties.getRank() * 0.25;
        }
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage);
        this.createAI();
    }

    private void setHome(BlockPos home) {
        this.setHomeTo(home, this.has(EnumGolemTrait.SCOUT) ? 48 : 32);
    }

    private void createAI() {
        this.goalSelector.removeAllGoals(goal -> true);
        this.targetSelector.removeAllGoals(goal -> true);
        if (this.isFollowingOwner()) {
            this.goalSelector.addGoal(4, new AIFollowOwner(this, 1.0, 10.0F, 2.0F));
        } else {
            this.goalSelector.addGoal(3, new AIGotoEntity(this));
            this.goalSelector.addGoal(4, new AIGotoBlock(this));
            this.goalSelector.addGoal(5, new AIGotoHome(this));
        }
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        if (this.has(EnumGolemTrait.FIGHTER)) {
            if (this.getNavigation() instanceof GroundPathNavigation) {
                this.goalSelector.addGoal(0, new FloatGoal(this));
            }
            if (this.has(EnumGolemTrait.RANGED) && this.getProperties().getArms().function != null) {
                Goal shoot = this.getProperties().getArms().function.getRangedAttackAI(this);
                if (shoot != null) {
                    this.goalSelector.addGoal(1, shoot);
                }
            }
            this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
            if (this.isFollowingOwner()) {
                this.targetSelector.addGoal(1, new AIOwnerHurtByTarget(this));
                this.targetSelector.addGoal(2, new AIOwnerHurtTarget(this));
            }
            this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
        }
    }

    private PathNavigation getGolemNavigator() {
        return this.has(EnumGolemTrait.FLYER) ? new PathNavigateGolemAir(this, this.level())
                : this.has(EnumGolemTrait.CLIMBER) ? new WallClimberNavigation(this, this.level())
                : new GroundPathNavigation(this, this.level());
    }

    public float getGolemMoveSpeed() {
        return 1.0F + this.getProperties().getRank() * 0.025F + (this.has(EnumGolemTrait.LIGHT) ? 0.2F : 0.0F)
                + (this.has(EnumGolemTrait.HEAVY) ? -0.175F : 0.0F) + (this.has(EnumGolemTrait.FLYER) ? -0.33F : 0.0F)
                + (this.has(EnumGolemTrait.WHEELED) ? 0.25F : 0.0F);
    }

    @Override
    public int getArmorValue() {
        int armor = this.getProperties().getMaterial().armor;
        if (this.has(EnumGolemTrait.ARMORED)) {
            armor = (int) Math.max(armor * 1.5, armor + 1);
        }
        return this.has(EnumGolemTrait.FRAGILE) ? (int) (armor * 0.75) : armor;
    }

    // ------------------------------------------------------------ life

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
            @Nullable SpawnGroupData groupData) {
        this.setHomeTo(this.blockPosition(), 32);
        this.updateEntityAttributes();
        return groupData;
    }

    @Override
    public void aiStep() {
        this.updateSwingTime();
        super.aiStep();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.has(EnumGolemTrait.FLYER)) {
            this.setNoGravity(true);
        }
        if (this.level() instanceof ServerLevel level) {
            if (this.task != null && this.task.isSuspended()) {
                this.task = null;
            }
            if (this.firstRun) {
                this.firstRun = false;
                if (this.hasHome() && !this.blockPosition().equals(this.getHomePosition())) {
                    this.goHome();
                }
            }
            LivingEntity target = this.getTarget();
            if (target != null && (!target.isAlive() || this.has(EnumGolemTrait.RANGED) && this.distanceToSqr(target) > 1024.0
                    || !level.isPvpAllowed() && target instanceof Player)) {
                this.setTarget(null);
            }
            if (this.tickCount % (this.has(EnumGolemTrait.REPAIR) ? 40 : 100) == 0) {
                this.heal(1.0F);
            }
            if (this.has(EnumGolemTrait.CLIMBER)) {
                this.entityData.set(CLIMBING, this.horizontalCollision);
            }
        }
        for (GolemPart<?> part : this.parts()) {
            if (part.function != null) {
                part.function.onUpdateTick(this);
            }
        }
    }

    /** sic: up from its home until something is in the way; without a roof it stays where it is. */
    private void goHome() {
        Vec3 before = this.position();
        BlockPos home = this.getHomePosition();
        BlockPos pos = home;
        double y = home.getY();
        while (pos.getY() <= this.level().getMaxY()) {
            pos = pos.above();
            if (this.level().getBlockState(pos).blocksMotion()) {
                this.teleportTo(home.getX() + 0.5, y, home.getZ() + 0.5);
                if (!this.level().noCollision(this)) {
                    this.teleportTo(before.x, before.y, before.z);
                } else {
                    this.getNavigation().stop();
                }
                return;
            }
            y++;
        }
    }

    @Override
    public boolean onClimbable() {
        return this.entityData.get(CLIMBING);
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return this.has(EnumGolemTrait.HEAVY) && !this.has(EnumGolemTrait.FLYER) ? super.getMovementEmission() : MovementEmission.NONE;
    }

    @Override
    public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
        return !this.has(EnumGolemTrait.FLYER) && !this.has(EnumGolemTrait.CLIMBER) && super.causeFallDamage(distance, modifier, source);
    }

    @Override
    protected void actuallyHurt(ServerLevel level, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.IS_FIRE) && this.has(EnumGolemTrait.FIREPROOF) || source.is(DamageTypes.CACTUS)) {
            return;
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION) && this.has(EnumGolemTrait.BLASTPROOF)) {
            damage = Math.min(this.getMaxHealth() / 2.0F, damage * 0.3F);
            this.damageContainers.peek().setNewDamage(damage);
        }
        if (this.hasHome() && (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FELL_OUT_OF_WORLD))) {
            this.goHome();
        }
        super.actuallyHurt(level, source, damage);
    }

    @Override
    public void die(DamageSource source) {
        this.leaveTask();
        List<ItemStack> carried = this.getCarrying().stream().map(ItemStack::copy).toList(); // sic: also what a player knocked out of its hands
        super.die(source);
        this.dropAll(carried);
    }

    private void dropAll(List<ItemStack> carried) {
        if (this.level() instanceof ServerLevel level) {
            carried.forEach(stack -> this.spawnAtLocation(level, stack.copy(), 0.25F));
        }
    }

    /** Some of what it was built from. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
        super.dropCustomDeathLoot(level, source, killedByPlayer);
        int looting = source.getEntity() instanceof LivingEntity killer
                ? EnchantmentHelper.getEnchantmentLevel(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), killer) : 0;
        for (ItemStack stack : this.getProperties().generateComponents()) {
            if (this.random.nextFloat() < 0.3F + looting * 0.15F) {
                stack.shrink(this.random.nextInt(stack.getCount()));
                this.spawnAtLocation(level, stack, 0.25F);
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putLong("props", this.entityData.get(PROPS));
        output.store("homepos", BlockPos.CODEC, this.getHomePosition());
        output.putByte("gflags", this.entityData.get(FLAGS));
        output.putInt("rankXP", this.rankXp);
        output.putByte("color", this.getGolemColor());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setProperties(GolemProperties.fromLong(input.getLongOr("props", 0L)));
        this.setHomeTo(input.read("homepos", BlockPos.CODEC).orElse(BlockPos.ZERO), 32);
        this.entityData.set(FLAGS, input.getByteOr("gflags", (byte) 0));
        this.rankXp = input.getIntOr("rankXP", 0);
        this.setGolemColor(input.getByteOr("color", (byte) 0));
        this.updateEntityAttributes();
    }

    // ------------------------------------------------------------ orders

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.isRemoved() || !this.isOwner(player) || player.getItemInHand(hand).is(Items.NAME_TAG)) {
            return super.mobInteract(player, hand);
        }
        if (this.level() instanceof ServerLevel level) {
            this.obey(level, player, hand);
        }
        return InteractionResult.SUCCESS;
    }

    private void obey(ServerLevel level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        DyeColor dye = held.get(DataComponents.DYE);
        if (player.isShiftKeyDown()) {
            this.playSound(ModSounds.ZAP.get(), 1.0F, 1.0F);
            this.leaveTask();
            this.dropAll(this.getCarrying());
            ItemStack placer = new ItemStack(ModItems.GOLEM.get());
            placer.set(ModDataComponents.GOLEM_PROPS.get(), this.getProperties().toLong());
            placer.set(ModDataComponents.GOLEM_XP.get(), this.rankXp);
            this.spawnAtLocation(level, placer, 0.5F);
            this.discard();
        } else if (held.getItem() instanceof ItemGolemBell && ThaumcraftCapabilities.getKnowledge(player).isResearchKnown("GOLEMDIRECT")) {
            this.leaveTask();
            this.playSound(ModSounds.SCAN.get(), 1.0F, 1.0F);
            this.setFollowingOwner(!this.isFollowingOwner());
            if (this.isFollowingOwner()) {
                player.sendOverlayMessage(Component.translatable("golem.follow"));
                this.emote(EMOTE_FOLLOW);
                // sic: 1.12 forgot its home here, only to be reminded of it by the next line
            } else {
                player.sendOverlayMessage(Component.translatable("golem.stay"));
                this.emote(EMOTE_STAY);
                this.setHome(this.blockPosition());
            }
            this.updateEntityAttributes();
        } else if (dye != null) {
            this.playSound(ModSounds.ZAP.get(), 1.0F, 1.0F);
            this.setGolemColor((byte) (dye.getId() + 1));
            held.shrink(1);
        }
    }

    // ------------------------------------------------------------ tasks

    public @Nullable Task getTask() {
        return this.task;
    }

    /** From now on it is its own. */
    public void takeTask(Task task) {
        this.task = task;
        task.setReserved(true);
        this.emote(EMOTE_FOLLOW);
    }

    /** For another golem to take. */
    private void leaveTask() {
        if (this.task != null) {
            this.task.setReserved(false);
        }
    }

    /** Whether it has what the seal asks for, and is of the owner of a locked one. */
    public boolean isValidFor(@Nullable ISealEntity seal) {
        if (seal == null) {
            return true;
        }
        if (seal.isLocked() && !(this.getOwnerReference() != null && this.getOwnerReference().getUUID().toString().equals(seal.getOwner()))) {
            return false;
        }
        Set<EnumGolemTrait> traits = this.getProperties().getTraits();
        return traits.containsAll(seal.getSeal().getRequiredTags()) && Collections.disjoint(traits, seal.getSeal().getForbiddenTags());
    }

    public void emote(byte emote) {
        if (ModConfig.SHOW_GOLEM_EMOTES.get()) {
            this.level().broadcastEntityEvent(this, emote);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        FXDispatcher fx = FXDispatcher.INSTANCE;
        double top = this.getY() + this.getBbHeight();
        switch (id) {
            case EMOTE_FOLLOW -> fx.drawGenericParticles(this.getX(), top + 0.1, this.getZ(), 0.0, 0.0, 0.0, 1.0F, 1.0F, 1.0F, 0.5F, false,
                    704 + (this.random.nextBoolean() ? 0 : 3), 3, 1, 6, 0, 2.0F, 0.0F, 1);
            case EMOTE_CONFUSED -> fx.drawGenericParticles(this.getX(), top + 0.1, this.getZ(), 0.0, 0.025, 0.0, 0.1F, 1.0F, 1.0F, 0.5F, false,
                    15, 1, 1, 10, 0, 2.0F, 0.0F, 1);
            case EMOTE_HAPPY -> fx.drawGenericParticles(this.getX(), top + 0.1, this.getZ(), 0.0, 0.05, 0.0, 1.0F, 1.0F, 1.0F, 0.5F, false,
                    640, 10, 1, 10, 0, 2.0F, 0.0F, 1);
            case EMOTE_STAY -> fx.drawGenericParticles(this.getX(), top + 0.1, this.getZ(), 0.0, 0.01, 0.0, 1.0F, 1.0F, 0.1F, 0.5F, false,
                    14, 1, 1, 20, 0, 2.0F, 0.0F, 1);
            case EMOTE_RANK -> {
                for (int i = 0; i < 5; i++) {
                    fx.drawGenericParticles(this.getX(), top, this.getZ(), this.random.nextGaussian() * 0.01F, this.random.nextFloat() * 0.02,
                            this.random.nextGaussian() * 0.01F, 1.0F, 1.0F, 1.0F, 0.5F, false, 13, 1, 1, 20 + this.random.nextInt(20), 0,
                            0.3F + this.random.nextFloat() * 0.4F, 0.0F, 1);
                }
            }
            default -> super.handleEntityEvent(id);
        }
    }

    private boolean getFlag(int bit) {
        return (this.entityData.get(FLAGS) & 1 << bit) != 0;
    }

    private void setFlag(int bit, boolean value) {
        int flags = this.entityData.get(FLAGS);
        this.entityData.set(FLAGS, (byte) (value ? flags | 1 << bit : flags & ~(1 << bit)));
    }

    public boolean isFollowingOwner() {
        return this.getFlag(FOLLOWING);
    }

    public void setFollowingOwner(boolean follow) {
        this.setFlag(FOLLOWING, follow);
    }

    @Override
    public byte getGolemColor() {
        return this.entityData.get(COLOR);
    }

    public void setGolemColor(byte color) {
        this.entityData.set(COLOR, color);
    }

    // ------------------------------------------------------------ combat

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        this.setFlag(COMBAT, this.getTarget() != null);
    }

    @Override
    public boolean isInCombat() {
        return this.getFlag(COMBAT);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        int memory = 0;
        if (target instanceof LivingEntity && this.has(EnumGolemTrait.DEFT)) {
            // the kill gives experience; 1.12 set it after the blow, for the experience came only once the body was gone
            memory = ((LivingEntityAccessor) target).getLastHurtByPlayerMemoryTime();
            ((LivingEntityAccessor) target).setLastHurtByPlayerMemoryTime(100);
        }
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt) {
            if (this.getProperties().getArms().function != null) {
                this.getProperties().getArms().function.onMeleeAttack(this, target);
            }
            if (target instanceof Mob mob && !mob.isAlive()) {
                this.addRankXp(8);
            }
        } else if (target instanceof LivingEntity && this.has(EnumGolemTrait.DEFT)) {
            ((LivingEntityAccessor) target).setLastHurtByPlayerMemoryTime(memory);
        }
        return hurt;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float range) {
        if (this.getProperties().getArms().function != null) {
            this.getProperties().getArms().function.onRangedAttack(this, target, range);
        }
    }

    @Override
    public void addRankXp(int xp) {
        int rank = this.getProperties().getRank();
        if (!this.has(EnumGolemTrait.SMART) || this.level().isClientSide() || rank >= MAX_RANK) {
            return;
        }
        this.rankXp += xp;
        if (this.rankXp >= xpForRank(rank)) {
            this.rankXp -= xpForRank(rank);
            IGolemProperties next = GolemProperties.fromLong(this.getProperties().toLong());
            next.setRank(rank + 1);
            this.setProperties(next);
            if (ModConfig.SHOW_GOLEM_EMOTES.get()) {
                this.emote(EMOTE_RANK);
                this.playSound(SoundEvents.PLAYER_LEVELUP, 0.25F, 1.0F);
            }
        }
    }

    // ------------------------------------------------------------ hands

    private List<EquipmentSlot> hands() {
        return this.has(EnumGolemTrait.HAULER) ? List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND) : List.of(EquipmentSlot.MAINHAND);
    }

    @Override
    public ItemStack holdItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return stack;
        }
        for (EquipmentSlot hand : this.hands()) {
            ItemStack held = this.getItemBySlot(hand);
            if (held.isEmpty()) {
                this.setItemSlot(hand, stack);
                return ItemStack.EMPTY;
            }
            if (held.getCount() < held.getMaxStackSize() && ItemStack.isSameItemSameComponents(held, stack)) {
                int moved = Math.min(stack.getCount(), held.getMaxStackSize() - held.getCount());
                stack.shrink(moved);
                held.grow(moved);
                if (stack.isEmpty()) {
                    return ItemStack.EMPTY;
                }
            }
        }
        return stack;
    }

    @Override
    public ItemStack dropItem(ItemStack stack) {
        ItemStack dropped = ItemStack.EMPTY;
        for (EquipmentSlot hand : this.hands()) {
            ItemStack held = this.getItemBySlot(hand);
            if (stack.isEmpty()) {
                dropped = held.copy();
                this.setItemSlot(hand, ItemStack.EMPTY);
            } else if (ItemStack.isSameItemSameComponents(held, stack)) {
                dropped = held.split(stack.getCount());
                if (held.isEmpty()) {
                    this.setItemSlot(hand, ItemStack.EMPTY);
                }
            }
            if (!dropped.isEmpty()) {
                break;
            }
        }
        if (this.has(EnumGolemTrait.HAULER) && this.getMainHandItem().isEmpty() && !this.getOffhandItem().isEmpty()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, this.getOffhandItem().copy());
            this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
        return dropped;
    }

    @Override
    public int canCarryAmount(ItemStack stack) {
        int amount = 0;
        for (EquipmentSlot hand : this.hands()) {
            ItemStack held = this.getItemBySlot(hand);
            if (held.isEmpty()) {
                amount += EMPTY_HAND;
            } else if (ItemStack.isSameItemSameComponents(held, stack)) {
                amount += held.getMaxStackSize() - held.getCount();
            }
        }
        return amount;
    }

    @Override
    public boolean canCarry(ItemStack stack, boolean partial) {
        int amount = this.canCarryAmount(stack);
        return amount > 0 && (partial || amount >= stack.getCount());
    }

    @Override
    public boolean isCarrying(ItemStack stack) {
        return !stack.isEmpty() && this.getCarrying().stream().anyMatch(held -> ItemStack.isSameItemSameComponents(held, stack));
    }

    @Override
    public List<ItemStack> getCarrying() {
        List<ItemStack> carried = new ArrayList<>();
        this.hands().forEach(hand -> carried.add(this.getItemBySlot(hand)));
        return carried;
    }

    @Override
    public PathfinderMob getGolemEntity() {
        return this;
    }

    @Override
    public Level getGolemWorld() {
        return this.level();
    }

    @Override
    public void swingArm() {
        this.swing(InteractionHand.MAIN_HAND);
    }

    /** Slow to climb, and it turns to where it goes or to whom it fights. */
    private static class FlyingMoveControl extends MoveControl {
        private FlyingMoveControl(EntityThaumcraftGolem golem) {
            super(golem);
        }

        @Override
        public void tick() {
            if (this.operation != Operation.MOVE_TO) {
                return;
            }
            Vec3 way = new Vec3(this.wantedX - this.mob.getX(), this.wantedY - this.mob.getY(), this.wantedZ - this.mob.getZ());
            double distance = way.length();
            if (distance < this.mob.getBoundingBox().getSize()) {
                this.operation = Operation.WAIT;
                this.mob.setDeltaMovement(this.mob.getDeltaMovement().scale(0.5));
                return;
            }
            Vec3 push = way.scale(this.speedModifier / distance).multiply(0.033, 0.0125, 0.033);
            this.mob.setDeltaMovement(this.mob.getDeltaMovement().add(push));
            LivingEntity target = this.mob.getTarget();
            Vec3 facing = target == null ? this.mob.getDeltaMovement() : target.position().subtract(this.mob.position());
            this.mob.setYRot(-((float) Mth.atan2(facing.x, facing.z)) * Mth.RAD_TO_DEG);
            this.mob.yBodyRot = this.mob.getYRot();
        }
    }
}
