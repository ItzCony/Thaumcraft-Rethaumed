package thaumcraft.client.jei;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.ICraftingCategoryExtension;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.crafting.ArcaneRecipe;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.client.gui.BookRecipes;
import thaumcraft.client.gui.GuiFocalManipulator;
import thaumcraft.common.container.ContainerArcaneWorkbench;
import thaumcraft.common.lib.crafting.RecipeMagicDust;
import thaumcraft.common.lib.crafting.RecipeTripleMeatTreat;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModDataComponents;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModMenus;
import thaumcraft.init.ModRecipes;

/**
 * The recipes in Just Enough Items, only those whose research the player has done. JEI finds this class by its
 * annotation; without JEI nothing loads it, so nothing outside this package may refer to it.
 */
@JeiPlugin
public final class JeiThaumcraft implements IModPlugin {
    // JEI makes the plugins before the recipe types are registered
    static final Supplier<IRecipeHolderType<ArcaneRecipe>> ARCANE = IRecipeHolderType.createDeferred(ModRecipes.ARCANE_TYPE);
    static final Supplier<IRecipeHolderType<CrucibleRecipe>> CRUCIBLE = IRecipeHolderType.createDeferred(ModRecipes.CRUCIBLE_TYPE);
    static final Supplier<IRecipeHolderType<InfusionRecipe>> INFUSION = IRecipeHolderType.createDeferred(ModRecipes.INFUSION_TYPE);
    static final IRecipeType<DustCategory.Transmutation> DUST = IRecipeType.create(Thaumcraft.MODID, "salis_mundus", DustCategory.Transmutation.class);

    /** Null while JEI is not running. */
    private @Nullable IRecipeManager manager;
    /** The recipes JEI shows now. */
    private final Map<IRecipeType<?>, List<?>> shown = new HashMap<>();
    /** Kept, as JEI hides the very objects it was given. */
    private List<DustCategory.Transmutation> transmutations = List.of();

    /** A recipe the crafting table makes in code, shown with the ingredients the Thaumonomicon gives. */
    private record ShownRecipe<R extends CraftingRecipe>(Supplier<List<List<ItemStack>>> ingredients) implements ICraftingCategoryExtension<R> {
        @Override
        public List<SlotDisplay> getIngredients(RecipeHolder<R> recipe) {
            return this.ingredients.get().stream().<SlotDisplay>map(stacks -> new SlotDisplay.Composite(stacks.stream()
                    .<SlotDisplay>map(stack -> new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(stack))).toList())).toList();
        }

