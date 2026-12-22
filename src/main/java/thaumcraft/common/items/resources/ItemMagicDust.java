package thaumcraft.common.items.resources;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import thaumcraft.api.crafting.IDustTrigger;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 ItemMagicDust (Salis Mundus): using it on a block runs the first matching {@link IDustTrigger}
 * (cauldron to crucible, ...). Runs before the block's own interaction, as 1.12 onItemUseFirst did.
 */
public class ItemMagicDust extends Item {
    public ItemMagicDust(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        if (!player.mayUseItemAt(pos, side, stack)) {
            return InteractionResult.FAIL;
        }
        if (player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        for (IDustTrigger trigger : IDustTrigger.TRIGGERS) {
            IDustTrigger.Placement place = trigger.getValidFace(level, player, pos, side);
            if (place != null) {
                if (level instanceof ServerLevel serverLevel) {
                    stack.consume(1, player);
                    trigger.execute(serverLevel, player, pos, place, side);
                } else {
                    doSparkles(level, player, context.getHand(), pos, context.getClickLocation(), trigger, place);
                }
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    private static void doSparkles(Level level, Player player, InteractionHand hand, BlockPos pos, Vec3 hit, IDustTrigger trigger, IDustTrigger.Placement place) {
        RandomSource rand = level.getRandom();
        Vec3 from = posToHand(player, hand);
        Vec3 path = Vec3.atCenterOf(pos).subtract(from);
        for (int a = 0; a < 50; a++) {
            boolean floaty = a < 50 / 3;
            FXDispatcher.INSTANCE.drawSimpleSparkle(rand, from.x, from.y, from.z, path.x / 6.0 + rand.nextGaussian() * 0.05,
                    path.y / 6.0 + rand.nextGaussian() * 0.05 + (floaty ? 0.05 : 0.15), path.z / 6.0 + rand.nextGaussian() * 0.05, 0.5F,
                    1.0F, Mth.nextInt(rand, 189, 255) / 255.0F, Mth.nextInt(rand, 64, 255) / 255.0F, rand.nextInt(5),
                    floaty ? 0.3F + rand.nextFloat() * 0.5F : 0.85F, floaty ? 0.2F : 0.5F, 16);
        }
        level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(), ModSounds.DUST.get(), SoundSource.PLAYERS, 0.33F,
                1.0F + (float) rand.nextGaussian() * 0.05F, false);
        for (BlockPos p : trigger.sparkle(level, player, pos, place)) {
            FXDispatcher.INSTANCE.drawBlockSparkles(p, hit);
        }
    }

    /** 1.12 EntityUtils.posToHand: roughly where the hand holding the item is. */
    private static Vec3 posToHand(Player player, InteractionHand hand) {
        boolean right = (player.getMainArm() == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND);
        float yaw = (player.getYRot() + (right ? 0.0F : 180.0F)) * Mth.DEG_TO_RAD;
        Vec3 look = player.getLookAngle();
        double x = player.getX() - Mth.cos(yaw) * 0.3 + look.x * 0.3;
        double y = player.getY() + player.getBbHeight() / 2.0 + 0.25 + look.y * 0.3;
        double z = player.getZ() - Mth.sin(yaw) * 0.3 + look.z * 0.3;
        return new Vec3(x, y, z);
    }
}
