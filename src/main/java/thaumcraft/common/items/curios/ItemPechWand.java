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
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 ItemPechWand: nobody but a pech can use it, but there is something to learn from it. */
public class ItemPechWand extends Item {
    public ItemPechWand(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        out.accept(Component.translatable("item.curio.text"));
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (!ThaumcraftCapabilities.getKnowledge(user).isResearchKnown("BASEAUROMANCY")) {
            if (user instanceof ServerPlayer player) {
                player.sendSystemMessage(Component.translatable("not.pechwand").withStyle(ChatFormatting.RED));
            }
            return InteractionResult.PASS;
        }
        user.getItemInHand(hand).consume(1, user);
        level.playSound(null, user.getX(), user.getY(), user.getZ(), ModSounds.LEARN.get(), SoundSource.NEUTRAL, 0.5F,
                0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (user instanceof ServerPlayer player) {
            if (!ThaumcraftCapabilities.getKnowledge(player).isResearchKnown("FOCUSPECH")) {
                ResearchManager.progressResearch(player, "FOCUSPECH");
                player.sendSystemMessage(Component.translatable("got.pechwand").withStyle(ChatFormatting.DARK_PURPLE));
            }
            RandomSource random = player.getRandom();
            List<String> all = List.copyOf(ResearchCategories.CATEGORIES.keySet());
            int observation = KnowledgeType.OBSERVATION.progression;
            ResearchManager.addKnowledge(player, KnowledgeType.OBSERVATION, all.get(random.nextInt(all.size())), Mth.nextInt(random, observation / 3, observation / 2));
            int theory = KnowledgeType.THEORY.progression;
            ResearchManager.addKnowledge(player, KnowledgeType.THEORY, all.get(random.nextInt(all.size())), Mth.nextInt(random, theory / 5, theory / 4));
        }
        user.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResult.PASS;
    }
}
