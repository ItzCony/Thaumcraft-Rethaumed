package thaumcraft.common.entities.monster.tainted;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.world.taint.TaintHelper;
import thaumcraft.common.world.aura.AuraHandler;
import thaumcraft.init.ModConfig;
import thaumcraft.init.ModMobEffects;

/** Port of 1.12.2 EntityTaintSeed: the heart of the taint, which lives and spreads as long as one is near, and starves without flux. */
public class EntityTaintSeed extends EntityTaintRooted {
    /** Ticks for which it spreads fibres whatever the flux: one that comes from a rift. */
    public int boost;
    private boolean firstRun;
    /** How far it is bent over from an attack; on the client. */
    public float attackAnim;

    public EntityTaintSeed(EntityType<? extends EntityTaintSeed> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 75.0).add(Attributes.ATTACK_DAMAGE, 4.0).add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    protected int getArea() {
        return 1;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("boost", this.boost);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.boost = input.getIntOr("boost", 0);
    }

    @Override
    protected void startAttackAnimation() {
        this.attackAnim = 0.5F;
    }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
        return level.getDifficulty() != Difficulty.PEACEFUL
                && level.getBlockStates(this.getBoundingBox()).noneMatch(BlockBehaviour.BlockStateBase::liquid) && level.isUnobstructed(this)
                && TaintHelper.entitiesNear(this.level(), this.blockPosition(), EntityTaintSeed.class, ModConfig.TAINT_SPREAD_AREA.get() * 0.8).isEmpty();
    }

    @Override
    public void die(DamageSource source) {
        TaintHelper.removeTaintSeed(this.level(), this.blockPosition());
        super.die(source);
    }

    @Override
    public void tick() {
        super.tick();
        BlockPos pos = this.blockPosition();
        if (!(this.level() instanceof ServerLevel level)) {
            this.animate();
            return;
        }
        if (!this.firstRun || this.tickCount % 1200 == 0) {
            TaintHelper.removeTaintSeed(level, pos);
            TaintHelper.addTaintSeed(level, pos);
            this.firstRun = true;
        }
        if (!this.isAlive()) {
            return;
        }
        boolean second = this.tickCount % 20 == 0;
        if (this.boost > 0 || second) {
            float flux = this.boost > 0 ? 1.0F : AuraHandler.getFluxSaturation(level, pos);
            if (this.boost > 0) {
                this.boost--;
            }
            if (flux <= 0.0F) {
                this.hurtServer(level, this.damageSources().starve(), 0.5F);
                AuraHelper.polluteAura(level, pos, 0.1F, false);
            } else {
                int area = this.getArea();
                TaintHelper.spreadFibres(level, pos.offset(Mth.nextInt(this.random, -area * 3, area * 3), Mth.nextInt(this.random, -area, area),
                        Mth.nextInt(this.random, -area * 3, area * 3)), true);
            }
        }
        if (second) {
            this.spawnTentacles(level, this.getArea() * 256);
            for (LivingEntity near : TaintHelper.entitiesNear(level, pos, LivingEntity.class, this.getArea() * 4)) {
                if (near != this) {
                    near.addEffect(new MobEffectInstance(ModMobEffects.FLUX_TAINT, 100, this.getArea() - 1, false, true));
                }
            }
        }
    }

    private void animate() {
        if (this.attackAnim > 0.0F) {
            this.attackAnim *= 0.75F;
        }
        if (this.attackAnim < 0.001F) {
            this.attackAnim = 0.0F;
        }
        // the top of it sways like the model
        double x = this.getX() + Mth.sin(this.tickCount * 0.05F - 0.5F) / 5.0F;
        double y = this.getY() + this.getBbHeight() + 0.25;
        double z = this.getZ() + Mth.sin(this.tickCount * 0.06F - 0.5F) / 5.0F + this.hurtTime / 200.0F + this.attackAnim;
        if (this.random.nextFloat() < 0.033) {
            FXDispatcher.INSTANCE.drawLightningFlash(x, y, z, 0.7F, 0.1F, 0.9F, 0.5F, 1.5F + this.random.nextFloat());
        } else {
            FXDispatcher.INSTANCE.drawTaintParticles(x, y, z, this.random.nextGaussian() * 0.05, 0.1 + 0.01 * this.random.nextFloat(),
                    this.random.nextGaussian() * 0.05, 2.0F);
        }
    }

    @Override
    public void moveRelative(float speed, Vec3 input) {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected int decreaseAirSupply(int air) {
        return air;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }
}
