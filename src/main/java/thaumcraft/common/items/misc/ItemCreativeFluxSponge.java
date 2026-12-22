package thaumcraft.common.items.misc;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.entities.EntityFluxRift;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 ItemCreativeFluxSponge. Its texts are not translated there either. */
public class ItemCreativeFluxSponge extends Item {
    public ItemCreativeFluxSponge(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.literal("Right-click to drain all").withStyle(ChatFormatting.GREEN));
        builder.accept(Component.literal("flux from 9x9 chunk area").withStyle(ChatFormatting.GREEN));
        builder.accept(Component.literal("Also removes flux rifts").withStyle(ChatFormatting.DARK_AQUA));
        builder.accept(Component.literal("if used while sneaking.").withStyle(ChatFormatting.DARK_AQUA));
        builder.accept(Component.literal("Creative only").withStyle(ChatFormatting.DARK_PURPLE));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            level.playLocalSound(player.getX(), player.getY(), player.getZ(), ModSounds.CRAFTSTART.get(), SoundSource.PLAYERS, 0.15F, 1.0F, false);
        } else if (player instanceof ServerPlayer) {
            int drained = 0;
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    drained = (int) (drained + AuraHelper.drainFlux(level, player.blockPosition().offset(16 * x, 0, 16 * z), 500.0F, false));
                }
            }
            player.sendSystemMessage(Component.literal(drained + " flux drained from 81 chunks.").withStyle(ChatFormatting.GREEN));
            if (player.isShiftKeyDown()) {
                List<EntityFluxRift> rifts = level.getEntitiesOfClass(EntityFluxRift.class, new AABB(player.position(), player.position()).inflate(32.0));
                rifts.forEach(Entity::discard);
                player.sendSystemMessage(Component.literal(rifts.size() + " flux rifts removed.").withStyle(ChatFormatting.DARK_AQUA));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
