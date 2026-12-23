package thaumcraft.common.golems;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.golems.ISealDisplayer;
import thaumcraft.api.golems.seals.SealPos;
import thaumcraft.common.container.SealBaseContainer;
import thaumcraft.common.golems.seals.SealEntity;
import thaumcraft.common.golems.seals.SealHandler;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 ItemGolemBell: opens the window of a seal or takes the seal off; golems know themselves what to do with it. */
public class ItemGolemBell extends Item implements ISealDisplayer {
    // TODO(golems): crouching it opens the logistics window for whoever knows GOLEMLOGISTICS
    private static final double RANGE = 5.0;

    public ItemGolemBell(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.swing(hand);
        if (!(level instanceof ServerLevel server)) {
            player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6F, 1.0F + level.getRandom().nextFloat() * 0.1F);
            return InteractionResult.PASS;
        }
        HitResult hit = ProjectileUtil.getHitResultOnViewVector(player, entity -> !entity.isSpectator() && entity.isPickable(), player.blockInteractionRange());
        if (hit.getType() == HitResult.Type.MISS) {
            return InteractionResult.PASS;
        }
        SealEntity seal = getSeal(player);
        if (seal != null) {
            ring(server, (ServerPlayer) player, seal);
        }
        return InteractionResult.FAIL;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        player.swing(context.getHand());
        SealEntity seal = SealHandler.getSealEntity(context.getLevel(), new SealPos(context.getClickedPos(), context.getClickedFace()));
        if (seal == null || !(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.PASS;
        }
        ring(level, (ServerPlayer) player, seal);
        return InteractionResult.SUCCESS;
    }

    private static void ring(ServerLevel level, ServerPlayer player, SealEntity seal) {
        if (player.isShiftKeyDown()) {
            SealHandler.removeSealEntity(level, seal.getSealPos(), false);
            level.playSound(null, seal.getSealPos().pos(), ModSounds.ZAP.get(), SoundSource.BLOCKS, 0.5F, 1.0F);
        } else {
            SealBaseContainer.open(player, seal);
        }
    }

    /** The first seal the player looks at, also through whatever is in front of it. */
    public static @Nullable SealEntity getSeal(Player player) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getViewVector(1.0F).scale(RANGE));
        return BlockGetter.traverseBlocks(from, to, player.level(), (level, pos) -> {
            BlockHitResult side = AABB.clip(List.of(new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0)), from, to, pos);
            return side == null ? null : SealHandler.getSealEntity(level, new SealPos(pos.immutable(), side.getDirection()));
        }, level -> null);
    }
}
