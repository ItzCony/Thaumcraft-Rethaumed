package thaumcraft.api.casters;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/** Port of 1.12.2 FocusEffect: what the magic does to its target. */
public abstract class FocusEffect extends FocusNode {
    @Override
    public EnumUnitType getType() {
        return EnumUnitType.EFFECT;
    }

    @Override
    public final EnumSupplyType[] mustBeSupplied() {
        return new EnumSupplyType[] {EnumSupplyType.TARGET};
    }

    @Override
    public EnumSupplyType @Nullable [] willSupply() {
        return null;
    }

    /**
     * On the server.
     *
     * @param num how many targets were before this one
     */
    public abstract boolean execute(HitResult target, @Nullable Trajectory trajectory, float finalPower, int num);

    /** Negative when it heals. */
    public float getDamageForDisplay(float finalPower) {
        return 0.0F;
    }

    /** On the client. */
    public abstract void renderParticleFX(Level level, double x, double y, double z, double motionX, double motionY, double motionZ);

    public void onCast(Entity caster) {}
}
