package thaumcraft.common.entities;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusMediumRoot;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.common.entities.monster.EntityWisp;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeedPrime;
import thaumcraft.common.items.casters.foci.FocusEffectFlux;
import thaumcraft.common.items.casters.foci.FocusMediumCloud;
import thaumcraft.common.lib.events.WarpEvents;
import thaumcraft.common.lib.network.fx.BlockBamfPayload;
import thaumcraft.common.lib.potions.Incurable;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.world.aura.AuraHandler;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModMobEffects;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityFluxRift: a crack in reality that lives on flux and tears up what it touches. */
public class EntityFluxRift extends Entity {
    private static final EntityDataAccessor<Integer> SEED = SynchedEntityData.defineId(EntityFluxRift.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(EntityFluxRift.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> STABILITY = SynchedEntityData.defineId(EntityFluxRift.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> COLLAPSE = SynchedEntityData.defineId(EntityFluxRift.class, EntityDataSerializers.BOOLEAN);

    public enum Stability { VERY_STABLE, STABLE, UNSTABLE, VERY_UNSTABLE }

    /** What an unstable rift does now and then, by weight. The cost is how much calmer it is afterwards. */
    private enum RiftEvent {
        WISP(50, 5), TAINT_SEED(10, 0), VIS_EXHAUST(20, 10), FLUX_CLOUD(20, 10), COLLAPSE(1, 0);

        private final int weight;
        private final int cost;

        RiftEvent(int weight, int cost) {
            this.weight = weight;
            this.cost = cost;
        }
    }

    /** The path of the crack around the position of the entity, and how wide it is there. */
    public final List<Vec3> points = new ArrayList<>();
    public final List<Float> widths = new ArrayList<>();
    private AABB shape;
    /** Size when the collapse began, for the drops. */
    private int maxSize;

    public EntityFluxRift(EntityType<? extends EntityFluxRift> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.refreshShape();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SEED, 0);
        builder.define(SIZE, 5);
        builder.define(STABILITY, 0.0F);
        builder.define(COLLAPSE, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (this.points != null && (accessor.equals(SEED) || accessor.equals(SIZE))) {
            this.refreshShape();
        }
    }

    public int getRiftSeed() {
        return this.entityData.get(SEED);
    }

    public void setRiftSeed(int seed) {
        this.entityData.set(SEED, seed);
    }

    public int getRiftSize() {
        return this.entityData.get(SIZE);
    }

    public void setRiftSize(int size) {
        this.entityData.set(SIZE, size);
    }

    public float getRiftStability() {
        return this.entityData.get(STABILITY);
    }

    public void setRiftStability(float stability) {
        this.entityData.set(STABILITY, Mth.clamp(stability, -100.0F, 100.0F));
    }

    /** What an infusion stabilizer does. */
    public void addStability() {
        this.setRiftStability(this.getRiftStability() + 0.125F);
    }

    public Stability getStability() {
        float stability = this.getRiftStability();
        if (stability > 50.0F) {
            return Stability.VERY_STABLE;
        }
        return stability >= 0.0F ? Stability.STABLE : stability > -25.0F ? Stability.UNSTABLE : Stability.VERY_UNSTABLE;
    }

    public boolean getCollapse() {
        return this.entityData.get(COLLAPSE);
    }

    public void setCollapse(boolean collapse) {
        if (collapse) {
            this.maxSize = this.getRiftSize();
        }
        this.entityData.set(COLLAPSE, collapse);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("MaxSize", this.maxSize);
        output.putInt("RiftSize", this.getRiftSize());
        output.putInt("RiftSeed", this.getRiftSeed());
        output.putFloat("Stability", this.getRiftStability());
        output.putBoolean("collapse", this.getCollapse());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.setRiftSize(input.getIntOr("RiftSize", 5));
        this.setRiftSeed(input.getIntOr("RiftSeed", 0));
        this.setRiftStability(input.getFloatOr("Stability", 0.0F));
        this.entityData.set(COLLAPSE, input.getBooleanOr("collapse", false));
        this.maxSize = input.getIntOr("MaxSize", 0);
    }

    // ------------------------------------------------------------------ shape

    /** 1.12 setSize: the same seed always gives the same crack. */
    private void refreshShape() {
        this.calcSteps(new Random(this.getRiftSeed()));
        // sic: 1.12 started from Double.MIN_VALUE, which is just above 0, so the far corner is never below the position
        Vec3 min = new Vec3(Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE);
        Vec3 max = Vec3.ZERO;
        for (Vec3 p : this.points) {
            min = new Vec3(Math.min(min.x, p.x), Math.min(min.y, p.y), Math.min(min.z, p.z));
            max = new Vec3(Math.max(max.x, p.x), Math.max(max.y, p.y), Math.max(max.z, p.z));
        }
        this.shape = new AABB(min, max);
        this.refreshDimensions();
    }

    private void calcSteps(Random rand) {
        this.points.clear();
        this.widths.clear();
        Vec3 right = new Vec3(rand.nextGaussian(), rand.nextGaussian(), rand.nextGaussian()).normalize();
        Vec3 left = right.scale(-1.0);
        Vec3 rightEnd = Vec3.ZERO;
        Vec3 leftEnd = Vec3.ZERO;
        int steps = Mth.ceil(this.getRiftSize() / 3.0F);
        float girth = this.getRiftSize() / 300.0F;
        double angle = 0.33;
        float dec = girth / steps;
        for (int a = 0; a < steps; a++) {
            girth -= dec;
            right = right.xRot((float) (rand.nextGaussian() * angle)).yRot((float) (rand.nextGaussian() * angle));
            rightEnd = rightEnd.add(right.scale(0.2));
            this.points.add(rightEnd);
            this.widths.add(girth);
            left = left.xRot((float) (rand.nextGaussian() * angle)).yRot((float) (rand.nextGaussian() * angle));
            leftEnd = leftEnd.add(left.scale(0.2));
            this.points.addFirst(leftEnd);
            this.widths.addFirst(girth);
        }
        this.points.add(rightEnd.add(right.scale(0.1)));
        this.widths.add(0.0F);
        this.points.addFirst(leftEnd.add(left.scale(0.1)));
        this.widths.addFirst(0.0F);
    }

    /** The crack need not have the position in the middle. */
    @Override
    protected AABB makeBoundingBox(Vec3 position) {
        return this.shape == null ? super.makeBoundingBox(position) : this.shape.move(position);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed((float) Math.max(this.shape.getXsize(), this.shape.getZsize()), (float) this.shape.getYsize());
    }

    @Override
    public void move(MoverType type, Vec3 delta) {}

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    // ------------------------------------------------------------------ life

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            this.serverTick(level);
        } else {
            this.sparkle();
        }
    }

    private void serverTick(ServerLevel level) {
        if (this.getRiftSeed() == 0) {
            this.setRiftSeed(this.random.nextInt());
        }
        this.tear(level);
        if (this.points.size() < 3 && !this.getCollapse()) {
            this.setCollapse(true);
        }
        if (this.getCollapse()) {
            this.setRiftSize(this.getRiftSize() - 1);
            if (this.random.nextBoolean()) {
                AuraHelper.addVis(level, this.blockPosition(), 1.0F);
            } else {
                AuraHelper.polluteAura(level, this.blockPosition(), 1.0F, false);
            }
            if (this.random.nextInt(10) == 0) {
                level.explode(this, this.getX() + this.random.nextGaussian() * 2.0, this.getY() + this.random.nextGaussian() * 2.0,
                        this.getZ() + this.random.nextGaussian() * 2.0, this.random.nextFloat() / 2.0F, Level.ExplosionInteraction.NONE);
            }
            if (this.getRiftSize() <= 1) {
                this.completeCollapse(level);
                return;
            }
        }
        if (this.tickCount % 120 == 0) {
            this.setRiftStability(this.getRiftStability() - 0.2F);
        }
        if (this.tickCount % 600 == this.getId() % 600) {
            this.feed(level);
            if (this.getRiftStability() < 0.0F && this.random.nextInt(1000) < Math.abs(this.getRiftStability()) + this.getRiftSize()) {
                this.executeRiftEvent(level);
            }
        }
        if (!this.isRemoved() && this.tickCount % 300 == 0) {
            this.playSound(ModSounds.EVILPORTAL.get(), (float) (0.15F + this.random.nextGaussian() * 0.066),
                    (float) (0.75 + this.random.nextGaussian() * 0.1));
        }
    }

    /** Destroys the block that some segment goes through, and hurts whoever is at its start. */
    private void tear(ServerLevel level) {
        int i = this.random.nextInt(this.points.size() - 1);
        Vec3 from = this.points.get(i).add(this.position());
        Vec3 to = this.points.get(i + 1).add(this.position());
        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && state.getDestroySpeed(level, pos) >= 0.0F) {
                level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
                level.removeBlock(pos, false);
            }
        }
        for (Entity entity : level.getEntities(this, new AABB(from, from).inflate(0.5))) {
            if (entity instanceof Player player && player.isCreative()) {
                continue;
            }
            entity.hurtServer(level, this.damageSources().fellOutOfWorld(), 2.0F);
            if (entity instanceof ItemEntity) {
                entity.discard();
            }
        }
    }

    /** Grows on the flux around. */
    private void feed(ServerLevel level) {
        float need = (float) Math.sqrt(this.getRiftSize() * 2);
        if (AuraHandler.getFlux(level, this.blockPosition()) >= need && this.getRiftSize() < 100 && this.getStability() != Stability.VERY_STABLE) {
            AuraHandler.drainFlux(level, this.blockPosition(), need, false);
            this.setRiftSize(this.getRiftSize() + 1);
        }
    }

    private void executeRiftEvent(ServerLevel level) {
        int total = 0;
        for (RiftEvent event : RiftEvent.values()) {
            total += event.weight;
        }
        int roll = this.random.nextInt(total);
        for (RiftEvent event : RiftEvent.values()) {
            roll -= event.weight;
            if (roll < 0) {
                if (this.execute(level, event)) {
                    this.setRiftStability(this.getRiftStability() + event.cost);
                }
                return;
            }
        }
    }

    private boolean execute(ServerLevel level, RiftEvent event) {
        switch (event) {
            case WISP -> {
                EntityWisp wisp = new EntityWisp(ModEntities.WISP.get(), level);
                wisp.snapTo(this.getX() + this.random.nextGaussian() * 5.0, this.getY() + this.random.nextGaussian() * 5.0,
                        this.getZ() + this.random.nextGaussian() * 5.0, 0.0F, 0.0F);
                if (this.random.nextInt(5) == 0) {
                    wisp.setAspect(Aspect.FLUX);
                }
                return wisp.checkSpawnRules(level, EntitySpawnReason.MOB_SUMMONED) && level.addFreshEntity(wisp);
            }
            case TAINT_SEED -> {
                if (TaintHelper.isNearTaintSeed(level, this.blockPosition())) {
                    return false;
                }
                EntityTaintSeedPrime seed = new EntityTaintSeedPrime(ModEntities.TAINT_SEED_PRIME.get(), level);
                seed.snapTo((int) (this.getX() + this.random.nextGaussian() * 5.0) + 0.5, (int) (this.getY() + this.random.nextGaussian() * 5.0),
                        (int) (this.getZ() + this.random.nextGaussian() * 5.0) + 0.5, this.random.nextInt(360), 0.0F);
                if (!seed.checkSpawnRules(level, EntitySpawnReason.MOB_SUMMONED) || !level.addFreshEntity(seed)) {
                    return false;
                }
                seed.boost = this.getRiftSize();
                AuraHelper.polluteAura(level, this.blockPosition(), this.getRiftSize() / 2, true);
                this.discard();
                return true;
            }
            case VIS_EXHAUST -> {
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(16.0));
                for (LivingEntity target : targets) {
                    if (target instanceof ServerPlayer player) {
                        message(player, "tc.fluxevent.2");
                    }
                    Incurable.add(target, new MobEffectInstance(ModMobEffects.INFECTIOUS_VIS_EXHAUST, 3000, 2));
                }
                return !targets.isEmpty();
            }
            case FLUX_CLOUD -> {
                Player target = level.getNearestPlayer(this, 16.0);
                if (target != null) {
                    this.castFluxCloud(target);
                }
                return false; // sic: it costs nothing
            }
            case COLLAPSE -> this.setCollapse(true);
        }
        return false;
    }

    /** A cloud of flux at the player, who counts as its caster. */
    public void castFluxCloud(LivingEntity target) {
        FocusMediumRoot root = new FocusMediumRoot();
        root.setupFromCasterToTarget(target, target, 0.5);
        FocusMediumCloud cloud = new FocusMediumCloud();
        cloud.getSetting("radius").setValue(Mth.nextInt(this.random, 1, 3));
        cloud.getSetting("duration").setValue(Mth.nextInt(this.random, Math.min(this.getRiftSize() / 2, 30), Math.min(this.getRiftSize(), 120)));
        FocusPackage pack = new FocusPackage(target);
        pack.addNode(root);
        pack.addNode(cloud);
        pack.addNode(new FocusEffectFlux());
        FocusEngine.castFocusPackage(target, pack, true);
    }

    private void completeCollapse(ServerLevel level) {
        int drops = (int) Math.sqrt(this.maxSize);
        if (this.random.nextInt(100) < drops) {
            ItemStack pearl = new ItemStack(ModItems.PRIMORDIAL_PEARL.get());
            pearl.setDamageValue(4 + this.random.nextInt(4));
            this.spawnAtLocation(level, pearl);
        }
        for (int a = 0; a < drops; a++) {
            this.spawnAtLocation(level, new ItemStack(ModItems.VOID_SEED.get()));
        }
        PacketDistributor.sendToPlayersNear(level, null, this.getX(), this.getY(), this.getZ(), 64.0,
                new BlockBamfPayload(this.position(), Optional.of(0), true, true, Optional.empty()));

        Stability stability = this.getStability();
        if (stability != Stability.VERY_STABLE) {
            for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(this.position(), this.position()).inflate(32.0))) {
                double closeness = 1.0 - near.distanceToSqr(this) / 32.0;
                if (closeness <= 0.0) {
                    continue;
                }
                if (stability == Stability.VERY_UNSTABLE) {
                    addEffect(near, new MobEffectInstance(ModMobEffects.FLUX_TAINT, (int) (closeness * 120.0) * 20));
                }
                if (stability != Stability.STABLE) {
                    addEffect(near, new MobEffectInstance(MobEffects.WEAKNESS, (int) (closeness * 300.0) * 20));
                }
                int warp = (int) (closeness * 25.0);
                if (warp > 0 && near instanceof ServerPlayer player) {
                    WarpEvents.addWarp(player, WarpType.NORMAL, warp);
                    WarpEvents.addWarp(player, WarpType.TEMPORARY, warp);
                }
            }
        }
        this.discard();
    }

    private static void addEffect(LivingEntity entity, MobEffectInstance effect) {
        if (effect.getDuration() > 0) {
            entity.addEffect(effect);
        }
    }

    /** Client. */
    private void sparkle() {
        if (this.points.size() <= 2) {
            return;
        }
        if (this.getCollapse()) {
            int i = 1 + this.random.nextInt(this.points.size() - 2);
            this.wisp(i, 1.0F, 0.3F + this.random.nextFloat() * 0.1F, 0.3F + this.random.nextFloat() * 0.1F, 0.4F);
        } else if (this.getRiftStability() < 0.0F && this.random.nextInt(150) < Math.abs(this.getRiftStability())) {
            this.wisp(1 + this.random.nextInt(this.points.size() - 2), 1.0F, 1.0F, 1.0F, 0.25F);
        }
    }

    private void wisp(int i, float r, float g, float b, float a) {
        Vec3 at = this.points.get(i).add(this.position());
        FXDispatcher.INSTANCE.drawCurlyWisp(at.x, at.y, at.z, 0.0, 0.0, 0.0, 0.1F + this.widths.get(i) * 3.0F, r, g, b, a, null, 1, 0, 0);
    }

    // ------------------------------------------------------------------ birth

    /** Opens a rift somewhere in the chunk if there is enough flux and no other rift is near. */
    public static void createRift(ServerLevel level, BlockPos corner) {
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
                corner.offset(level.getRandom().nextInt(16), 0, level.getRandom().nextInt(16)));
        int top = level.getMinY() + level.dimensionType().logicalHeight();
        if (!level.dimensionType().hasSkyLight()) {
            pos = pos.atY(level.getMinY() + 10);
            while (!level.isEmptyBlock(pos)) {
                if (pos.getY() > top - 5) {
                    return;
                }
                pos = pos.above(level.getRandom().nextInt(5) + 1);
            }
        }
        Vec3 centre = pos.getCenter();
        if (pos.getY() >= top - 4 || !level.getEntitiesOfClass(EntityFluxRift.class, new AABB(centre, centre).inflate(32.0)).isEmpty()) {
            return;
        }
        double size = Math.sqrt(AuraHandler.getFlux(level, pos) * 3.0F);
        EntityFluxRift rift = new EntityFluxRift(ModEntities.FLUX_RIFT.get(), level);
        rift.setRiftSeed(level.getRandom().nextInt());
        rift.snapTo(centre.x, centre.y, centre.z, level.getRandom().nextInt(360), 0.0F);
        if (size > 5.0 && level.addFreshEntity(rift)) {
            rift.setRiftSize((int) size);
            AuraHandler.drainFlux(level, pos, (float) size, false);
            for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(32.0))) {
                if (!ThaumcraftCapabilities.getKnowledge(player).isResearchKnown("f_toomuchflux")) {
                    message(player, "tc.fluxevent.3");
                    ResearchManager.completeResearch(player, "f_toomuchflux");
                }
            }
        }
    }

    private static void message(ServerPlayer player, String key) {
        player.sendOverlayMessage(Component.literal("§5§o").append(Component.translatable(key)));
    }
}
