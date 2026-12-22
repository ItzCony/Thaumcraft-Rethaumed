package thaumcraft.common.items.casters.foci;

import java.util.Arrays;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.FocusEffect;
import thaumcraft.api.casters.FocusMedium;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.common.lib.network.fx.FocusEffectPayload;
import thaumcraft.common.lib.utils.EntityUtils;

/** Port of 1.12.2 FocusMediumTouch: as far as a hand reaches. */
public class FocusMediumTouch extends FocusMedium {
    @Override
    public String getResearch() {
        return "BASEAUROMANCY";
    }

    @Override
    public String getKey() {
        return "thaumcraft.TOUCH";
    }

    @Override
    public int getComplexity() {
        return 2;
    }

    @Override
    public EnumSupplyType[] willSupply() {
        return new EnumSupplyType[] {EnumSupplyType.TRAJECTORY, EnumSupplyType.TARGET};
    }

    @Override
    public Aspect getAspect() {
        return Aspect.AVERSION;
    }

    protected double range() {
        return this.getPackage().getCaster() instanceof Player player ? player.blockInteractionRange() : Player.DEFAULT_BLOCK_INTERACTION_RANGE;
    }

    /** The first thing in the way, null when there is none. */
    private @Nullable HitResult hit(Trajectory trajectory) {
        Level level = this.getPackage().world;
        Vec3 direction = trajectory.direction().normalize();
        HitResult hit = EntityUtils.getPointedEntityRay(level, this.getPackage().getCaster(), trajectory.source(), direction,
                0.25, this.range(), 0.25F, false);
        if (hit == null) {
            hit = level.clip(new ClipContext(trajectory.source(), trajectory.source().add(direction.scale(this.range())),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
        }
        return hit.getType() == HitResult.Type.MISS ? null : hit;
    }

    /** Where it ends. sic: at an entity it is as far as the feet, but straight on. */
    protected Vec3 end(Trajectory trajectory) {
        HitResult hit = this.hit(trajectory);
        if (hit != null && !(hit instanceof EntityHitResult)) {
            return hit.getLocation();
        }
        double distance = hit instanceof EntityHitResult entity ? trajectory.source().distanceTo(entity.getEntity().position()) : this.range();
        return trajectory.source().add(trajectory.direction().normalize().scale(distance));
    }

    @Override
    public Trajectory[] supplyTrajectories() {
        return this.getParent() == null ? new Trajectory[0] : Arrays.stream(this.getParent().supplyTrajectories())
                .map(t -> new Trajectory(this.end(t), t.direction().normalize())).toArray(Trajectory[]::new);
    }

    @Override
    public HitResult[] supplyTargets() {
        return this.getParent() == null || !(this.getPackage().getCaster() instanceof Player) ? new HitResult[0]
                : Arrays.stream(this.getParent().supplyTrajectories()).flatMap(t -> Stream.ofNullable(this.hit(t))).toArray(HitResult[]::new);
    }

    @Override
    public boolean execute(Trajectory trajectory) {
        FocusEffect[] effects = this.getPackage().getFocusEffects();
        if (effects.length > 0) {
            Vec3 from = trajectory.source();
            PacketDistributor.sendToPlayersNear((ServerLevel) this.getPackage().world, null, from.x, from.y, from.z, 64.0,
                    new FocusEffectPayload(from, trajectory.direction().scale(0.5), Arrays.stream(effects).map(FocusEffect::getKey).toList()));
        }
        return true;
    }
}
