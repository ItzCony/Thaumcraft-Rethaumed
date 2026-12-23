package thaumcraft.common.lib;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.serialization.JsonOps;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.capabilities.PlayerKnowledge;
import thaumcraft.api.capabilities.PlayerWarp;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.common.items.curios.ItemThaumonomicon;
import thaumcraft.common.lib.events.WarpEvents;
import thaumcraft.common.lib.network.ResearchReloadPayload;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.init.ModAttachments;

/** Port of 1.12.2 CommandThaumcraft: research and warp of a player, for operators. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class CommandThaumcraft {
    private static final SimpleCommandExceptionType NO_RESEARCH = new SimpleCommandExceptionType(Component.literal("Research does not exist."));

    private interface PlayerAction {
        void run(CommandContext<CommandSourceStack> context, ServerPlayer player) throws CommandSyntaxException;
    }

    @SubscribeEvent
    static void onRegister(RegisterCommandsEvent event) {
        for (String name : List.of("thaumcraft", "thaum", "tc")) {
            event.getDispatcher().register(command(name));
        }
    }

    private static LiteralArgumentBuilder<CommandSourceStack> command(String name) {
        return Commands.literal(name).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(context -> help(context.getSource()))
                .then(Commands.literal("help").executes(context -> help(context.getSource())))
                .then(Commands.literal("reload").executes(context -> reload(context.getSource())))
                .then(Commands.literal("research")
                        .then(Commands.literal("list").executes(context -> {
                            ResearchCategories.getResearch(context.getSource().registryAccess()).forEach(entry -> say(context.getSource(), entry.key()));
                            return 1;
                        }))
                        .then(player()
                                .then(Commands.literal("list").executes(context -> {
                                    ServerPlayer player = EntityArgument.getPlayer(context, "player");
                                    say(context.getSource(), "Research for " + player.getScoreboardName());
                                    say(context.getSource(), String.join(", ", ThaumcraftCapabilities.getKnowledge(player).getResearchList()));
                                    return 1;
                                }))
                                .then(Commands.literal("all").executes(context -> onPlayer(context, CommandThaumcraft::giveAll)))
                                .then(Commands.literal("reset").executes(context -> onPlayer(context, CommandThaumcraft::reset)))
                                .then(Commands.literal("revoke").then(research().executes(context -> onPlayer(context, CommandThaumcraft::revoke))))
                                .then(research().executes(context -> onPlayer(context, CommandThaumcraft::give)))))
                .then(Commands.literal("warp").then(player()
                        .then(Commands.literal("set").then(warp(0, PlayerWarp.MAX, CommandThaumcraft::setWarp)))
                        .then(Commands.literal("add").then(warp(-100, 100, CommandThaumcraft::addWarp)))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ?> player() {
        return Commands.argument("player", EntityArgument.player());
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ?> research() {
        return Commands.argument("research", StringArgumentType.word()).suggests((context, builder) -> SharedSuggestionProvider.suggest(
                ResearchCategories.getResearch(context.getSource().registryAccess()).stream().map(ResearchEntry::key), builder));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ?> warp(int min, int max, PlayerAction action) {
        return Commands.argument("amount", IntegerArgumentType.integer(min, max)).executes(context -> onPlayer(context, action))
                .then(Commands.literal("PERM").executes(context -> onPlayer(context, action)))
                .then(Commands.literal("TEMP").executes(context -> onPlayer(context, action)));
    }

    private static int onPlayer(CommandContext<CommandSourceStack> context, PlayerAction action) throws CommandSyntaxException {
        action.run(context, EntityArgument.getPlayer(context, "player"));
        say(context.getSource(), "Success!");
        return 1;
    }

    private static void say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> purple(text), false);
    }

    private static Component purple(String text) {
        return Component.literal(text).withStyle(ChatFormatting.DARK_PURPLE);
    }

    private static void tell(CommandContext<CommandSourceStack> context, ServerPlayer player, String text) {
        player.sendSystemMessage(purple(context.getSource().getTextName() + " " + text));
    }

    private static int help(CommandSourceStack source) {
        for (String line : List.of(
                "You can also use /thaum or /tc instead of /thaumcraft.",
                "Use this to give research to a player.",
                "  /thaumcraft research <list|player> <list|all|reset|<research>>",
                "Use this to remove research from a player.",
                "  /thaumcraft research <player> revoke <research>",
                "Use this to give set a players warp level.",
                "  /thaumcraft warp <player> <add|set> <amount> <PERM|TEMP>",
                "  not specifying perm or temp will just add normal warp",
                "Use this to reload json research data",
                "  /thaumcraft reload")) {
            source.sendSuccess(() -> line.startsWith(" ") ? Component.literal(line) : Component.literal(line).withStyle(ChatFormatting.DARK_AQUA), false);
        }
        return 1;
    }

    /**
     * Reads the research files again.
     * shortcut: who joins later still gets what the world was loaded with, until it is loaded again; send the payload on login if that matters.
     */
    private static int reload(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        Map<Identifier, ResearchEntry> entries = new LinkedHashMap<>();
        SimpleJsonResourceReloadListener.scanDirectory(server.getResourceManager(), ResearchEntry.REGISTRY,
                server.registryAccess().createSerializationContext(JsonOps.INSTANCE), ResearchEntry.CODEC, entries);
        ResearchReloadPayload payload = new ResearchReloadPayload(List.copyOf(entries.values()));
        ResearchCategories.replaceResearch(server.registryAccess(), payload.entries());
        PacketDistributor.sendToAllPlayers(payload);
        say(source, "Success!");
        return entries.size();
    }

    private static String getResearch(CommandContext<CommandSourceStack> context, ServerPlayer player) throws CommandSyntaxException {
        String key = StringArgumentType.getString(context, "research");
        if (ResearchCategories.getResearch(player, key) == null) {
            throw NO_RESEARCH.create();
        }
        return key;
    }

    private static void give(CommandContext<CommandSourceStack> context, ServerPlayer player) throws CommandSyntaxException {
        String key = getResearch(context, player);
        ItemThaumonomicon.learnWithParents(player, key);
        tell(context, player, "gave you " + key + " research and its requisites.");
    }

    private static void giveAll(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        ResearchCategories.getResearch(player).forEach(entry -> ItemThaumonomicon.learnWithParents(player, entry.key()));
        tell(context, player, "has given you all research.");
    }

    private static void reset(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        player.setData(ModAttachments.KNOWLEDGE, new PlayerKnowledge());
        ResearchManager.unlockAutomatic(player);
        player.syncData(ModAttachments.KNOWLEDGE);
        tell(context, player, "has reset all your research.");
    }

    private static void revoke(CommandContext<CommandSourceStack> context, ServerPlayer player) throws CommandSyntaxException {
        String key = getResearch(context, player);
        revokeWithChildren(player, key);
        player.syncData(ModAttachments.KNOWLEDGE);
        tell(context, player, "removed " + key + " research and its children.");
    }

    /** 1.12 left alone what was begun but not finished yet. */
    private static void revokeWithChildren(ServerPlayer player, String key) {
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        if (!knowledge.isResearchKnown(key)) {
            return;
        }
        knowledge.removeResearch(key);
        for (ResearchEntry child : ResearchCategories.getResearch(player)) {
            if (child.parents().stream().anyMatch(parent -> ResearchEntry.cleanKey(parent).equals(key))) {
                revokeWithChildren(player, child.key());
            }
        }
    }

    private static WarpType getWarpType(CommandContext<CommandSourceStack> context) {
        return switch (context.getNodes().getLast().getNode().getName()) {
            case "PERM" -> WarpType.PERMANENT;
            case "TEMP" -> WarpType.TEMPORARY;
            default -> WarpType.NORMAL;
        };
    }

    /** 1.12 did not touch the counter, so that the warp it gave never showed. */
    private static void setWarp(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        int amount = IntegerArgumentType.getInteger(context, "amount");
        WarpType type = getWarpType(context);
        PlayerWarp warp = ThaumcraftCapabilities.getWarp(player);
        warp = warp.add(type, amount - warp.get(type));
        player.setData(ModAttachments.WARP, warp.withCounter(warp.total()));
        tell(context, player, "set your warp to " + amount);
    }

    private static void addWarp(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        int amount = IntegerArgumentType.getInteger(context, "amount");
        WarpEvents.addWarp(player, getWarpType(context), amount);
        tell(context, player, "added " + amount + " warp to your total.");
    }

    private CommandThaumcraft() {}
}
