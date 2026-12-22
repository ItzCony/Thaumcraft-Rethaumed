package thaumcraft.api.casters;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;

/** Port of 1.12.2 FocusMediumRoot: the caster, where every focus starts. */
public class FocusMediumRoot extends FocusMedium {
    private Trajectory @Nullable [] trajectories;
    private HitResult @Nullable [] targets;

    public FocusMediumRoot() {}

    public FocusMediumRoot(Trajectory @Nullable [] trajectories, HitResult @Nullable [] targets) {
        this.trajectories = trajectories;
        this.targets = targets;
    }

    @Override
    public String getResearch() {
        return "BASEAUROMANCY";
    }

    @Override
    public String getKey() {
        return "ROOT";
    }

    @Override
    public int getComplexity() {
        return 0;
    }

    @Override
    public EnumSupplyType[] willSupply() {
        return new EnumSupplyType[] {EnumSupplyType.TARGET, EnumSupplyType.TRAJECTORY};
    }

    @Override
    public HitResult @Nullable [] supplyTargets() {
        return this.targets;
    }

    @Override
    public Trajectory @Nullable [] supplyTrajectories() {
        return this.trajectories;
    }

    public void setupFromCaster(LivingEntity caster) {
        this.setup(caster, caster.getLookAngle());
    }

    public void setupFromCasterToTarget(LivingEntity caster, Entity target, double offset) {
        this.setup(caster, new Vec3(target.getX(), target.getBoundingBox().minY + target.getBbHeight() / 2.0F + offset, target.getZ())
                .subtract(source(caster)).normalize());
    }

    public void setupFromCasterToTargetLoc(LivingEntity caster, double x, double y, double z) {
        this.setup(caster, new Vec3(x, y, z).subtract(source(caster)).normalize());
    }

    private void setup(LivingEntity caster, Vec3 direction) {
        this.trajectories = new Trajectory[] {new Trajectory(source(caster), direction)};
        this.targets = new HitResult[] {new EntityHitResult(caster)};
    }

    private static Vec3 source(LivingEntity caster) {
        return caster.position().add(0.0, caster.getEyeHeight() - 0.1F, 0.0);
    }

    @Override
    public @Nullable Aspect getAspect() {
        return null;
    }
}
