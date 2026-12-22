package thaumcraft.common.items.curios;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import thaumcraft.api.capabilities.PlayerKnowledge.KnowledgeType;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.common.lib.events.WarpEvents;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 ItemCurio: using one up gives knowledge of its category and of a random one. */
public class ItemCurio extends Item {
    /** The Crimson Rites mean nothing to those with this much warp or less. */
    private static final int SANE = 20;
    private final String category;
    private final boolean forbidden;
    private final boolean rites;

    /** @param forbidden it warps the mind; @param rites it is the book of the cultists */
    public ItemCurio(Properties properties, String category, boolean forbidden, boolean rites) {
        super(properties);
        this.category = category;
        this.forbidden = forbidden;
        this.rites = rites;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        out.accept(Component.translatable("item.curio.text"));
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        level.playSound(null, user.getX(), user.getY(), user.getZ(), ModSounds.LEARN.get(), SoundSource.NEUTRAL, 0.5F,
                0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (user instanceof ServerPlayer player) {
            RandomSource rand = player.getRandom();
            if (this.rites) {
                if (ThaumcraftCapabilities.getWarp(player).actual() <= SANE) {
                    player.sendSystemMessage(Component.translatable("fail.crimsonrites").withStyle(ChatFormatting.DARK_PURPLE));
                    return InteractionResult.PASS;
                }
                if (!ThaumcraftCapabilities.getKnowledge(player).isResearchKnown("CrimsonRites")) {
                    ResearchManager.completeResearch(player, "CrimsonRites");
                }
            }
            learn(player, this.category, this.category, rand);
            if (this.forbidden) {
                WarpEvents.addWarp(player, WarpType.NORMAL, 1);
                WarpEvents.addWarp(player, WarpType.TEMPORARY, 5);
                if (this.rites && rand.nextBoolean()) {
                    WarpEvents.addWarp(player, WarpType.PERMANENT, 1);
                }
            }
            List<String> all = List.copyOf(ResearchCategories.CATEGORIES.keySet());
            learn(player, all.get(rand.nextInt(all.size())), all.get(rand.nextInt(all.size())), rand);
            player.getItemInHand(hand).consume(1, player);
            player.sendSystemMessage(Component.translatable("tc.knowledge.gained").withStyle(ChatFormatting.DARK_PURPLE));
        }
        user.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResult.PASS;
    }

    private static void learn(ServerPlayer player, String observation, String theory, RandomSource rand) {
        int points = KnowledgeType.OBSERVATION.progression;
        ResearchManager.addKnowledge(player, KnowledgeType.OBSERVATION, observation, Mth.nextInt(rand, points / 2, points));
        points = KnowledgeType.THEORY.progression;
        ResearchManager.addKnowledge(player, KnowledgeType.THEORY, theory, Mth.nextInt(rand, points / 3, points / 2));
    }
}
