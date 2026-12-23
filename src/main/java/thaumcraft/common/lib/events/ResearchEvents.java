package thaumcraft.common.lib.events;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.capabilities.PlayerKnowledge;
import thaumcraft.api.capabilities.PlayerWarp;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.common.lib.network.ResearchReloadPayload;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModConfig;
import thaumcraft.init.ModItems;

/** The research parts of 1.12.2 PlayerEvents, CraftingEvents, EntityEvents and ConfigResearch.checkPeriodicStuff. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class ResearchEvents {
    private static final int MILESTONE_INTERVAL = 200;
    /** 1.12: 0.4 of the 256 blocks a world was high; the sea level has not moved since. */
    private static final double UP_HIGH = 102.4;

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        ServerPlayer player = (ServerPlayer) event.getEntity();
        if (ResearchCategories.isReplaced(player.registryAccess())) {
            PacketDistributor.sendToPlayer(player, new ResearchReloadPayload(List.copyOf(ResearchCategories.getResearch(player))));
        }
        ResearchManager.unlockAutomatic(player);
    }

    @SubscribeEvent
    static void onPickup(ItemEntityPickupEvent.Post event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = event.getOriginalStack();
        if (stack.is(ModItems.CRYSTAL_ESSENCE) && ResearchManager.addResearch(player, "!gotcrystals")) {
            player.sendSystemMessage(Component.translatable("got.crystals").withStyle(ChatFormatting.DARK_PURPLE));
            if (ModConfig.NO_SLEEP.get()) {
                giveDreamJournal(player);
            }
        }
        if (stack.is(ModItems.THAUMONOMICON)) {
            ResearchManager.addResearch(player, "!gotthaumonomicon");
        }
    }

    /** Whoever sleeps after having held a vis crystal dreams of Salis Mundus and writes it down. */
    @SubscribeEvent
    static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ThaumcraftCapabilities.getKnowledge(player).isResearchKnown("!gotcrystals")) {
            giveDreamJournal(player);
        }
    }

    private static void giveDreamJournal(ServerPlayer player) {
        if (ResearchManager.addResearch(player, "!gotdream")) {
            player.getInventory().placeItemBackInInventory(dreamJournal(player));
            player.sendSystemMessage(Component.translatable("got.dream").withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    private static ItemStack dreamJournal(ServerPlayer player) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        List<Filterable<Component>> pages = List.of(1, 2, 3).stream()
                .map(i -> Filterable.<Component>passThrough(Component.translatable("book.start." + i))).toList();
        // titles are plain strings, so as in 1.12 the server's language decides
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough(Component.translatable("book.start.title").getString(32)),
                player.getScoreboardName(), 3, pages, true));
        return book;
    }

    @SubscribeEvent
    static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.getCrafting().isEmpty()) {
            // 1.12 ConfigResearch.initWarp: the only thing whose making alone gives warp
            if (event.getCrafting().is(ModBlocks.JAR_BRAIN.asItem()) && !ModConfig.WUSS_MODE.get()) {
                WarpEvents.addWarp(player, PlayerWarp.WarpType.NORMAL, 1);
            }
            ResearchManager.onCrafted(player, event.getCrafting());
        }
    }

    @SubscribeEvent
    static void onHurt(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getSource().is(DamageTypeTags.IS_FIRE) && ThaumcraftCapabilities.knowsResearchStrict(player, "BASEAUROMANCY@2")) {
            milestone(player, "f_onfire", "got.onfire");
        }
        Entity direct = event.getSource().getDirectEntity();
        if (direct != null && ThaumcraftCapabilities.knowsResearchStrict(player, "FOCUSPROJECTILE@2")) {
            if (direct instanceof AbstractArrow) milestone(player, "f_arrow", "got.projectile");
            if (direct instanceof AbstractHurtingProjectile) milestone(player, "f_fireball", "got.projectile");
            if (direct instanceof LlamaSpit) milestone(player, "f_spit", "got.projectile");
        }
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % MILESTONE_INTERVAL == 0) {
            checkMilestones(player);
        }
    }

    public static void checkMilestones(ServerPlayer player) {
        var biome = player.level().getBiome(player.blockPosition());
        if (biome.is(BiomeTags.IS_NETHER)) milestone(player, "m_hellandback", "got.hellandback");
        if (biome.is(BiomeTags.IS_END)) milestone(player, "m_endoftheworld", "got.endoftheworld");

        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        if (knowledge.isResearchKnown("UNLOCKAUROMANCY@1") && !knowledge.isResearchKnown("UNLOCKAUROMANCY@2")) {
            if (player.getY() < player.level().getMinY() + 10) milestone(player, "m_deepdown", "got.deepdown");
            if (player.getY() > UP_HIGH) milestone(player, "m_uphigh", "got.uphigh");
        }

        var stats = player.getStats();
        if (stats.getValue(Stats.CUSTOM.get(Stats.WALK_ONE_CM)) > 160000) ResearchManager.addResearch(player, "m_walker");
        if (stats.getValue(Stats.CUSTOM.get(Stats.SPRINT_ONE_CM)) > 80000) ResearchManager.addResearch(player, "m_runner");
        if (stats.getValue(Stats.CUSTOM.get(Stats.JUMP)) > 500) ResearchManager.addResearch(player, "m_jumper");
        if (stats.getValue(Stats.CUSTOM.get(Stats.SWIM_ONE_CM)) > 8000) ResearchManager.addResearch(player, "m_swimmer");
    }

    private static void milestone(ServerPlayer player, String key, String message) {
        if (ResearchManager.addResearch(player, key)) {
            ResearchManager.purpleMessage(player, message);
        }
    }

    private ResearchEvents() {}
}
