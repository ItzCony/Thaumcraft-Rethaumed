package thaumcraft.client.lib;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.api.baubles.BaublesApi;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.lib.network.PlayerFlagPayload;
import thaumcraft.init.ModItems;
import thaumcraft.mixin.LivingEntityAccessor;

/** Port of 1.12.2 ItemCloudRing.onWornTick: its wearer can jump once more in the air. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class CloudRingHandler {
    /** Null on the ground, true while the jump is still to be had. */
    private static Boolean canJump;

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || BaublesApi.isBaubleEquipped(player, ModItems.CLOUD_RING.get()) < 0) {
            return;
        }
        boolean pressed = Minecraft.getInstance().options.keyJump.consumeClick();
        boolean rested = ((LivingEntityAccessor) player).getNoJumpDelay() == 0;
        if (pressed && canJump == null) {
            canJump = true;
        }
        if (pressed && !player.onGround() && !player.isInWater() && rested && canJump) {
            canJump = false;
            jump(player);
        }
        if (player.onGround() && rested) {
            canJump = null;
        }
    }

    private static void jump(LocalPlayer player) {
        FXDispatcher.INSTANCE.drawBamf(player.getX(), player.getY() + 0.5, player.getZ(), 1.0F, 1.0F, 1.0F, false, false, Direction.UP);
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS,
                0.1F, 1.0F + (float) player.level().getRandom().nextGaussian() * 0.05F, false);
        Vec3 motion = new Vec3(player.getDeltaMovement().x, 0.75, player.getDeltaMovement().z);
        if (player.hasEffect(MobEffects.JUMP_BOOST)) {
            motion = motion.add(0.0, (player.getEffect(MobEffects.JUMP_BOOST).getAmplifier() + 1) * 0.1F, 0.0);
        }
        if (player.isSprinting()) {
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            motion = motion.add(-Mth.sin(yaw) * 0.2F, 0.0, Mth.cos(yaw) * 0.2F);
        }
        player.setDeltaMovement(motion);
        player.resetFallDistance();
        ClientPacketDistributor.sendToServer(new PlayerFlagPayload(PlayerFlagPayload.AIR_JUMP));
        CommonHooks.onLivingJump(player);
    }

    private CloudRingHandler() {}
}
