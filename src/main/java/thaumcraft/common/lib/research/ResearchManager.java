package thaumcraft.common.lib.research;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.api.capabilities.PlayerKnowledge.KnowledgeType;
import thaumcraft.api.capabilities.PlayerKnowledge.ResearchFlag;
import thaumcraft.api.capabilities.PlayerKnowledge;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ItemRef;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.api.research.ResearchEvent;
import thaumcraft.common.lib.events.WarpEvents;
import thaumcraft.common.lib.network.KnowledgeGainPayload;
import thaumcraft.common.lib.network.ResearchCompletePayload;
import thaumcraft.init.ModAttachments;
import thaumcraft.init.ModConfig;

/** Port of 1.12.2 ResearchManager: how players gain knowledge and move through research. */
public final class ResearchManager {
    /** Research that stands for "has crafted this", followed by the {@link ItemRef}. */
    private static final String CRAFTED = "[#]";

    /** Adds raw points; the client shows every full point gained. */
    public static void addKnowledge(ServerPlayer player, KnowledgeType type, String category, int raw) {
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        int before = knowledge.getKnowledge(type, category);
        if (raw == 0 || NeoForge.EVENT_BUS.post(new ResearchEvent.Knowledge(player, type, category, raw)).isCanceled()
                || !knowledge.addKnowledge(type, category, raw)) {
            return;
        }
        for (int gained = knowledge.getKnowledge(type, category) - before; gained > 0; gained--) {
            PacketDistributor.sendToPlayer(player, new KnowledgeGainPayload(type, category));
        }
        player.syncData(ModAttachments.KNOWLEDGE);
    }

    /** Research without an entry: scans, milestones, dreams. */
    public static boolean addResearch(ServerPlayer player, String key) {
        boolean added = ThaumcraftCapabilities.getKnowledge(player).addResearch(key);
        if (added) {
            player.syncData(ModAttachments.KNOWLEDGE);
        }
        return added;
    }

    /** What everyone knows from the start. */
    public static void unlockAutomatic(ServerPlayer player) {
        for (ResearchEntry entry : ResearchCategories.getResearch(player)) {
            if (entry.hasMeta(ResearchEntry.Meta.AUTOUNLOCK)) {
                addResearch(player, entry.key());
            }
        }
    }

    /** Runs through all the stages without asking for their requirements. */
    public static boolean completeResearch(ServerPlayer player, String key) {
        boolean any = false;
        while (progressResearch(player, key)) {
            any = true;
        }
        return any;
    }

    public static boolean progressResearch(ServerPlayer player, String key) {
        return progressResearch(player, key, true);
    }

    /**
     * Begins the research or moves it one stage on, without asking for the stage's requirements.
     *
     * @param markNew whether a finished entry is marked as newly discovered; not when the player is reading it
     * @return false when it is complete already or its parents are not
     */
    public static boolean progressResearch(ServerPlayer player, String key, boolean markNew) {
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(player);
        if (ThaumcraftCapabilities.isResearchComplete(player, key) || !doesPlayerHaveRequisites(player, key)
                || NeoForge.EVENT_BUS.post(new ResearchEvent.Research(player, key)).isCanceled()) {
            return false;
        }
        knowledge.addResearch(key);
        ResearchEntry entry = ResearchCategories.getResearch(player, key);
        if (entry == null) {
            player.syncData(ModAttachments.KNOWLEDGE);
            return true;
        }

        boolean finished = true;
        List<ResearchEntry.Stage> stages = entry.stages();
        if (!stages.isEmpty()) {
            int stage = Math.min(knowledge.getResearchStage(key), stages.size());
            int warp = stage > 0 ? stages.get(stage - 1).warp() : 0;
            // a last stage that asks for nothing is finished as soon as it is reached
            if (stage + 1 == stages.size() && !stages.get(stage).hasRequirements()) {
                stage++;
            }
            knowledge.setResearchStage(key, Math.min(stages.size() + 1, stage + 1));
            finished = stage >= stages.size();
            if (finished) {
                warp += stages.getLast().warp();
            }
            if (ModConfig.WUSS_MODE.get()) {
                warp = 0;
            }
            if (warp > 0) { // the larger half is permanent
                WarpEvents.addWarp(player, WarpType.PERMANENT, warp - warp / 2);
            }
            if (warp > 1) {
                WarpEvents.addWarp(player, WarpType.NORMAL, warp / 2);
            }
        }
        if (finished) {
            if (markNew) {
                knowledge.setResearchFlag(key, ResearchFlag.RESEARCH);
            }
            PacketDistributor.sendToPlayer(player, new ResearchCompletePayload(key));
            for (ResearchEntry.Knowledge reward : entry.rewardKnowledge()) {
                addKnowledge(player, reward.type(), reward.category(), reward.amount() * reward.type().progression);
            }
            announceAddenda(player, knowledge, key);
        }
        for (String sibling : entry.siblings()) {
            completeResearch(player, sibling);
        }
        player.syncData(ModAttachments.KNOWLEDGE);
        player.giveExperiencePoints(5);
        return true;
    }

