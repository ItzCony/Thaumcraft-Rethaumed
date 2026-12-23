package thaumcraft.client.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.StreamSupport;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import thaumcraft.api.crafting.IDustTrigger;
import thaumcraft.client.gui.GuiUtil;
import thaumcraft.client.gui.StructureRenderer;
import thaumcraft.common.lib.crafting.DustTriggerMultiblock;
import thaumcraft.common.lib.crafting.DustTriggerSimple;
import thaumcraft.init.ModDustTriggers;
import thaumcraft.init.ModItems;

/** What Salis Mundus turns blocks and structures into. The structure turns slowly and shows its layers when pointed at. */
final class DustCategory extends AbstractRecipeCategory<DustCategory.Transmutation> {
    private static final int PICTURE = 84;
    private static final float TILT = 25.0F;

    /** @param trigger a {@link DustTriggerSimple} or a {@link DustTriggerMultiblock} */
    record Transmutation(Identifier id, IDustTrigger trigger) {
        static List<Transmutation> all() {
            List<Transmutation> all = new ArrayList<>();
            for (IDustTrigger trigger : IDustTrigger.TRIGGERS) {
                if (trigger instanceof DustTriggerSimple simple) {
                    all.add(new Transmutation(simple.targets().location(), simple));
                }
            }
            ModDustTriggers.BLUEPRINTS.forEach((id, structure) -> all.add(new Transmutation(id, structure)));
            return all;
        }
    }

    DustCategory(IGuiHelper gui) {
        super(JeiThaumcraft.DUST, Component.translatable(ModItems.SALIS_MUNDUS.get().getDescriptionId()),
                gui.createDrawableItemLike(ModItems.SALIS_MUNDUS), 140, 106);
    }

    @Override
    public Identifier getIdentifier(Transmutation recipe) {
        return recipe.id();
    }

    private static List<Block> targets(DustTriggerSimple trigger) {
        return StreamSupport.stream(BuiltInRegistries.BLOCK.getTagOrEmpty(trigger.targets()).spliterator(), false).map(Holder::value).toList();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Transmutation recipe, IFocusGroup focuses) {
        builder.addInputSlot(92, 14).setStandardSlotBackground().add(ModItems.SALIS_MUNDUS.get());
        ItemStack result = ItemStack.EMPTY;
        if (recipe.trigger() instanceof DustTriggerSimple simple) {
            // a filled cauldron is the same item as an empty one
            List<ItemStack> blocks = targets(simple).stream().map(Block::asItem).distinct().map(ItemStack::new).toList();
            builder.addInputSlot(1, 89).setStandardSlotBackground().addItemStacks(blocks);
            result = simple.result();
        } else if (recipe.trigger() instanceof DustTriggerMultiblock structure) {
            int x = 1;
            for (ItemStack part : structure.ingredients()) {
                builder.addInputSlot(x, 89).setStandardSlotBackground().add(part);
                x += 18;
            }
            result = structure.result();
        }
        builder.addOutputSlot(118, 34).setOutputSlotBackground().add(result);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, Transmutation recipe, IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(87, 34);
    }

    @Override
    public void draw(Transmutation recipe, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX, double mouseY) {
        float turn = Util.getMillis() / 50 % 360;
        if (recipe.trigger() instanceof DustTriggerMultiblock structure) {
            int layers = structure.blueprint().length;
            boolean slices = GuiUtil.inside(0, 0, PICTURE, PICTURE, mouseX, mouseY);
            StructureRenderer.draw(g, structure, PICTURE / 2, PICTURE / 2, 16.0F, slices ? GuiUtil.cycle(layers, 0) + 1 : layers, TILT, turn);
        } else if (recipe.trigger() instanceof DustTriggerSimple simple) {
            targets(simple).stream().findFirst().ifPresent(block -> StructureRenderer.draw(g,
                    new DustTriggerMultiblock(simple.research(), new DustTriggerMultiblock.Part[][][] {{{new DustTriggerMultiblock.Part(() -> block, null)}}}),
                    PICTURE / 2, PICTURE / 2, 28.0F, 1, TILT, turn));
        }
    }
}
