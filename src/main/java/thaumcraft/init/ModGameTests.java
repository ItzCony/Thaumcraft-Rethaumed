package thaumcraft.init;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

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

    private static void charger(GameTestHelper helper) {
        TileArcaneWorkbench tile = placeTable(helper, 100);
        helper.setBlock(TABLE.above(), ModBlocks.ARCANE_WORKBENCH_CHARGER.get());
        int before = tile.getAura();
        helper.assertTrue(before > 100, "the charger reaches neighbouring chunks: " + before);
        tile.spendAura(90);
        helper.assertValueEqual(tile.getAura(), before - 90, "aura of the 3x3 chunks");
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
}