    private static void announceAddenda(ServerPlayer player, PlayerKnowledge knowledge, String key) {
        for (ResearchEntry other : ResearchCategories.getResearch(player)) {
            if (other.addenda().stream().anyMatch(a -> a.requiredResearch().contains(key))
                    && ThaumcraftCapabilities.isResearchComplete(player, other.key())) {
                player.sendSystemMessage(Component.translatable("tc.addaddendum", other.getLocalizedName()));
                knowledge.setResearchFlag(other.key(), ResearchFlag.PAGE);
                player.syncData(ModAttachments.KNOWLEDGE);
            }
        }
    }

    public static boolean doesPlayerHaveRequisites(Player player, String key) {
        ResearchEntry entry = ResearchCategories.getResearch(player, key);
        return entry == null || entry.parentsStripped().stream().allMatch(p -> ThaumcraftCapabilities.knowsResearchStrict(player, p));
    }

    // ------------------------------------------------------------- requirements of a stage

    public static boolean hasItem(Player player, SizedIngredient item) {
        int count = 0;
        for (ItemStack stack : player.getInventory()) {
            if (item.ingredient().test(stack)) {
                count += stack.getCount();
            }
        }
        return count >= item.count();
    }

    public static boolean hasCrafted(Player player, String ref) {
        return ThaumcraftCapabilities.getKnowledge(player).isResearchKnown(CRAFTED + ref);
    }

    public static boolean hasKnowledge(Player player, ResearchEntry.Knowledge need) {
        return ThaumcraftCapabilities.getKnowledge(player).getKnowledge(need.type(), need.category()) >= need.amount();
    }

    public static boolean hasRequirements(Player player, ResearchEntry.Stage stage) {
        return stage.requiredItems().stream().allMatch(i -> hasItem(player, i))
                && stage.requiredCraft().stream().allMatch(c -> hasCrafted(player, c))
                && stage.requiredResearch().stream().allMatch(r -> ThaumcraftCapabilities.knowsResearchStrict(player, r))
                && stage.requiredKnowledge().stream().allMatch(k -> hasKnowledge(player, k));
    }

    /** The player clicked "complete" in the Thaumonomicon (or opened an entry for the first time). */
    public static void advanceFromBook(ServerPlayer player, String key) {
        ResearchEntry entry = ResearchCategories.getResearch(player, key);
        if (entry == null) {
            return;
        }
        int stage = ThaumcraftCapabilities.getKnowledge(player).getResearchStage(key) - 1;
        if (stage >= 0 && stage < entry.stages().size()) {
            ResearchEntry.Stage current = entry.stages().get(stage);
            if (!hasRequirements(player, current)) {
                return;
            }
            for (SizedIngredient item : current.requiredItems()) {
                player.getInventory().clearOrCountMatchingItems(item.ingredient(), item.count(), player.inventoryMenu.getCraftSlots());
            }
            for (ResearchEntry.Knowledge k : current.requiredKnowledge()) {
                addKnowledge(player, k.type(), k.category(), -k.amount() * k.type().progression);
            }
        }
        progressResearch(player, key, false);
    }

    /** Remembers crafted items that some research asks for. */
    public static void onCrafted(ServerPlayer player, ItemStack stack) {
        for (ResearchEntry entry : ResearchCategories.getResearch(player)) {
            for (ResearchEntry.Stage stage : entry.stages()) {
                for (String ref : stage.requiredCraft()) {
                    if (!hasCrafted(player, ref) && ItemRef.matches(ref, stack)) {
                        addResearch(player, CRAFTED + ref);
                    }
                }
            }
        }
    }

    /** 1.12 got.* messages above the hotbar. */
    public static void purpleMessage(ServerPlayer player, String key) {
        player.sendOverlayMessage(Component.translatable(key).withStyle(ChatFormatting.DARK_PURPLE));
    }

    private ResearchManager() {}
}
