package thaumcraft.common.blocks.essentia;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.common.tiles.essentia.TileAlembic;
import thaumcraft.common.tiles.essentia.TileJarFillable;
import thaumcraft.init.ModDataComponents;

/** Port of 1.12.2 BlockJarItem: the item keeps the essentia and the label, and can be filled straight from an alembic. */
public class BlockJarItem extends BlockItem implements IEssentiaContainerItem {
    public BlockJarItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean ignoreContainedAspects() {
        return false;
    }

    private int stored(ItemStack stack) {
        AspectList aspects = this.getAspects(stack);
        return aspects == null ? 0 : aspects.visSize();
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || !(level.getBlockEntity(context.getClickedPos()) instanceof TileAlembic alembic) || alembic.aspect == null) {
            return InteractionResult.PASS;
        }

        Aspect aspect = alembic.aspect;
        Aspect filter = stack.get(ModDataComponents.ASPECT_FILTER);
        int base = this.stored(stack);
        int amount = Math.min(alembic.amount, TileJarFillable.CAPACITY - base);
        if (filter != null && filter != aspect || base > 0 && this.getAspects(stack).getAspects()[0] != aspect || amount <= 0) {
            return InteractionResult.FAIL;
        }

        if (alembic.takeFromContainer(aspect, amount)) {
            ItemStack filled = stack.copyWithCount(1);
            this.setAspects(filled, new AspectList().add(aspect, base + amount));
            // false: also in creative the jar in the hand is the one that fills up
            player.setItemInHand(context.getHand(), ItemUtils.createFilledResult(stack, player, filled, false));
            level.playSound(player, player.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.25F, 1.0F);
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return this.stored(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Mth.clamp(Math.round(13.0F * this.stored(stack) / TileJarFillable.CAPACITY), 0, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb((float) this.stored(stack) / TileJarFillable.CAPACITY / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        Aspect filter = stack.get(ModDataComponents.ASPECT_FILTER);
        if (filter != null) {
            builder.accept(Component.literal(filter.getName()).withStyle(ChatFormatting.DARK_PURPLE));
        }

        super.appendHoverText(stack, context, display, builder, flag);
    }
}
