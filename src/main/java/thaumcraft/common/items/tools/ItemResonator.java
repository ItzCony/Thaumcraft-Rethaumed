package thaumcraft.common.items.tools;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.tiles.devices.TileCondenser;
import thaumcraft.common.tiles.essentia.TileTube;
import thaumcraft.common.tiles.essentia.TileTubeBuffer;

/** Port of 1.12.2 ItemResonator: tells the essentia and the suction of a tube or device. */
public class ItemResonator extends Item {
    public ItemResonator(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null || !(level.getBlockEntity(pos) instanceof IEssentiaTransport transport)) {
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        Direction side = context.getClickedFace();
        if (transport instanceof TileTube tube) {
            int hit = tube.subHit(player);
            side = hit >= 0 && hit < TileTube.CORE ? Direction.values()[hit] : side;
        }
        if (transport instanceof TileTubeBuffer buffer) {
            AspectList aspects = buffer.getAspects();
            for (Aspect aspect : aspects.getAspectsSortedByName()) {
                contents(player, aspects.getAmount(aspect), aspect);
            }
        } else {
            Aspect held = transport.getEssentiaType(side);
            if (held != null) {
                contents(player, transport.getEssentiaAmount(side), held);
            }
        }
        Aspect wanted = transport.getSuctionType(side);
        player.sendSystemMessage(Component.translatable("tc.resonator2", transport.getSuctionAmount(side),
                wanted == null ? Component.translatable("tc.resonator3") : wanted.getName()));
        level.playSound(null, pos, SoundEvents.SHIELD_BLOCK.value(), SoundSource.BLOCKS, 0.5F, 1.9F + level.getRandom().nextFloat() * 0.1F);
        if (transport instanceof TileCondenser condenser) {
            player.sendSystemMessage(Component.translatable("tc.condenser1", condenser.cost));
            player.sendSystemMessage(Component.translatable("tc.condenser2", condenser.interval, condenser.interval / 20));
        }
        return InteractionResult.SUCCESS;
    }

    private static void contents(Player player, int amount, Aspect aspect) {
        player.sendSystemMessage(Component.translatable("tc.resonator1", amount, aspect.getName()));
    }
}
