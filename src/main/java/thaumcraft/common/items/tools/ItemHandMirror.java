package thaumcraft.common.items.tools;

import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import thaumcraft.common.blocks.devices.BlockMirror;
import thaumcraft.common.container.ContainerHandMirror;
import thaumcraft.common.tiles.devices.TileMirror;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 ItemHandMirror: what is pushed through its glass comes out of the magic mirror it is linked to. */
public class ItemHandMirror extends Item {
    public ItemHandMirror(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModDataComponents.MIRROR_LINK);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockEntity(pos) instanceof TileMirror)) {
            // 1.12 left the block alone and used the mirror itself
            InteractionResult used = context.getPlayer() == null ? InteractionResult.FAIL : this.use(level, context.getPlayer(), context.getHand());
            return used == InteractionResult.PASS ? InteractionResult.FAIL : used;
        }
        if (context.getPlayer() instanceof ServerPlayer player) {
            stack.set(ModDataComponents.MIRROR_LINK, GlobalPos.of(level.dimension(), pos.immutable()));
            level.playSound(null, pos, ModSounds.JAR.get(), SoundSource.BLOCKS, 1.0F, 2.0F);
            player.sendSystemMessage(Component.translatable("tc.handmirrorlinked"));
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.has(ModDataComponents.MIRROR_LINK)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server && target(stack, server) != null) {
            server.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ContainerHandMirror(id, inventory, stack), stack.getHoverName()));
        }
        return InteractionResult.CONSUME;
    }

    /** The mirror at the other end. When it is gone, the link is broken and the player told so. */
    private static @Nullable TileMirror target(ItemStack stack, ServerPlayer player) {
        GlobalPos link = stack.get(ModDataComponents.MIRROR_LINK);
        ServerLevel level = link == null ? null : player.level().getServer().getLevel(link.dimension());
        if (level == null) {
            return null;
        }
        if (level.getBlockEntity(link.pos()) instanceof TileMirror mirror) {
            return mirror;
        }
        stack.remove(ModDataComponents.MIRROR_LINK);
        playSound(player, ModSounds.ZAP.get(), 1.0F, 0.8F);
        player.sendSystemMessage(Component.translatable("tc.handmirrorerror"));
        return null;
    }

    /** @return false when there is no mirror at the other end, and the items stay */
    public static boolean transport(ItemStack mirror, ItemStack items, ServerPlayer player) {
        TileMirror target = target(mirror, player);
        if (target == null) {
            return false;
        }
        target.receive(items);
        playSound(player, SoundEvents.ENDERMAN_TELEPORT, 0.1F, 1.0F);
        return true;
    }

    private static void playSound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        GlobalPos link = stack.get(ModDataComponents.MIRROR_LINK);
        if (link != null) {
            builder.accept(Component.translatable("tc.handmirrorlinkedto").append(" " + BlockMirror.Item.describe(link)));
        }
        super.appendHoverText(stack, context, display, builder, flag);
    }
}
