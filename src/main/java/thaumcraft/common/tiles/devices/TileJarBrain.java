package thaumcraft.common.tiles.devices;

import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.tiles.TileThaumcraft;
import thaumcraft.init.ModBlockEntities;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModSounds;
import thaumcraft.mixin.ExperienceOrbAccessor;

/** Port of 1.12.2 TileJarBrain: pulls experience orbs in and eats them, up to 2000 points. */
public class TileJarBrain extends TileThaumcraft {
    public static final int MAX_XP = 2000;

    public int xp;
    public int eatDelay;
    /** Client: where the brain looks, now and a tick ago, in radians. */
    public float rotation, oldRotation;
    private float wantedRotation;
    private long lastSigh = System.currentTimeMillis() + 1500L;

    public TileJarBrain(BlockPos pos, BlockState state) {
        super(ModBlockEntities.JAR_BRAIN.get(), pos, state);
    }

    /** Runs on both sides. */
    public static void tick(Level level, BlockPos pos, BlockState state, TileJarBrain tile) {
        tile.xp = Math.min(tile.xp, MAX_XP);
        ExperienceOrb orb = tile.xp < MAX_XP ? tile.closestOrb() : null;
        if (orb != null && tile.eatDelay == 0) {
            Vec3 way = pos.getCenter().subtract(orb.position()).scale(1.0 / 25.0);
            double distance = way.length();
            double pull = 1.0 - distance;
            if (pull > 0.0 && distance > 0.0) {
                orb.addDeltaMovement(way.scale(pull * pull / distance).multiply(0.3, 0.5, 0.3));
            }
        }
        if (level.isClientSide()) {
            tile.look(orb);
        }
        if (tile.eatDelay > 0) {
            tile.eatDelay--;
        } else if (tile.xp < MAX_XP && !level.isClientSide()) {
            tile.eat();
        }
    }

    private void eat() {
        List<ExperienceOrb> orbs = this.level.getEntitiesOfClass(ExperienceOrb.class, new AABB(this.worldPosition).inflate(0.1));
        for (ExperienceOrb orb : orbs) {
            this.xp += orb.getValue() * ((ExperienceOrbAccessor) orb).getCount();
            orb.playSound(SoundEvents.GENERIC_EAT.value(), 0.1F, (this.level.getRandom().nextFloat() - this.level.getRandom().nextFloat()) * 0.2F + 1.0F);
            orb.discard();
        }
        if (!orbs.isEmpty()) {
            this.sync();
        }
    }

    private @Nullable ExperienceOrb closestOrb() {
        Vec3 centre = this.worldPosition.getCenter();
        return this.level.getEntitiesOfClass(ExperienceOrb.class, new AABB(this.worldPosition).inflate(8.0)).stream()
                .min(Comparator.comparingDouble(orb -> orb.distanceToSqr(centre))).orElse(null);
    }

    /** The brain turns to the orb, or else to a player near by, at whom it sighs now and then. */
    private void look(@Nullable Entity target) {
        this.oldRotation = this.rotation;
        Vec3 centre = this.worldPosition.getCenter();
        if (target == null) {
            target = this.level.getNearestPlayer(centre.x, centre.y, centre.z, 6.0, false);
            if (target != null && this.lastSigh < System.currentTimeMillis()) {
                this.level.playLocalSound(this.worldPosition, ModSounds.BRAIN.get(), SoundSource.AMBIENT, 0.15F,
                        0.8F + this.level.getRandom().nextFloat() * 0.4F, false);
                this.lastSigh = System.currentTimeMillis() + 5000L + this.level.getRandom().nextInt(25000);
            }
        }
        if (target != null) {
            this.wantedRotation = (float) Math.atan2(target.getZ() - centre.z, target.getX() - centre.x);
        } else {
            this.wantedRotation += 0.01F;
        }
        this.rotation = wrap(this.rotation);
        this.wantedRotation = wrap(this.wantedRotation);
        this.rotation += wrap(this.wantedRotation - this.rotation) * 0.04F;
    }

    /** To the range from -pi to pi. */
    public static float wrap(float angle) {
        return Mth.wrapDegrees(angle * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
    }

    /** Some of the experience comes back out. */
    public int release() {
        int amount = this.level.getRandom().nextInt(Math.min(this.xp + 1, 64));
        if (amount > 0) {
            this.xp -= amount;
            this.sync();
        }
        return amount;
    }

    public int comparatorSignal() {
        return Mth.floor((float) this.xp / MAX_XP * 14.0F) + (this.xp > 0 ? 1 : 0);
    }

    // ---------------------------------------------------------------- jar item

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (this.xp > 0) {
            components.set(ModDataComponents.BRAIN_XP, this.xp);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        this.xp = components.getOrDefault(ModDataComponents.BRAIN_XP, 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("XP", this.xp);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.xp = input.getIntOr("XP", 0);
    }
}
