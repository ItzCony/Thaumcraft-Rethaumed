package thaumcraft.common.items.tools;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.ThaumcraftMaterials;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 ItemElementalSword: used, it lifts its owner on a whirlwind that keeps everyone else away. */
public class ItemElementalSword extends Item {
    private static final double RANGE = 2.5;

    public ItemElementalSword(Properties properties) {
        super(properties.sword(ThaumcraftMaterials.TOOLMAT_ELEMENTAL, 3.0F, -2.4F));
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        int ticks = this.getUseDuration(stack, user) - remaining;
        Vec3 speed = user.getDeltaMovement();
        double up = speed.y;
        if (up < 0.0) {
            up /= 1.2F;
            user.fallDistance /= 1.2F;
        }
        up += 0.08F;
        user.setDeltaMovement(speed.x, up > 0.5 ? 0.2F : up, speed.z);
        if (user instanceof ServerPlayer player) {
            player.connection.resetFlyingTicks();
        }

        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, user.getBoundingBox().inflate(RANGE))) {
            if (other != user && !(other instanceof Player) && other != user.getVehicle()) {
                Vec3 way = other.position().subtract(user.position());
                other.setDeltaMovement(other.getDeltaMovement().add(way.scale(1.0 / 2.5 / (way.length() + 0.1))));
            }
        }

        RandomSource rand = level.getRandom();
        if (level.isClientSide()) {
            int floor = user.onGround() ? Mth.floor(user.getY()) : (int) (user.getY() - 2.0);
            for (int i = 0; i < 5; i++) {
                FXDispatcher.INSTANCE.smokeSpiral(user.getX(), user.getY() + user.getBbHeight() / 2.0F, user.getZ(), 1.5F, rand.nextInt(360), floor, 0xDDDDDD);
            }
            if (user.onGround()) {
                float angle = rand.nextFloat() * Mth.TWO_PI;
                level.addParticle(ParticleTypes.SMOKE, user.getX(), user.getY() + 0.1F, user.getZ(), -Mth.sin(angle) / 5.0F, 0.0, Mth.cos(angle) / 5.0F);
            }
        } else if (ticks % 20 == 0) {
            user.playSound(ModSounds.WIND.get(), 0.5F, 0.9F + rand.nextFloat() * 0.2F);
        }
        if (ticks % 20 == 0) {
            stack.hurtAndBreak(1, user, user.getUsedItemHand().asEquipmentSlot());
        }
    }
}
