package thaumcraft.common.golems;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import thaumcraft.api.golems.IGolemAPI;
import thaumcraft.common.lib.utils.InventoryUtils;

/** Port of 1.12.2 GolemInteractionHelper: golems that use their hands like a player. */
public final class GolemInteractionHelper {
    private static final GameProfile PROFILE = UUIDUtil.createOfflineProfile("FakeThaumcraftGolem");

    /** Someone who stands where the golem does. */
    public static ServerPlayer fakePlayer(ServerLevel level, IGolemAPI golem) {
        FakePlayer player = FakePlayerFactory.get(level, PROFILE);
        player.setGameMode(GameType.SURVIVAL);
        Entity entity = golem.getGolemEntity();
        player.snapTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot());
        return player;
    }

    /**
     * Clicks a block with the stack; what the player holds afterwards the golem takes or drops.
     * It steps aside when it is in the way of a block it places; 1.12 looked for it at the origin of the world.
     */
    public static void golemClick(ServerLevel level, IGolemAPI golem, BlockPos pos, Direction face, ItemStack stack, boolean sneaking, boolean rightClick) {
        ServerPlayer player = fakePlayer(level, golem);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(sneaking);
        if (rightClick) {
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
            Entity body = golem.getGolemEntity();
            if (stack.getItem() instanceof BlockItem && body.getBoundingBox().intersects(new AABB(pos.relative(face)))) {
                body.setPos(body.position().add(face.getUnitVec3()));
            }
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        } else {
            player.gameMode.handleBlockBreakAction(pos, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, face, level.getMaxY(), 0);
        }
        player.setShiftKeyDown(false);
        golem.addRankXp(1);
        Container inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack left = inventory.removeItemNoUpdate(i);
            if (golem.canCarry(left, true)) {
                left = golem.holdItem(left);
            }
            InventoryUtils.dropItemAtEntity(level, left, golem.getGolemEntity());
        }
        golem.swingArm();
    }

    private GolemInteractionHelper() {}
}
