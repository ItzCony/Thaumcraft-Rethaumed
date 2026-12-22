package thaumcraft.common.items.casters;

import java.text.DecimalFormat;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.casters.CasterTriggerRegistry;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusPackage;
import thaumcraft.api.casters.ICaster;
import thaumcraft.api.casters.IInteractWithCaster;
import thaumcraft.common.lib.network.AuraPayload;
import thaumcraft.common.world.aura.AuraChunk;
import thaumcraft.common.world.aura.AuraHandler;
import thaumcraft.init.ModDataComponents;

/**
 * Port of 1.12.2 ItemCaster (the gauntlets). TODO(casters): what the plan and exchange foci need of it.
 */
public class ItemCaster extends Item implements ICaster {
    public ItemCaster(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public boolean consumeVis(ItemStack stack, Player player, float amount, boolean crafting, boolean simulate) {
        amount *= this.getConsumptionModifier(stack, player, crafting);
        if (AuraHandler.getVis(player.level(), player.blockPosition()) < amount) {
            return false;
        }
        if (!simulate) {
            AuraHandler.drainVis(player.level(), player.blockPosition(), amount, false);
        }
        return true;
    }

    @Override
    public float getConsumptionModifier(ItemStack stack, @Nullable Player player, boolean crafting) {
        return Math.max(1.0F - (player == null ? 0.0F : CasterManager.getTotalVisDiscount(player)), 0.1F);
    }

    @Override
    public @Nullable ItemFocus getFocus(ItemStack stack) {
        return this.getFocusStack(stack).getItem() instanceof ItemFocus focus ? focus : null;
    }

    @Override
    public ItemStack getFocusStack(ItemStack stack) {
        ItemStackTemplate focus = stack.get(ModDataComponents.FOCUS.get());
        return focus == null ? ItemStack.EMPTY : focus.create();
    }

    @Override
    public void setFocus(ItemStack stack, ItemStack focus) {
        stack.set(ModDataComponents.FOCUS.get(), focus.isEmpty() ? null : ItemStackTemplate.fromNonEmptyStack(focus));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        ItemStack focus = this.getFocusStack(stack);
        if (focus.isEmpty()) {
            return;
        }
        MutableComponent cost = Component.translatable("tc.vis.cost").append(" ").withStyle(ChatFormatting.ITALIC, ChatFormatting.AQUA);
        float vis = ItemFocus.getVisCost(focus);
        builder.accept(vis > 0.0F ? Component.empty().append(cost)
                .append(new DecimalFormat("#######.#").format(vis) + " ").append(Component.translatable("item.Focus.cost1")) : cost);
        builder.accept(focus.getHoverName().copy().withStyle(ChatFormatting.BOLD, ChatFormatting.ITALIC, ChatFormatting.GREEN));
        focus.getItem().appendHoverText(focus, context, display, builder, flag);
    }

    /** Shows the aura on the dial. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (owner.tickCount % 10 == 0 && owner instanceof ServerPlayer player
                && (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND)) {
            AuraChunk aura = AuraHandler.getAuraChunk(level, player.blockPosition());
            if (aura != null) {
                PacketDistributor.sendToPlayer(player, new AuraPayload(aura.getBase(), aura.getVis(), aura.getFlux()));
            }
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack focus = this.getFocusStack(stack);
        if (focus.isEmpty() || CasterManager.isOnCooldown(player)) {
            return super.use(level, player, hand);
        }
        CasterManager.setCooldown(player, ItemFocus.getActivationTime(focus));
        FocusPackage pack = ItemFocus.getPackage(focus);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (pack == null || !this.consumeVis(stack, player, ItemFocus.getVisCost(focus), false, false)) {
            return InteractionResult.FAIL;
        }
        FocusEngine.castFocusPackage(player, pack);
        return InteractionResult.SUCCESS;
    }

    /** Only another focus shows. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return oldStack.getItem() != newStack.getItem()
                || !Objects.equals(oldStack.get(ModDataComponents.FOCUS.get()), newStack.get(ModDataComponents.FOCUS.get()));
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        BlockPos pos = context.getClickedPos();
        if (context.getLevel().getBlockEntity(pos) instanceof IInteractWithCaster device) {
            return device.onCasterRightClick(context.getLevel(), stack, player, pos, context.getClickedFace(), context.getHand())
                    ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        BlockState state = context.getLevel().getBlockState(pos);
        if (CasterTriggerRegistry.hasTrigger(state)) {
            return CasterTriggerRegistry.performTrigger(context.getLevel(), stack, player, pos, context.getClickedFace(), state)
                    ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }
}
