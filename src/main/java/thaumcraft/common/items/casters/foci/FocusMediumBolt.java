package thaumcraft.common.items.casters.foci;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.lib.network.fx.ZapPayload;

/** Port of 1.12.2 FocusMediumBolt: a touch that reaches 16 blocks, seen as lightning. */
public class FocusMediumBolt extends FocusMediumTouch {
    @Override
    public String getResearch() {
        return "FOCUSBOLT";
    }

    @Override
    public String getKey() {
        return "thaumcraft.BOLT";
    }

    @Override
    public int getComplexity() {
        return 5;
    }

    @Override
    public Aspect getAspect() {
        return Aspect.ENERGY;
    }

    @Override
    protected double range() {
        return 16.0;
    }

    @Override
    public boolean execute(Trajectory trajectory) {
        Vec3 from = trajectory.source();
        PacketDistributor.sendToPlayersNear((ServerLevel) this.getPackage().world, null, from.x, from.y, from.z, 64.0,
                new ZapPayload(from, this.end(trajectory), ItemFocus.mixColors(this.getPackage().getFocusEffects()), this.getPackage().getPower() * 0.66F));
        return true;
    }
}
