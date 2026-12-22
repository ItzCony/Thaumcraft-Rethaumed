package thaumcraft.init;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import java.util.ArrayList;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import thaumcraft.common.world.objects.WorldGenGreatwoodTrees;
import thaumcraft.common.world.objects.WorldGenSilverwoodTrees;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import thaumcraft.common.blocks.world.ore.BlockCrystal;
import thaumcraft.common.lib.crafting.RecipeMagicDust;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.blocks.essentia.BlockSmelter;
import thaumcraft.common.entities.projectile.EntityAlumentum;
import thaumcraft.common.tiles.crafting.TileCrucible;
import thaumcraft.common.tiles.essentia.TileAlembic;
import thaumcraft.common.tiles.essentia.TileJarFillable;
import thaumcraft.common.tiles.essentia.TileSmelter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aura.AuraHelper;
import thaumcraft.common.container.ContainerArcaneWorkbench;
import thaumcraft.common.container.InventoryArcaneWorkbench;
import thaumcraft.common.tiles.crafting.TileArcaneWorkbench;

/** Server-side checks run by {@code ./gradlew runGameTestServer}. Registered in the dev environment only. */
public final class ModGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, Thaumcraft.MODID);
    private static final BlockPos TABLE = BlockPos.ZERO;

    static {
        FUNCTIONS.register("arcane_craft_spends_vis_and_crystals", () -> ModGameTests::arcaneCraft);
        FUNCTIONS.register("arcane_result_locked_without_vis", () -> ModGameTests::arcaneWithoutVis);
        FUNCTIONS.register("arcane_shift_click_stops_when_vis_runs_out", () -> ModGameTests::arcaneShiftClick);
        FUNCTIONS.register("arcane_two_players_no_duplication", () -> ModGameTests::arcaneTwoPlayers);
        FUNCTIONS.register("arcane_workbench_crafts_vanilla_recipes", () -> ModGameTests::vanillaRecipe);
        FUNCTIONS.register("arcane_workbench_charger_shares_cost", () -> ModGameTests::charger);
        FUNCTIONS.register("recipe_aspects", () -> ModGameTests::recipeAspects);
        FUNCTIONS.register("salis_mundus_transmutes", () -> ModGameTests::salisMundus);
        FUNCTIONS.register("crystal_attaches_and_breaks", () -> ModGameTests::crystal);
        FUNCTIONS.register("smelter_drips_into_alembics", () -> ModGameTests::smelter);
        FUNCTIONS.register("phial_moves_essentia", () -> ModGameTests::phial);
        FUNCTIONS.register("jar_label_filters", () -> ModGameTests::jarLabel);
        FUNCTIONS.register("jar_item_keeps_contents", () -> ModGameTests::jarItem);
        FUNCTIONS.register("void_jar_swallows_overflow", () -> ModGameTests::voidJar);
        FUNCTIONS.register("void_jar_recipe_keeps_contents", () -> ModGameTests::voidJarRecipe);
        FUNCTIONS.register("label_recipes", () -> ModGameTests::labelRecipes);
        FUNCTIONS.register("alumentum_explodes", () -> ModGameTests::alumentum);
        FUNCTIONS.register("nitor_heats_crucible", () -> ModGameTests::nitor);
        FUNCTIONS.register("salis_mundus_recipe", () -> ModGameTests::salisMundusRecipe);
        FUNCTIONS.register("crystal_drops", () -> ModGameTests::crystalDrops);
        FUNCTIONS.register("crystal_grows_and_dissolves", () -> ModGameTests::crystalGrowth);
        FUNCTIONS.register("crystals_generate_on_rock", () -> ModGameTests::crystalFeature);
        FUNCTIONS.register("biomes_have_ores_and_crystals", () -> ModGameTests::biomeFeatures);
        FUNCTIONS.register("greatwood_grows", () -> ModGameTests::greatwood);
        FUNCTIONS.register("silverwood_grows", () -> ModGameTests::silverwood);
        FUNCTIONS.register("trees_need_room_and_soil", () -> ModGameTests::blockedTrees);
        FUNCTIONS.register("silverwood_leaves_refill_vis", () -> ModGameTests::silverwoodLeaves);
        FUNCTIONS.register("plants_soil_and_recipes", () -> ModGameTests::plants);
    }

    private ModGameTests() {}

    public static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(RegisterGameTestsEvent.class, event -> {
            // one batch each: the tests share the chunk aura
            for (DeferredHolder<Consumer<GameTestHelper>, ? extends Consumer<GameTestHelper>> function : FUNCTIONS.getEntries()) {
                Holder<TestEnvironmentDefinition<?>> batch = event.registerEnvironment(function.getId());
                event.registerTest(function.getId(), new FunctionGameTestInstance(function.unwrapKey().orElseThrow(),
                        new TestData<>(batch, Identifier.withDefaultNamespace("empty"), 100, 0, true)));
            }
        });
    }

    // ------------------------------------------------------------------ helpers

    private static TileArcaneWorkbench placeTable(GameTestHelper helper, float vis) {
        helper.setBlock(TABLE, ModBlocks.ARCANE_WORKBENCH.get());
        setVis(helper, vis);
        return helper.getBlockEntity(TABLE, TileArcaneWorkbench.class);
    }

    private static void setVis(GameTestHelper helper, float vis) {
        BlockPos pos = helper.absolutePos(TABLE);
        AuraHelper.drainVis(helper.getLevel(), pos, Float.MAX_VALUE, false);
        AuraHelper.addVis(helper.getLevel(), pos, vis);
    }

    /** simple mechanism (10 vis, 1 ignis, 1 aqua): brass plates above and below, iron - stick - iron. */
    private static void fillMechanism(TileArcaneWorkbench tile, int sets) {
        for (int slot : new int[] {1, 7}) {
            tile.inventoryCraft.setItem(slot, new ItemStack(ModItems.PLATE_BRASS.get(), sets));
        }
        for (int slot : new int[] {3, 5}) {
            tile.inventoryCraft.setItem(slot, new ItemStack(ModItems.PLATE_IRON.get(), sets));
        }
        tile.inventoryCraft.setItem(4, new ItemStack(Items.STICK, sets));
        setCrystals(tile, Aspect.FIRE, sets);
        setCrystals(tile, Aspect.WATER, sets);
    }

    private static void setCrystals(TileArcaneWorkbench tile, Aspect aspect, int count) {
        tile.inventoryCraft.setItem(InventoryArcaneWorkbench.GRID_SIZE + InventoryArcaneWorkbench.CRYSTALS.indexOf(aspect),
                ModItems.CRYSTAL_ESSENCE.get().makeStack(aspect).copyWithCount(count));
    }

    private static ServerPlayer player(GameTestHelper helper) {
        return new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
    }

    private static ContainerArcaneWorkbench open(TileArcaneWorkbench tile, ServerPlayer player) {
        ContainerArcaneWorkbench menu = new ContainerArcaneWorkbench(1, player.getInventory(), tile);
        player.containerMenu = menu;
        return menu;
    }

    private static void assertStack(GameTestHelper helper, ItemStack stack, Item item, int count, String what) {
        helper.assertTrue(stack.is(item) && stack.getCount() == count, what + ": expected " + count + "x " + item + ", got " + stack);
    }

    // ------------------------------------------------------------------ tests

    private static void arcaneCraft(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 100);
        fillMechanism(tile, 2);
        ServerPlayer player = player(helper);
        ContainerArcaneWorkbench menu = open(tile, player);
        helper.assertValueEqual(menu.getVisCost(), 10, "vis cost");
        helper.assertTrue(menu.needsCrystal(1) && menu.needsCrystal(2) && !menu.needsCrystal(0), "only ignis and aqua are highlighted");

        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        assertStack(helper, menu.getCarried(), ModItems.MECHANISM_SIMPLE.get(), 1, "crafted");
        helper.assertValueEqual(tile.getAura(), 90, "aura after crafting");
        for (int slot : new int[] {1, 3, 4, 5, 7, 10, 11}) {
            helper.assertValueEqual(tile.inventoryCraft.getItem(slot).getCount(), 1, "slot " + slot);
        }

        // without crystals the same grid is no arcane recipe
        setCrystals(tile, Aspect.FIRE, 0);
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty(), "no result without ignis crystals");
        helper.succeed();
    }

    private static void arcaneWithoutVis(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 9);
        fillMechanism(tile, 1);
        ServerPlayer player = player(helper);
        ContainerArcaneWorkbench menu = open(tile, player);
        assertStack(helper, menu.getSlot(0).getItem(), ModItems.MECHANISM_SIMPLE.get(), 1, "result preview");
        for (ContainerInput input : List.of(ContainerInput.PICKUP, ContainerInput.QUICK_MOVE, ContainerInput.SWAP, ContainerInput.THROW)) {
            menu.clicked(0, 0, input, player);
            helper.assertTrue(menu.getCarried().isEmpty() && player.getInventory().isEmpty(), "nothing taken by " + input);
        }
        helper.assertValueEqual(tile.inventoryCraft.getItem(4).getCount(), 1, "sticks left");
        helper.assertValueEqual(tile.getAura(), 9, "aura untouched");
        helper.succeed();
    }

    private static void arcaneShiftClick(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 25);
        fillMechanism(tile, 5);
        ServerPlayer player = player(helper);
        ContainerArcaneWorkbench menu = open(tile, player);
        menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
        helper.assertValueEqual(player.getInventory().countItem(ModItems.MECHANISM_SIMPLE.get()), 2, "mechanisms for 25 vis");
        helper.assertValueEqual(tile.inventoryCraft.getItem(4).getCount(), 3, "sticks left");
        helper.assertValueEqual(tile.getAura(), 5, "aura left");
        helper.succeed();
    }

    private static void arcaneTwoPlayers(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 100);
        fillMechanism(tile, 1);
        ServerPlayer first = player(helper);
        ServerPlayer second = player(helper);
        ContainerArcaneWorkbench firstMenu = open(tile, first);
        ContainerArcaneWorkbench secondMenu = open(tile, second);
        firstMenu.clicked(0, 0, ContainerInput.PICKUP, first);
        secondMenu.clicked(0, 0, ContainerInput.PICKUP, second);
        assertStack(helper, firstMenu.getCarried(), ModItems.MECHANISM_SIMPLE.get(), 1, "first player");
        helper.assertTrue(secondMenu.getCarried().isEmpty(), "second player got a free item");
        helper.succeed();
    }

    private static void vanillaRecipe(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 100);
        tile.inventoryCraft.setItem(0, new ItemStack(Items.OAK_LOG, 3));
        ServerPlayer player = player(helper);
        ContainerArcaneWorkbench menu = open(tile, player);
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        assertStack(helper, menu.getCarried(), Items.OAK_PLANKS, 4, "crafted");
        helper.assertValueEqual(tile.inventoryCraft.getItem(0).getCount(), 2, "logs left");
        helper.assertValueEqual(tile.getAura(), 100, "aura untouched");
        helper.succeed();
    }

    /** Exact, unlike {@code getAura}: its running (int) of a float sum can be off by one, as in 1.12. */
    private static double auraOf3x3(GameTestHelper helper) {
        double sum = 0.0;
        for (int x = -16; x <= 16; x += 16) {
            for (int z = -16; z <= 16; z += 16) {
                sum += AuraHelper.getVis(helper.getLevel(), helper.absolutePos(TABLE).offset(x, 0, z));
            }
        }
        return sum;
    }

    private static void charger(GameTestHelper helper) {
        // other tests may have drained the neighbours, and 1.12 rounds in its favour when a chunk runs dry
        for (int x = -16; x <= 16; x += 16) {
            for (int z = -16; z <= 16; z += 16) {
                AuraHelper.addVis(helper.getLevel(), helper.absolutePos(TABLE).offset(x, 0, z), 100);
            }
        }
        TileArcaneWorkbench tile = placeTable(helper, 100);
        helper.setBlock(TABLE.above(), ModBlocks.ARCANE_WORKBENCH_CHARGER.get());
        helper.assertTrue(tile.getAura() > 100, "the charger reaches neighbouring chunks: " + tile.getAura());
        double before = auraOf3x3(helper);
        tile.spendAura(90);
        helper.assertValueEqual(auraOf3x3(helper), before - 90.0, "aura of the 3x3 chunks");
        float here = AuraHelper.getVis(helper.getLevel(), helper.absolutePos(TABLE));
        helper.assertTrue(here >= 90.0F, "own chunk paid only its share, has " + here);

        helper.setBlock(TABLE, Blocks.AIR);
        helper.assertBlockNotPresent(ModBlocks.ARCANE_WORKBENCH_CHARGER.get(), TABLE.above());
        helper.succeed();
    }

    private static void recipeAspects(GameTestHelper helper) {
        // crucible: iron ingot (metallum 15) + (int) sqrt(5) of praecantatio and terra
        var thaumium = AspectHelper.getObjectAspects(new ItemStack(ModItems.INGOT_THAUMIUM.get()));
        helper.assertValueEqual(thaumium.getAmount(Aspect.METAL), 15, "thaumium metallum");
        helper.assertValueEqual(thaumium.getAmount(Aspect.MAGIC), 2, "thaumium praecantatio");
        helper.assertValueEqual(thaumium.getAmount(Aspect.EARTH), 2, "thaumium terra");
        // arcane: (int) sqrt(1 + 10 / 2) praecantatio for the vis
        var mechanism = AspectHelper.getObjectAspects(new ItemStack(ModItems.MECHANISM_SIMPLE.get()));
        helper.assertValueEqual(mechanism.getAmount(Aspect.MAGIC), 2, "simple mechanism praecantatio");
        helper.succeed();
    }

    private static void salisMundus(GameTestHelper helper) {
        BlockPos cauldron = TABLE.above();
        helper.setBlock(TABLE, Blocks.CRAFTING_TABLE);
        helper.setBlock(cauldron, Blocks.CAULDRON);
        ServerPlayer player = player(helper);
        ItemStack dust = new ItemStack(ModItems.SALIS_MUNDUS.get(), 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, dust);
        for (BlockPos pos : List.of(TABLE, cauldron)) {
            BlockPos absolute = helper.absolutePos(pos);
            dust.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false)));
        }
        helper.assertValueEqual(dust.getCount(), 1, "salis mundus left");
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(ModBlocks.ARCANE_WORKBENCH.get(), TABLE);
            helper.assertBlockPresent(ModBlocks.CRUCIBLE.get(), cauldron);
        });
    }

    private static void crystal(GameTestHelper helper) {
        BlockPos crystal = TABLE.above();
        helper.setBlock(TABLE, Blocks.STONE);
        // what /setblock does: the default state has no face set yet
        helper.setBlock(crystal, Block.updateFromNeighbourShapes(ModBlocks.CRYSTAL_IGNIS.get().defaultBlockState(), helper.getLevel(), helper.absolutePos(crystal)));
        helper.assertBlockPresent(ModBlocks.CRYSTAL_IGNIS.get(), crystal);
        helper.assertBlockProperty(crystal, BlockStateProperties.DOWN, true);
        helper.setBlock(TABLE, Blocks.AIR);
        helper.assertBlockNotPresent(ModBlocks.CRYSTAL_IGNIS.get(), crystal);
        helper.succeed();
    }

    // ------------------------------------------------------------------ essentia

    private static InteractionResult useFirst(GameTestHelper helper, Player player, ItemStack stack, BlockPos pos, Direction side) {
        BlockPos absolute = helper.absolutePos(pos);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(absolute), side, absolute, false)));
    }

    private static TileJarFillable placeJar(GameTestHelper helper, Block jar, Aspect aspect, int amount) {
        helper.setBlock(TABLE, jar);
        TileJarFillable tile = helper.getBlockEntity(TABLE, TileJarFillable.class);
        tile.addToContainer(aspect, amount);
        return tile;
    }

    private static void smelter(GameTestHelper helper) {
        helper.setBlock(TABLE, ModBlocks.SMELTER_THAUMIUM.get());
        helper.setBlock(TABLE.above(), ModBlocks.ALEMBIC.get());
        helper.setBlock(TABLE.above(2), ModBlocks.ALEMBIC.get());
        TileSmelter smelter = helper.getBlockEntity(TABLE, TileSmelter.class);
        TileAlembic lower = helper.getBlockEntity(TABLE.above(), TileAlembic.class);
        TileAlembic upper = helper.getBlockEntity(TABLE.above(2), TileAlembic.class);
        // the lower alembic only takes ignis, so the metallum of the ingot goes to the upper one
        lower.aspectFilter = Aspect.FIRE;
        smelter.setItem(0, new ItemStack(Items.IRON_INGOT));
        smelter.setItem(1, new ItemStack(ModItems.ALUMENTUM.get(), 2));
        helper.assertTrue(!smelter.canPlaceItem(1, new ItemStack(Items.IRON_INGOT)), "iron is no fuel");
        helper.succeedWhen(() -> {
            helper.assertTrue(smelter.getItem(0).isEmpty(), "ingot not smelted yet");
            assertStack(helper, smelter.getItem(1), ModItems.ALUMENTUM.get(), 1, "fuel left");
            helper.assertBlockProperty(TABLE, BlockSmelter.ENABLED, true);
            helper.assertTrue(upper.aspect == Aspect.METAL && upper.amount >= 2, "upper alembic: " + upper.amount + " " + upper.aspect);
            helper.assertValueEqual(lower.amount, 0, "lower alembic");
            helper.assertTrue(upper.amount + smelter.aspects.visSize() <= 15, "essentia out of nothing");
        });
    }

    private static void phial(GameTestHelper helper) {
        TileJarFillable jar = placeJar(helper, ModBlocks.JAR_NORMAL.get(), Aspect.FIRE, 15);
        ServerPlayer player = player(helper);
        useFirst(helper, player, new ItemStack(ModItems.PHIAL.get()), TABLE, Direction.UP);
        ItemStack filled = player.getMainHandItem();
        AspectList contents = AspectHelper.getObjectAspects(filled);
        helper.assertTrue(contents != null && contents.visSize() == 10 && contents.getAmount(Aspect.FIRE) == 10, "filled phial: " + contents);
        helper.assertValueEqual(jar.amount, 5, "left in the jar");
        useFirst(helper, player, new ItemStack(ModItems.PHIAL.get()), TABLE, Direction.UP);
        helper.assertTrue(!player.getMainHandItem().has(ModDataComponents.ASPECTS), "5 points are not enough for a phial");
        useFirst(helper, player, ModItems.PHIAL.get().makeStack(Aspect.WATER), TABLE, Direction.UP);
        helper.assertValueEqual(jar.amount, 5, "aqua does not go into an ignis jar");
        useFirst(helper, player, filled, TABLE, Direction.UP);
        helper.assertValueEqual(jar.amount, 15, "poured back");
        helper.assertTrue(player.getMainHandItem().is(ModItems.PHIAL) && !player.getMainHandItem().has(ModDataComponents.ASPECTS), "empty phial back");
        helper.succeed();
    }

    private static void jarLabel(GameTestHelper helper) {
        TileJarFillable jar = placeJar(helper, ModBlocks.JAR_NORMAL.get(), Aspect.FIRE, 0);
        ServerPlayer player = player(helper);
        ItemStack labels = new ItemStack(ModItems.LABEL.get(), 2);
        useFirst(helper, player, labels, TABLE, Direction.NORTH);
        helper.assertValueEqual(labels.getCount(), 2, "a blank label does not stick to an empty jar");
        ModItems.LABEL.get().setAspects(labels, new AspectList().add(Aspect.WATER, 1));
        useFirst(helper, player, labels, TABLE, Direction.NORTH);
        helper.assertValueEqual(labels.getCount(), 1, "label used");
        helper.assertValueEqual(jar.addToContainer(Aspect.FIRE, 4), 4, "ignis refused");
        helper.assertValueEqual(jar.addToContainer(Aspect.WATER, 4), 0, "aqua accepted");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        BlockPos absolute = helper.absolutePos(TABLE);
        for (Direction side : List.of(jar.facing, Direction.UP)) {
            helper.getBlockState(TABLE).useWithoutItem(helper.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(absolute), side, absolute, false));
        }

        helper.assertTrue(jar.aspectFilter == null, "label taken off");
        helper.assertItemEntityCountIs(ModItems.LABEL.get(), TABLE, 2.0, 1);
        helper.assertValueEqual(jar.amount, 0, "jar emptied");
        helper.succeed();
    }

    private static void jarItem(GameTestHelper helper) {
        TileJarFillable jar = placeJar(helper, ModBlocks.JAR_NORMAL.get(), Aspect.FIRE, 40);
        jar.aspectFilter = Aspect.FIRE;
        jar.blocked = true;
        List<ItemStack> drops = Block.getDrops(helper.getBlockState(TABLE), helper.getLevel(), helper.absolutePos(TABLE), jar);
        helper.assertValueEqual(drops.size(), 2, "jar and brace");
        ItemStack item = drops.getFirst();
        helper.assertValueEqual(item.get(ModDataComponents.ASPECTS), new AspectList().add(Aspect.FIRE, 40), "essentia on the item");
        assertStack(helper, drops.get(1), ModItems.JAR_BRACE.get(), 1, "brace");

        // top the item up from an alembic, then place it again
        helper.setBlock(TABLE, ModBlocks.ALEMBIC.get());
        helper.getBlockEntity(TABLE, TileAlembic.class).addToContainer(Aspect.FIRE, 60);
        ServerPlayer player = player(helper);
        useFirst(helper, player, item, TABLE, Direction.UP);
        helper.setBlock(TABLE, ModBlocks.JAR_NORMAL.get());
        TileJarFillable placed = helper.getBlockEntity(TABLE, TileJarFillable.class);
        placed.applyComponentsFromItemStack(player.getMainHandItem());
        helper.assertValueEqual(placed.amount, 100, "essentia in the placed jar");
        helper.assertTrue(placed.aspect == Aspect.FIRE && placed.aspectFilter == Aspect.FIRE, "aspect and label of the placed jar");

        placed.takeFromContainer(Aspect.FIRE, 100);
        placed.aspectFilter = null;
        ItemStack empty = Block.getDrops(helper.getBlockState(TABLE), helper.getLevel(), helper.absolutePos(TABLE), placed).getFirst();
        helper.assertTrue(ItemStack.isSameItemSameComponents(empty, new ItemStack(ModBlocks.JAR_NORMAL.get())), "empty jars stack with new ones");
        helper.succeed();
    }

    private static void voidJar(GameTestHelper helper) {
        helper.assertValueEqual(placeJar(helper, ModBlocks.JAR_NORMAL.get(), Aspect.FIRE, 245).addToContainer(Aspect.FIRE, 10), 5, "left over from a warded jar");
        TileJarFillable jar = placeJar(helper, ModBlocks.JAR_VOID.get(), Aspect.FIRE, 245);
        helper.assertValueEqual(jar.addToContainer(Aspect.FIRE, 10), 0, "left over from a void jar");
        helper.assertValueEqual(jar.amount, 250, "void jar");
        helper.assertValueEqual(jar.addToContainer(Aspect.WATER, 10), 10, "another aspect is still refused");
        helper.succeed();
    }

    private static void voidJarRecipe(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 100);
        ItemStack jar = new ItemStack(ModBlocks.JAR_NORMAL.get());
        jar.set(ModDataComponents.ASPECTS, new AspectList().add(Aspect.FIRE, 40));
        tile.inventoryCraft.setItem(4, jar);
        setCrystals(tile, Aspect.ENTROPY, 1);
        ServerPlayer player = player(helper);
        ContainerArcaneWorkbench menu = open(tile, player);
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        assertStack(helper, menu.getCarried(), ModBlocks.JAR_VOID.get().asItem(), 1, "crafted");
        helper.assertValueEqual(menu.getCarried().get(ModDataComponents.ASPECTS), new AspectList().add(Aspect.FIRE, 40), "contents");
        helper.succeed();
    }

    private static ItemStack craft(GameTestHelper helper, ItemStack... grid) {
        CraftingInput input = CraftingInput.of(grid.length, 1, List.of(grid));
        return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private static void labelRecipes(GameTestHelper helper) {
        ItemStack label = new ItemStack(ModItems.LABEL.get());
        ItemStack marked = craft(helper, ModItems.PHIAL.get().makeStack(Aspect.FIRE), label);
        assertStack(helper, marked, ModItems.LABEL.get(), 1, "marked label");
        helper.assertTrue(marked.has(ModDataComponents.ASPECTS) && marked.get(ModDataComponents.ASPECTS).getAmount(Aspect.FIRE) > 0, "marked with ignis");
        helper.assertTrue(craft(helper, new ItemStack(ModItems.PHIAL.get()), label).isEmpty(), "an empty phial marks nothing");
        helper.assertTrue(ItemStack.matches(craft(helper, marked), label), "marked label wiped clean");
        assertStack(helper, craft(helper, new ItemStack(Items.RED_DYE), new ItemStack(ModBlocks.NITOR.get(DyeColor.YELLOW).get())),
                ModBlocks.NITOR.get(DyeColor.RED).get().asItem(), 1, "dyed nitor");
        helper.succeed();
    }

    private static void alumentum(GameTestHelper helper) {
        BlockPos glass = TABLE.above(2);
        helper.setBlock(glass, Blocks.GLASS);
        Vec3 from = Vec3.atCenterOf(helper.absolutePos(glass)).add(0.0, 2.0, 0.0);
        EntityAlumentum alumentum = new EntityAlumentum(helper.getLevel(), from.x, from.y, from.z);
        alumentum.shoot(0.0, -1.0, 0.0, 1.5F, 0.0F);
        helper.assertTrue(Math.abs(alumentum.getDeltaMovement().length() - 0.75) < 0.01, "speed " + alumentum.getDeltaMovement());
        helper.getLevel().addFreshEntity(alumentum);
        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(Blocks.GLASS, glass);
            helper.assertTrue(alumentum.isRemoved(), "alumentum used up");
        });
    }

    private static void nitor(GameTestHelper helper) {
        helper.setBlock(TABLE, ModBlocks.NITOR.get(DyeColor.BLUE).get());
        helper.setBlock(TABLE.above(), ModBlocks.CRUCIBLE.get());
        TileCrucible crucible = helper.getBlockEntity(TABLE.above(), TileCrucible.class);
        crucible.fillWater();
        helper.succeedWhen(() -> helper.assertTrue(crucible.heat > 5, "crucible heat " + crucible.heat));
    }

    // ---------------------------------------------------------------- survival start

    private static void salisMundusRecipe(GameTestHelper helper) {
        ItemStack bowl = new ItemStack(Items.BOWL);
        ItemStack flint = new ItemStack(Items.FLINT);
        ItemStack redstone = new ItemStack(Items.REDSTONE);
        ItemStack aer = ModItems.CRYSTAL_ESSENCE.get().makeStack(Aspect.AIR);
        ItemStack ignis = ModItems.CRYSTAL_ESSENCE.get().makeStack(Aspect.FIRE);
        ItemStack vitium = ModItems.CRYSTAL_ESSENCE.get().makeStack(Aspect.FLUX);
        assertStack(helper, craft(helper, vitium, bowl, aer, redstone, ignis, flint), ModItems.SALIS_MUNDUS.get(), 1, "salis mundus");
        helper.assertTrue(craft(helper, aer, bowl, aer, redstone, ignis, flint).isEmpty(), "two crystals of one aspect");
        helper.assertTrue(craft(helper, aer, bowl, redstone, ignis, flint).isEmpty(), "two crystals only");
        helper.assertTrue(craft(helper, vitium, bowl, aer, redstone, ignis, new ItemStack(Items.STICK)).isEmpty(), "stick for flint");
        helper.assertTrue(craft(helper, vitium, bowl, aer, redstone, ignis, flint, new ItemStack(Items.STICK)).isEmpty(), "extra stick");

        CraftingInput input = CraftingInput.of(3, 2, List.of(vitium, bowl, aer, redstone, ignis, flint.copyWithCount(5)));
        List<ItemStack> left = RecipeMagicDust.INSTANCE.getRemainingItems(input);
        for (int slot = 0; slot < 6; slot++) {
            ItemStack expected = slot == 1 ? bowl : slot == 5 ? flint : ItemStack.EMPTY;
            helper.assertTrue(ItemStack.matches(left.get(slot), expected), "left in slot " + slot + ": " + left.get(slot));
        }
        helper.succeed();
    }

    private static void crystalDrops(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(TABLE);
        for (var entry : ModBlocks.BLOCKS.getEntries()) {
            if (!(entry.get() instanceof BlockCrystal crystal)) continue;
            for (int size = 0; size < 4; size++) {
                List<ItemStack> drops = Block.getDrops(crystal.defaultBlockState().setValue(BlockCrystal.SIZE, size), helper.getLevel(), pos, null);
                helper.assertTrue(drops.size() == 1 && ItemStack.matches(drops.getFirst(),
                        ModItems.CRYSTAL_ESSENCE.get().makeStack(crystal.aspect).copyWithCount(size + 1)), entry.getId() + " size " + size + ": " + drops);
            }
        }
        helper.succeed();
    }

    private static void randomTicks(GameTestHelper helper, BlockPos relative, int count) {
        BlockPos pos = helper.absolutePos(relative);
        for (int i = 0; i < count; i++) {
            helper.getLevel().getBlockState(pos).randomTick(helper.getLevel(), pos, helper.getLevel().getRandom());
        }
    }

    private static void crystalGrowth(GameTestHelper helper) {
        // above the barrier cage of the test, which would leave no room to spread
        BlockPos crystal = TABLE.above(5);
        BlockPos pos = helper.absolutePos(crystal);
        BlockCrystal ignis = ModBlocks.CRYSTAL_IGNIS.get();
        helper.setBlock(crystal.below(), Blocks.STONE);
        // no vis: every lost spike feeds 10 vis back, until the aura is above 10
        setVis(helper, 0);
        helper.setBlock(crystal, ignis.stateFor(helper.getLevel(), pos, 3, 1));
        randomTicks(helper, crystal, 200);
        helper.assertBlockProperty(crystal, BlockCrystal.SIZE, 1);
        helper.assertValueEqual(AuraHelper.getVis(helper.getLevel(), pos), 20.0F, "vis fed back");
        // the last spike stays when it is alone
        setVis(helper, 0);
        helper.setBlock(crystal, ignis.stateFor(helper.getLevel(), pos, 0, 1));
        randomTicks(helper, crystal, 200);
        helper.assertBlockPresent(ignis, crystal);
        // rich aura: grows and spreads down to 10 above the base, 10 vis per spike
        float rich = AuraHelper.getAuraBase(helper.getLevel(), pos) + 55.0F;
        setVis(helper, rich);
        randomTicks(helper, crystal, 20_000);
        int spikes = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            BlockState state = helper.getLevel().getBlockState(p);
            if (state.is(ignis)) {
                spikes += state.getValue(BlockCrystal.SIZE) + 1;
                helper.assertTrue(state.canSurvive(helper.getLevel(), p), "crystal without rock at " + p);
                helper.getLevel().setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            }
        }
        helper.assertValueEqual(spikes, 6, "spikes after 5 growths");
        helper.assertValueEqual(AuraHelper.getVis(helper.getLevel(), pos), rich - 50.0F, "vis paid");
        helper.setBlock(crystal.below(), Blocks.AIR);
        helper.succeed();
    }

    /** Fills the chunk above the test with stone pillars, runs the feature there and clears it again. */
    private static void crystalFeature(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos corner = ChunkPos.containing(helper.absolutePos(TABLE)).getWorldPosition().atY(level.getMinY());
        List<BlockPos> pillars = new ArrayList<>();
        int top = helper.absolutePos(TABLE).getY() + 40;
        for (int x = 0; x < 16; x += 2) {
            for (int z = 0; z < 16; z += 2) {
                for (int y = helper.absolutePos(TABLE).getY() + 4; y < top; y++) {
                    pillars.add(new BlockPos(corner.getX() + x, y, corner.getZ() + z));
                }
            }
        }
        pillars.forEach(p -> level.setBlock(p, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS));
        ConfiguredFeature<?, ?> feature = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "crystals"))).value();
        int most = 0;
        String error = null;
        for (int run = 0; run < 10; run++) {
            feature.place(level, level.getChunkSource().getGenerator(), level.getRandom(), corner);
            int spikes = 0;
            for (BlockPos p : BlockPos.betweenClosed(corner, new BlockPos(corner.getX() + 15, top, corner.getZ() + 15))) {
                BlockState state = level.getBlockState(p);
                if (!(state.getBlock() instanceof BlockCrystal)) continue;
                spikes += state.getValue(BlockCrystal.SIZE);
                if (!state.canSurvive(level, p) || state != Block.updateFromNeighbourShapes(state, level, p)) error = state + " at " + p;
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            most = Math.max(most, spikes);
        }
        pillars.forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
        helper.assertTrue(error == null, "badly attached crystal " + error);
        // the chunk limit is checked after a cluster of up to 27 * 3
        helper.assertTrue(most > 0 && most <= 64 + 81, "spikes in a chunk: " + most);
        helper.succeed();
    }

    private static void biomeFeatures(GameTestHelper helper) {
        assertFeatures(helper, Biomes.PLAINS, "crystals", "ore_amber", "ore_cinnabar", "ore_quartz", "vegetation");
        assertFeatures(helper, Biomes.END_HIGHLANDS, "crystals", "ore_amber", "ore_cinnabar", "ore_quartz", "vegetation");
        assertFeatures(helper, Biomes.NETHER_WASTES, "crystals_nether");
        helper.succeed();
    }

    private static void assertFeatures(GameTestHelper helper, ResourceKey<Biome> biome, String... expected) {
        List<String> found = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome).value()
                .getGenerationSettings().features().stream().flatMap(step -> step.stream())
                .map(feature -> feature.unwrapKey().orElseThrow().identifier())
                .filter(id -> id.getNamespace().equals(Thaumcraft.MODID)).map(Identifier::getPath).sorted().toList();
        helper.assertValueEqual(found, List.of(expected), "features of " + biome.identifier());
    }

    // ------------------------------------------------------------------ trees and plants

    /** High above the test, out of its barrier cage: 17x17 of soil in cleared air. */
    private static BlockPos meadow(GameTestHelper helper, Block soil) {
        BlockPos pos = helper.absolutePos(TABLE.above(20));
        clearMeadow(helper, pos);
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-8, -1, -8), pos.offset(8, -1, 8))) {
            helper.getLevel().setBlock(p, soil.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return pos;
    }

    private static Iterable<BlockPos> meadowBlocks(BlockPos pos) {
        return BlockPos.betweenClosed(pos.offset(-18, -2, -18), pos.offset(18, 45, 18));
    }

    private static void clearMeadow(GameTestHelper helper, BlockPos pos) {
        for (BlockPos p : meadowBlocks(pos)) {
            if (!helper.getLevel().getBlockState(p).isAir()) {
                helper.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    private static int count(GameTestHelper helper, BlockPos pos, Block block) {
        int count = 0;
        for (BlockPos p : meadowBlocks(pos)) {
            count += helper.getLevel().getBlockState(p).is(block) ? 1 : 0;
        }
        return count;
    }

    private static void placeSapling(GameTestHelper helper, BlockPos pos, Block sapling) {
        helper.getLevel().setBlock(pos, sapling.defaultBlockState().setValue(SaplingBlock.STAGE, 1), Block.UPDATE_CLIENTS);
    }

    private static void growSapling(GameTestHelper helper, BlockPos pos) {
        BlockState state = helper.getLevel().getBlockState(pos);
        ((SaplingBlock) state.getBlock()).advanceTree(helper.getLevel(), pos, state, helper.getLevel().getRandom());
    }

    /** Every leaf knows its distance to the trunk, and nearly none is so far that it falls. */
    private static void assertLeavesHold(GameTestHelper helper, BlockPos pos, Block leaf, Block log) {
        int leaves = 0;
        int falling = 0;
        for (BlockPos p : meadowBlocks(pos)) {
            BlockState state = helper.getLevel().getBlockState(p);
            if (!state.is(leaf)) continue;
            int expected = LeavesBlock.DECAY_DISTANCE;
            for (Direction direction : Direction.values()) {
                BlockState next = helper.getLevel().getBlockState(p.relative(direction));
                expected = Math.min(expected, next.is(log) ? 1 : next.is(leaf) ? next.getValue(LeavesBlock.DISTANCE) + 1 : 7);
            }
            helper.assertValueEqual(state.getValue(LeavesBlock.DISTANCE), expected, "leaf distance at " + p.subtract(pos));
            leaves++;
            falling += expected == LeavesBlock.DECAY_DISTANCE ? 1 : 0;
        }
        Thaumcraft.LOGGER.info("{}: {} logs, {} leaves, {} falling", leaf, count(helper, pos, log), leaves, falling);
        helper.assertTrue(leaves > 80 && falling * 10 < leaves, falling + " of " + leaves + " leaves fall");
    }

    private static void greatwood(GameTestHelper helper) {
        Block sapling = ModBlocks.SAPLING_GREATWOOD.get();
        Block log = ModBlocks.LOG_GREATWOOD.get();
        ServerLevel level = helper.getLevel();
        BlockPos pos = meadow(helper, Blocks.GRASS_BLOCK);
        placeSapling(helper, pos, sapling);
        growSapling(helper, pos);
        helper.assertTrue(level.getBlockState(pos).is(sapling), "a single greatwood sapling must not grow");

        for (int run = 0; run < 5; run++) {
            meadow(helper, Blocks.GRASS_BLOCK);
            for (int i = 0; i < 4; i++) {
                placeSapling(helper, pos.offset(i & 1, 0, i >> 1), sapling);
            }
            growSapling(helper, pos.offset(1, 0, 1));
            for (int i = 0; i < 4; i++) {
                helper.assertTrue(level.getBlockState(pos.offset(i & 1, 0, i >> 1)).is(log), "2x2 trunk");
            }
            assertLeavesHold(helper, pos, ModBlocks.LEAVES_GREATWOOD.get(), log);
            helper.assertValueEqual(count(helper, pos, Blocks.SPAWNER), 0, "spawners under a grown tree");
        }

        meadow(helper, Blocks.GRASS_BLOCK);
        helper.assertTrue(new WorldGenGreatwoodTrees(level, level.getRandom(), true).generate(pos), "natural greatwood");
        helper.assertTrue(level.getBlockState(pos.below()).is(Blocks.SPAWNER), "spider spawner");
        helper.assertTrue(level.getBlockEntity(pos.below(2)) instanceof ChestBlockEntity chest
                && chest.getLootTable() == BuiltInLootTables.SIMPLE_DUNGEON, "dungeon chest");
        helper.assertTrue(count(helper, pos, Blocks.COBWEB) > 0, "cobwebs");
        clearMeadow(helper, pos);
        helper.succeed();
    }

    private static void silverwood(GameTestHelper helper) {
        Block log = ModBlocks.LOG_SILVERWOOD.get();
        ServerLevel level = helper.getLevel();
        BlockPos pos = meadow(helper, Blocks.GRASS_BLOCK);
        for (int run = 0; run < 5; run++) {
            meadow(helper, Blocks.GRASS_BLOCK);
            placeSapling(helper, pos, ModBlocks.SAPLING_SILVERWOOD.get());
            growSapling(helper, pos);
            helper.assertTrue(level.getBlockState(pos).is(log), "trunk");
            helper.assertTrue(level.getBlockState(pos.below()).is(Blocks.DIRT), "dirt under the trunk");
            helper.assertValueEqual(level.getBlockState(pos.east(2)).getValue(RotatedPillarBlock.AXIS), Direction.Axis.X, "root axis");
            assertLeavesHold(helper, pos, ModBlocks.LEAVES_SILVERWOOD.get(), log);
            helper.assertValueEqual(count(helper, pos, ModBlocks.SHIMMERLEAF.get()), 0, "flowers around a grown tree");
        }

        int flowers = 0;
        for (int run = 0; run < 5; run++) {
            meadow(helper, Blocks.GRASS_BLOCK);
            helper.assertTrue(new WorldGenSilverwoodTrees(level, level.getRandom(), true).generate(pos), "natural silverwood");
            flowers += count(helper, pos, ModBlocks.SHIMMERLEAF.get());
        }
        helper.assertTrue(flowers > 0, "shimmerleaves around natural trees");
        clearMeadow(helper, pos);
        helper.succeed();
    }

    private static void blockedTrees(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (boolean soil : new boolean[] {false, true}) {
            BlockPos pos = meadow(helper, soil ? Blocks.GRASS_BLOCK : Blocks.STONE);
            if (soil) {
                level.setBlock(pos.offset(1, 4, 0), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            helper.assertFalse(new WorldGenGreatwoodTrees(level, level.getRandom(), true).generate(pos), "greatwood, soil " + soil);
            helper.assertFalse(new WorldGenSilverwoodTrees(level, level.getRandom(), true).generate(pos), "silverwood, soil " + soil);
            helper.assertTrue(level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).is(soil ? Blocks.GRASS_BLOCK : Blocks.STONE),
                    "a tree that does not fit changes nothing");
            clearMeadow(helper, pos);
        }
        for (Block cover : new Block[] {Blocks.SHORT_GRASS, Blocks.LEAF_LITTER}) {
            BlockPos pos = meadow(helper, Blocks.GRASS_BLOCK);
            level.setBlock(pos, cover.defaultBlockState(), Block.UPDATE_CLIENTS);
            helper.assertValueEqual(new WorldGenGreatwoodTrees(level, level.getRandom(), false).generate(pos),
                    cover == Blocks.LEAF_LITTER, "greatwood on " + cover);
            clearMeadow(helper, pos);
        }
        helper.succeed();
    }

    private static void silverwoodLeaves(GameTestHelper helper) {
        BlockState growing = ModBlocks.LEAVES_SILVERWOOD.get().defaultBlockState().setValue(LeavesBlock.DISTANCE, 1);
        helper.assertTrue(growing.isRandomlyTicking(), "silverwood leaves tick");
        helper.assertFalse(growing.setValue(LeavesBlock.PERSISTENT, true).isRandomlyTicking(), "placed leaves do not");
        setVis(helper, 0);
        helper.setBlock(TABLE, growing);
        randomTicks(helper, TABLE, 100);
        float vis = AuraHelper.getVis(helper.getLevel(), helper.absolutePos(TABLE));
        helper.assertTrue(Math.abs(vis - 1.0F) < 0.001F, "vis from 100 ticks: " + vis);
        float full = AuraHelper.getAuraBase(helper.getLevel(), helper.absolutePos(TABLE)) + 1.0F;
        setVis(helper, full);
        randomTicks(helper, TABLE, 100);
        helper.assertValueEqual(AuraHelper.getVis(helper.getLevel(), helper.absolutePos(TABLE)), full, "full aura");
        helper.succeed();
    }

    private static void plants(GameTestHelper helper) {
        Block[] soils = {Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.SAND, Blocks.TERRACOTTA, Blocks.STONE};
        for (int i = 0; i < soils.length; i++) {
            helper.setBlock(TABLE, soils[i]);
            BlockPos above = helper.absolutePos(TABLE.above());
            boolean shimmerleaf = ModBlocks.SHIMMERLEAF.get().defaultBlockState().canSurvive(helper.getLevel(), above);
            boolean cinderpearl = ModBlocks.CINDERPEARL.get().defaultBlockState().canSurvive(helper.getLevel(), above);
            helper.assertValueEqual(shimmerleaf, i < 2, "shimmerleaf on " + soils[i]);
            helper.assertValueEqual(cinderpearl, i > 0 && i < 4, "cinderpearl on " + soils[i]);
            helper.assertTrue(ModBlocks.VISHROOM.get().defaultBlockState().canSurvive(helper.getLevel(), above), "vishroom on " + soils[i]);
        }
        assertStack(helper, craft(helper, new ItemStack(ModBlocks.SHIMMERLEAF.get())), ModItems.QUICKSILVER.get(), 1, "shimmerleaf");
        assertStack(helper, craft(helper, new ItemStack(ModBlocks.CINDERPEARL.get())), Items.BLAZE_POWDER, 1, "cinderpearl");
        helper.succeed();
    }
}
