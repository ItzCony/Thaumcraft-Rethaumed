package thaumcraft.common.golems;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemProperties;
import thaumcraft.api.golems.ISealDisplayer;
import thaumcraft.api.golems.parts.GolemArm;
import thaumcraft.api.golems.parts.GolemHead;
import thaumcraft.api.golems.parts.GolemMaterial;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 ItemGolemPlacer: a golem in the pocket. */
public class ItemGolemPlacer extends Item implements ISealDisplayer {
    public ItemGolemPlacer(Properties properties) {
        super(properties);
    }

    public static ItemStack make(IGolemProperties golem) {
        ItemStack stack = new ItemStack(ModItems.GOLEM.get());
        stack.set(ModDataComponents.GOLEM_PROPS.get(), golem.toLong());
        return stack;
    }

    /** 1.12 getSubItems: those of the creative tab. */
    public static List<ItemStack> examples() {
        List<ItemStack> examples = new ArrayList<>();
        examples.add(make(new GolemProperties()));
        for (int[] parts : new int[][] {{0, 1}, {1, 2}, {4, 3}}) {
            IGolemProperties golem = new GolemProperties();
            golem.setMaterial(GolemMaterial.getMaterials().get(parts[0]));
            golem.setHead(GolemHead.getHeads().get(1));
            golem.setArms(GolemArm.getArms().get(parts[1]));
            examples.add(make(golem));
        }
        return examples;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        Long props = stack.get(ModDataComponents.GOLEM_PROPS.get());
        if (props == null) {
            return;
        }
        IGolemProperties golem = GolemProperties.fromLong(props);
        if (golem.hasTrait(EnumGolemTrait.SMART)) {
            MutableComponent rank = Component.translatable("golem.rank").append(" " + golem.getRank()).withStyle(ChatFormatting.GOLD);
            if (golem.getRank() < EntityThaumcraftGolem.MAX_RANK) {
                rank.append(Component.literal(" (" + stack.getOrDefault(ModDataComponents.GOLEM_XP.get(), 0) + "/"
                        + EntityThaumcraftGolem.xpForRank(golem.getRank()) + ")").withStyle(ChatFormatting.DARK_GREEN));
            }
            builder.accept(rank);
        }
        builder.accept(golem.getMaterial().getLocalizedName().copy().withStyle(ChatFormatting.GREEN));
        for (EnumGolemTrait trait : golem.getTraits()) {
            builder.accept(Component.literal("-").append(trait.getLocalizedName()).withStyle(ChatFormatting.BLUE));
        }
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !context.getLevel().getBlockState(context.getClickedPos()).isSolid()) {
            return InteractionResult.FAIL;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        if (!player.mayUseItemAt(pos, context.getClickedFace(), stack)) {
            return InteractionResult.FAIL;
        }
        EntityThaumcraftGolem golem = new EntityThaumcraftGolem(ModEntities.GOLEM.get(), level);
        golem.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        golem.setValidSpawn();
        golem.setOwner(player);
        golem.setProperties(GolemProperties.fromLong(stack.getOrDefault(ModDataComponents.GOLEM_PROPS.get(), 0L)));
        golem.rankXp = stack.getOrDefault(ModDataComponents.GOLEM_XP.get(), 0);
        golem.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.SPAWN_ITEM_USE, null);
        if (level.addFreshEntity(golem) && !player.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
