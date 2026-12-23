package thaumcraft.common.items.consumables;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.items.ItemGenericEssentiaContainer;
import thaumcraft.common.tiles.essentia.TileEssentiaStorage;
import thaumcraft.common.tiles.essentia.TileJarFillable;

/** Port of 1.12.2 ItemPhial: carries 10 points of essentia; empty and filled were two metadata values. */
public class ItemPhial extends ItemGenericEssentiaContainer {
    public ItemPhial(Properties properties) {
        super(10, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        AspectList aspects = this.getAspects(stack);
        return aspects == null ? super.getName(stack)
                : Component.translatable(this.getDescriptionId() + ".filled", aspects.getAspects()[0].getName());
    }

    /** Unlike vis crystals, a phial without aspects is simply empty. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {}

    @Override
    public void onCraftedBy(ItemStack stack, Player player) {}

    /** Whoever sneaks with a phial still reaches the block, as the banner that forgets its aspect. */
    @Override
    public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
        return true;
    }

    /** Fill from an alembic or a jar, or empty into a jar. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null || !(level.getBlockEntity(pos) instanceof TileEssentiaStorage tile)) {
            return InteractionResult.PASS;
        }

        AspectList contents = this.getAspects(stack);
        ItemStack result;
        if (contents == null) {
            Aspect aspect = tile.aspect;
            if (!tile.takeFromContainer(aspect, this.base)) {
                return InteractionResult.PASS;
            }

            result = this.makeStack(aspect);
        } else {
            if (!(tile instanceof TileJarFillable) || tile.amount > tile.capacity - this.base
                    || tile.addToContainer(contents.getAspects()[0], this.base) > 0) {
                return InteractionResult.PASS;
            }

            result = new ItemStack(this);
        }

        player.setItemInHand(context.getHand(), ItemUtils.createFilledResult(stack, player, result));
        level.playSound(player, player.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.25F, 1.0F);
        return InteractionResult.SUCCESS;
    }
}
