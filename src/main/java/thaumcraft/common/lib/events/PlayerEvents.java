package thaumcraft.common.lib.events;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.api.baubles.BaublesApi;
import thaumcraft.api.baubles.IBauble;
import thaumcraft.api.capabilities.PlayerKnowledge.KnowledgeType;
import thaumcraft.api.items.IVisDiscountGear;
import thaumcraft.api.items.IWarpingGear;
import thaumcraft.api.items.RechargeHelper;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.common.container.BaublesContainer;
import thaumcraft.common.items.armor.ItemBootsTraveller;
import thaumcraft.common.lib.enchantment.EnumInfusionEnchantment;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModAttachments;
import thaumcraft.init.ModConfig;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModItems;
import thaumcraft.mixin.ExperienceOrbAccessor;

/** Port of 1.12.2 PlayerEvents, the parts about ported equipment. The baubles tick here too, as the mod Baubles did it. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class PlayerEvents {
    private static final Identifier RUNIC_LIMIT = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "runic_shield");
    private static final Map<Player, RunicShield> SHIELDS = new WeakHashMap<>();

    /** The absorption that grows back for vis, times in milliseconds. */
    private static final class RunicShield {
        int max;
        int lastCharge;
        long nextCycle;
    }

    private PlayerEvents() {}

    @SubscribeEvent
    static void afterTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        BaublesContainer baubles = BaublesApi.getBaubles(player);
        for (ItemStack stack : baubles.getItems()) {
            if (stack.getItem() instanceof IBauble bauble) {
                bauble.onWornTick(stack, player);
            }
        }
        if (!player.level().isClientSide()) {
            tickRunicShield(player, System.currentTimeMillis());
            if (player.tickCount % 20 == 0 && player.getAbilities().flying && !player.isSpectator() && !player.isCreative() && BiomeHandler.isOuterLands(player.level())) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                player.sendOverlayMessage(Component.translatable("tc.break.fly").withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
            }
            if (baubles.pollChanged(player)) {
                player.syncData(ModAttachments.BAUBLES);
            }
        }
    }

    public static int getRunicCharge(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.RUNIC.get(), 0);
    }

    static boolean hasRunicShield(Player player) {
        return SHIELDS.containsKey(player) && SHIELDS.get(player).max > 0;
    }

    /** 1.12 handleRunicArmor. */
    public static void tickRunicShield(Player player, long time) {
        RunicShield shield = SHIELDS.computeIfAbsent(player, p -> new RunicShield());
        if (player.tickCount % 20 == 0) {
            int max = 0;
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                max += slot.isArmor() ? getRunicCharge(player.getItemBySlot(slot)) : 0;
            }
            for (ItemStack stack : BaublesApi.getBaubles(player).getItems()) {
                max += getRunicCharge(stack);
            }
            if (shield.max > max) {
                player.setAbsorptionAmount(player.getAbsorptionAmount() - (shield.max - max));
            }
            shield.max = max;
            AttributeInstance limit = player.getAttribute(Attributes.MAX_ABSORPTION); // 1.12 knew no limit
            if (max > 0) {
                limit.addOrReplacePermanentModifier(new AttributeModifier(RUNIC_LIMIT, max, AttributeModifier.Operation.ADD_VALUE));
            } else {
                limit.removeModifier(RUNIC_LIMIT);
            }
        }
        if (shield.max <= 0) {
            return;
        }
        int charge = (int) player.getAbsorptionAmount();
        if (charge == 0 && shield.lastCharge > 0) {
            shield.nextCycle = time + ModConfig.SHIELD_WAIT.get();
            shield.lastCharge = 0;
        }
        BlockPos pos = player.blockPosition();
        int cost = ModConfig.SHIELD_COST.get();
        if (charge < shield.max && shield.nextCycle < time && !AuraHelper.shouldPreserveAura(player.level(), player, pos)
                && AuraHelper.getVis(player.level(), pos) >= cost) {
            AuraHelper.drainVis(player.level(), pos, cost, false);
            shield.nextCycle = time + ModConfig.SHIELD_RECHARGE.get();
            player.setAbsorptionAmount(charge + 1);
            shield.lastCharge = charge + 1;
        }
    }

    /** The headband of curiosity takes half of each orb for knowledge. */
    @SubscribeEvent
    static void onPickupXp(PlayerXpEvent.PickupXp event) {
        ExperienceOrb orb = event.getOrb();
        if (!(event.getEntity() instanceof ServerPlayer player) || orb.getValue() <= 1 || BaublesApi.isBaubleEquipped(player, ModItems.CURIOSITY_BAND.get()) < 0) {
            return;
        }
        ExperienceOrbAccessor access = (ExperienceOrbAccessor) orb;
        if (access.getCount() > 1) { // orbs of the same value merge now, the others keep theirs
            ExperienceOrb others = new ExperienceOrb(player.level(), orb.getX(), orb.getY(), orb.getZ(), orb.getValue());
            ((ExperienceOrbAccessor) others).setCount(access.getCount() - 1);
            player.level().addFreshEntity(others);
            access.setCount(1);
        }
        int taken = orb.getValue() / 2;
        access.callSetValue(orb.getValue() - taken);
        float roll = player.getRandom().nextFloat();
        KnowledgeType type = roll < 0.05 * taken ? KnowledgeType.THEORY : roll < 0.2 * taken ? KnowledgeType.OBSERVATION : null;
        if (type != null) {
            ResearchManager.addKnowledge(player, type, Util.getRandom(List.copyOf(ResearchCategories.CATEGORIES.keySet()), player.getRandom()), 1);
        }
    }

    /** The charm of undying, a totem that need not be held. */
    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        int slot = BaublesApi.isBaubleEquipped(player, ModItems.CHARM_UNDYING.get());
        if (slot < 0) {
            return;
        }
        ItemStack charm = BaublesApi.getBaubles(player).removeItem(slot, 1);
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.awardStat(Stats.ITEM_USED.get(Items.TOTEM_OF_UNDYING));
            CriteriaTriggers.USED_TOTEM.trigger(serverPlayer, charm);
        }
        player.setHealth(1.0F);
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
        player.level().broadcastEntityEvent(player, EntityEvent.PROTECTED_FROM_DEATH);
        event.setCanceled(true);
    }

    @SubscribeEvent
    static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameRules().get(GameRules.KEEP_INVENTORY)) {
            return;
        }
        for (ItemStack stack : BaublesApi.getBaubles(player).removeAllItems()) {
            ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getEyeY(), player.getZ(), stack);
            drop.setPickUpDelay(40);
            float speed = player.getRandom().nextFloat() * 0.5F;
            float angle = player.getRandom().nextFloat() * Mth.TWO_PI;
            drop.setDeltaMovement(-Mth.sin(angle) * speed, 0.2, Mth.cos(angle) * speed);
            event.getDrops().add(drop);
        }
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Pre event) {
        ItemBootsTraveller.tick(event.getEntity());
    }

    @SubscribeEvent
    static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player && ItemBootsTraveller.isCharged(player)) {
            player.addDeltaMovement(new Vec3(0.0, 0.275, 0.0));
        }
    }

    /** Not cancelled: a fall without damage still hurt in 1.12. */
    @SubscribeEvent
    static void onFall(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_FALL) && event.getEntity() instanceof Player player && ItemBootsTraveller.isWorn(player)) {
            float amount = event.getAmount() / 2.0F - 1.0F;
            event.setAmount(amount < 1.0F ? 0.0F : amount);
        } else if (event.getSource().is(DamageTypeTags.IS_FALL) && event.getEntity() instanceof Player player && BaublesApi.isBaubleEquipped(player, ModItems.CLOUD_RING.get()) >= 0) {
            float amount = event.getAmount() / 3.0F - 2.0F;
            event.setAmount(amount < 1.0F ? 0.0F : amount);
        }
    }

    /** The warp of worn or held gear. Infusion enchantments may add some of their own. */
    public static int getFinalWarp(ItemStack stack, @Nullable Player player) {
        int warp = stack.getItem() instanceof IWarpingGear gear ? gear.getWarp(stack, player) : 0;
        return warp + stack.getOrDefault(ModDataComponents.WARP.get(), 0);
    }

    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().getItem() instanceof IBauble bauble) {
            event.getToolTip().add(Component.translatable("name." + bauble.getBaubleType(event.getItemStack())).withStyle(ChatFormatting.GOLD));
        }
        int runic = getRunicCharge(event.getItemStack());
        if (runic > 0) {
            event.getToolTip().add(Component.translatable("item.runic.charge").append(" +" + runic).withStyle(ChatFormatting.GOLD));
        }
        int warp = getFinalWarp(event.getItemStack(), event.getEntity());
        if (warp > 0) {
            event.getToolTip().add(Component.translatable("item.warping").append(" " + warp).withStyle(ChatFormatting.DARK_PURPLE));
        }
        int discount = event.getItemStack().getItem() instanceof IVisDiscountGear gear ? gear.getVisDiscount(event.getItemStack(), event.getEntity()) : 0;
        if (discount > 0) {
            event.getToolTip().add(Component.translatable("tc.visdiscount").append(": " + discount + "%").withStyle(ChatFormatting.DARK_PURPLE));
        }
        int charge = RechargeHelper.getCharge(event.getItemStack());
        if (charge >= 0) {
            event.getToolTip().add(Component.translatable("tc.charge").append(" " + charge).withStyle(ChatFormatting.YELLOW));
        }
        AspectList essentia = event.getItemStack().getItem() instanceof IEssentiaContainerItem item ? item.getAspects(event.getItemStack()) : null;
        if (essentia != null) {
            for (Aspect aspect : essentia.getAspectsSortedByName()) {
                event.getToolTip().add(Component.literal(aspect.getName() + " x" + essentia.getAmount(aspect)));
            }
        }
        for (EnumInfusionEnchantment.Entry entry : EnumInfusionEnchantment.getInfusionEnchantments(event.getItemStack())) {
            MutableComponent line = Component.translatable("enchantment.infusion." + entry.id()).withStyle(ChatFormatting.GOLD);
            if (entry.id().maxLevel > 1) {
                line.append(" ").append(Component.translatable("enchantment.level." + entry.lvl()));
            }
            event.getToolTip().add(1, line);
        }
    }
}
