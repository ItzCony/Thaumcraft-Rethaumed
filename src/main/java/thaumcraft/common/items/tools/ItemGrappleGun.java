package thaumcraft.common.items.tools;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.items.IRechargable;
import thaumcraft.api.items.RechargeHelper;
import thaumcraft.common.entities.projectile.EntityGrapple;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 ItemGrappleGun: shoots a globe on a rope that pulls the shooter to whatever it hits. */
public class ItemGrappleGun extends Item implements IRechargable {
    public ItemGrappleGun(Properties properties) {
        super(properties);
    }

    @Override
    public int getMaxCharge(ItemStack stack, @Nullable LivingEntity user) {
        return 100;
    }

    @Override
    public EnumChargeDisplay showInHud(ItemStack stack, @Nullable LivingEntity user) {
        return EnumChargeDisplay.NORMAL;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (stack.has(ModDataComponents.LOADED.get()) && !EntityGrapple.isOut(owner)) {
            stack.remove(ModDataComponents.LOADED.get());
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.playSound(ModSounds.ICE.get(), 3.0F, 0.8F + level.getRandom().nextFloat() * 0.1F);
        if (!level.isClientSide() && RechargeHelper.getCharge(stack) > 0) {
            EntityGrapple grapple = new EntityGrapple(level, player, hand);
            grapple.shootFromRotation(player, player.getXRot(), player.getYRot(), -5.0F, 1.5F, 0.0F);
            float turn = (player.getYRot() - 0.5F) * Mth.DEG_TO_RAD;
            int side = hand == InteractionHand.MAIN_HAND ? 1 : -1;
            Vec3 look = player.getLookAngle();
            // 1.12 added the height of the look to z
            grapple.setPos(grapple.getX() - Mth.cos(turn) * 0.2F * side + look.x, grapple.getY() + look.y, grapple.getZ() - Mth.sin(turn) * 0.3F * side + look.z);
            if (level.addFreshEntity(grapple)) {
                RechargeHelper.consumeCharge(stack, player, 1);
                stack.set(ModDataComponents.LOADED.get(), Unit.INSTANCE);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return oldStack.getItem() != newStack.getItem() || oldStack.has(ModDataComponents.LOADED.get()) != newStack.has(ModDataComponents.LOADED.get());
    }
}