        @Override
        public void setRecipe(RecipeHolder<R> recipe, IRecipeLayoutBuilder builder, ICraftingGridHelper grid, IFocusGroup focuses) {
            grid.createAndSetIngredientsFromDisplays(builder, this.getIngredients(recipe), 0, 0);
            grid.createAndSetOutputs(builder, List.of(BookRecipes.output(recipe.id().identifier())));
        }
    }

    public JeiThaumcraft() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> {
            Player player = Minecraft.getInstance().player;
            if (player != null && player.tickCount % 20 == 0) {
                this.lockAll();
            }
        });
    }

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "jei");
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerFromDataComponentTypes(ModItems.CRYSTAL_ESSENCE.get(), ModDataComponents.ASPECTS.get());
        registration.registerFromDataComponentTypes(ModItems.PHIAL.get(), ModDataComponents.ASPECTS.get());
        registration.registerFromDataComponentTypes(ModItems.LABEL.get(), ModDataComponents.ASPECTS.get());
        registration.registerFromDataComponentTypes(ModItems.GOLEM.get(), ModDataComponents.GOLEM_PROPS.get());
        registration.registerFromDataComponentTypes(ModItems.VERDANT_CHARM.get(), ModDataComponents.CHARM_TYPE.get());
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new ArcaneCategory(gui), new CrucibleCategory(gui), new InfusionCategory(gui), new DustCategory(gui));
    }

    @Override
    public void registerVanillaCategoryExtensions(IVanillaCategoryExtensionRegistration registration) {
        registration.getCraftingCategory().addExtension(RecipeMagicDust.class, new ShownRecipe<>(RecipeMagicDust::shownIngredients));
        registration.getCraftingCategory().addExtension(RecipeTripleMeatTreat.class, new ShownRecipe<>(RecipeTripleMeatTreat::shownIngredients));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(ARCANE.get(), recipes(ModRecipes.ARCANE_TYPE.get()));
        registration.addRecipes(CRUCIBLE.get(), recipes(ModRecipes.CRUCIBLE_TYPE.get()));
        registration.addRecipes(INFUSION.get(), recipes(ModRecipes.INFUSION_TYPE.get()));
        this.transmutations = DustCategory.Transmutation.all();
        registration.addRecipes(DUST, this.transmutations);
    }

    private static <I extends RecipeInput, R extends Recipe<I>> List<RecipeHolder<R>> recipes(RecipeType<R> type) {
        return List.copyOf(BookRecipes.recipes.byType(type));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(RecipeTypes.CRAFTING, ModBlocks.ARCANE_WORKBENCH);
        registration.addCraftingStation(ARCANE.get(), ModBlocks.ARCANE_WORKBENCH);
        registration.addCraftingStation(CRUCIBLE.get(), ModBlocks.CRUCIBLE, ModBlocks.THAUMATORIUM);
        registration.addCraftingStation(INFUSION.get(), ModBlocks.INFUSION_MATRIX);
        registration.addCraftingStation(DUST, ModItems.SALIS_MUNDUS);
    }

    /** In the workbench the grid is in slots 1 to 9, the crystals in 10 to 15, the inventory from 16 on. */
    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(ContainerArcaneWorkbench.class, ModMenus.ARCANE_WORKBENCH.get(), RecipeTypes.CRAFTING, 1, 9, 16, 36);
        registration.addRecipeTransferHandler(ContainerArcaneWorkbench.class, ModMenus.ARCANE_WORKBENCH.get(), ARCANE.get(), 1, 15, 16, 36);
    }

    /** The search bar of JEI heeds only the size of the window, not what sticks out of it. */
    private record Window(Class<? extends Screen> screenClass, int guiLeft, int guiTop, int guiXSize, int guiYSize,
            int screenWidth, int screenHeight) implements IGuiProperties {
        private static final int SEARCH_BAR = 26;

        static @Nullable Window of(GuiFocalManipulator screen) {
            if (screen.width <= 0) { // not opened yet
                return null;
            }
            int left = screen.getGuiLeft();
            int right = left + screen.getXSize();
            for (Rect2i area : screen.outside()) {
                if (area.getY() + area.getHeight() > screen.height - SEARCH_BAR) {
                    right = Math.max(right, Math.min(screen.width, area.getX() + area.getWidth()));
                }
            }
            return new Window(screen.getClass(), left, screen.getGuiTop(), right - left, screen.getYSize(), screen.width, screen.height);
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiScreenHandler(GuiFocalManipulator.class, Window::of);
        registration.addGuiContainerHandler(GuiFocalManipulator.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(GuiFocalManipulator screen) {
                return screen.outside();
            }
        });
    }

    // ------------------------------------------------------------------ research

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        this.manager = runtime.getRecipeManager();
        this.shown.clear();
        this.lockAll();
    }

    @Override
    public void onRuntimeUnavailable() {
        this.manager = null;
    }

    private void lockAll() {
        Player player = Minecraft.getInstance().player;
        if (this.manager != null && player != null) {
            this.lock(player, ARCANE.get(), recipes(ModRecipes.ARCANE_TYPE.get()), RecipeHolder::value);
            this.lock(player, CRUCIBLE.get(), recipes(ModRecipes.CRUCIBLE_TYPE.get()), RecipeHolder::value);
            this.lock(player, INFUSION.get(), recipes(ModRecipes.INFUSION_TYPE.get()), RecipeHolder::value);
            this.lock(player, DUST, this.transmutations, DustCategory.Transmutation::trigger);
        }
    }

    /** Research can also be taken away, so this hides and shows. */
    private <T> void lock(Player player, IRecipeType<T> type, List<T> recipes, Function<T, Object> value) {
        Map<Boolean, List<T>> known = recipes.stream().collect(Collectors.partitioningBy(recipe -> BookRecipes.knows(player, value.apply(recipe))));
        if (!known.get(true).equals(this.shown.put(type, known.get(true)))) {
            this.manager.hideRecipes(type, known.get(false));
            this.manager.unhideRecipes(type, known.get(true));
        }
    }
}
