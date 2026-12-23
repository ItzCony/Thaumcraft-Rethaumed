package thaumcraft.common.items.curios;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import thaumcraft.api.capabilities.PlayerKnowledge.ResearchFlag;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.init.ModAttachments;
import thaumcraft.init.ModConfig;

/** Port of 1.12.2 ItemThaumonomicon. The creative-only one teaches everything when it is opened. */
public class ItemThaumonomicon extends Item {
    /** Opens the browser; set by the client. */
    public static Runnable openScreen = () -> {};

    private final boolean cheat;

    public ItemThaumonomicon(Properties properties, boolean cheat) {
        super(properties);
        this.cheat = cheat;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        if (this.cheat) {
            out.accept(Component.literal("Creative only").withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            // 1.12 only counted picking the book up, which the creative inventory does not do
            ResearchManager.addResearch(serverPlayer, "!gotthaumonomicon");
            for (ResearchEntry entry : ResearchCategories.getResearch(player)) {
                if (this.cheat && ModConfig.ALLOW_CHEAT_SHEET.get()) {
                    learnWithParents(serverPlayer, entry.key());
                } else if (ThaumcraftCapabilities.isResearchComplete(player, entry.key())) {
                    // siblings added to an entry the player had finished before
                    entry.siblings().forEach(s -> ResearchManager.completeResearch(serverPlayer, s));
                }
            }
        } else if (level.isClientSide()) {
            openScreen.run();
        }
        return InteractionResult.SUCCESS;
    }

    /** 1.12 CommandThaumcraft.giveRecursiveResearch. */
    public static void learnWithParents(ServerPlayer player, String key) {
        if (ThaumcraftCapabilities.isResearchComplete(player, key)) {
            return;
        }
        ResearchEntry entry = ResearchCategories.getResearch(player, key);
        if (entry != null) {
            entry.parents().forEach(p -> learnWithParents(player, ResearchEntry.cleanKey(p)));
            for (ResearchEntry.Stage stage : entry.stages()) {
                stage.requiredResearch().forEach(r -> learnWithParents(player, ResearchEntry.cleanKey(r)));
            }
        }
        ResearchManager.completeResearch(player, key);
        for (ResearchEntry other : ResearchCategories.getResearch(player)) {
            if (other.stages().stream().anyMatch(stage -> stage.requiredResearch().contains(key))) {
                ThaumcraftCapabilities.getKnowledge(player).setResearchFlag(other.key(), ResearchFlag.PAGE);
            }
        }
        if (entry != null && ThaumcraftCapabilities.isResearchComplete(player, key)) {
            entry.siblings().forEach(sibling -> learnWithParents(player, sibling));
        }
        player.syncData(ModAttachments.KNOWLEDGE);
    }
}
