package thaumcraft.common.items.casters.foci;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.api.casters.Trajectory;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.lib.events.BlockBreaker;

/** Port of 1.12.2 FocusEffectBreak: breaks blocks, the slower the harder they are. */
public class FocusEffectBreak extends FocusEffectBase {
    public FocusEffectBreak() {
        super("BREAK", "FOCUSBREAK", Aspect.ENTROPY);
    }

    @Override
    public int getComplexity() {
        return this.getSettingValue("power") * 3 + this.getSettingValue("silk") * 4
                + (this.getSettingValue("fortune") == 0 ? 0 : (this.getSettingValue("fortune") + 1) * 3);
    }

    @Override
    public boolean execute(HitResult target, @Nullable Trajectory trajectory, float finalPower, int num) {
        if (!(target instanceof BlockHitResult hit)) {
            return false;
        }
        BlockPos pos = hit.getBlockPos();
        this.impact(Vec3.atCenterOf(pos));
        boolean silk = this.getSettingValue("silk") > 0;
        int fortune = this.getSettingValue("fortune");
        float strength = this.getSettingValue("power") * finalPower;
        BlockState state = this.level().getBlockState(pos);
        float durability = Mth.sqrt(state.getDestroySpeed(this.level(), pos) * 100.0F);
        if (this.getPackage().getCaster() instanceof ServerPlayer player) {
            BlockBreaker.add(this.level(), pos, state, player, true, silk, fortune, strength, durability,
                    (int) (durability / strength / 3.0F * num), 0.25F + (silk ? 0.25F : 0.0F) + fortune * 0.1F);
        }
        return true;
    }

    @Override
    public NodeSetting[] createSettings() {
        return new NodeSetting[] {range("power", "focus.break.power", 1, 5), fortune(), silk()};
    }

    @Override
    public void onCast(Entity caster) {
        castSound(caster, SoundEvents.END_GATEWAY_SPAWN, 0.1F, 2.0F + gaussian(caster, 0.05F));
    }

    @Override
    public void renderParticleFX(Level level, double x, double y, double z, double motionX, double motionY, double motionZ) {
        RandomSource random = level.getRandom();
        FXDispatcher.GenPart part = new FXDispatcher.GenPart();
        part.age = 6 + random.nextInt(6);
        part.partStart = 704 + random.nextInt(4) * 3;
        part.partNum = 3;
        part.slowDown = 0.8;
        part.scale = new float[] {(float) (1.7F + random.nextGaussian() * 0.3F)};
        FXDispatcher.INSTANCE.drawGenericParticles(x, y, z, motionX, motionY, motionZ, part);
    }
}
