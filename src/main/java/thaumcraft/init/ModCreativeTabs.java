package thaumcraft.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.items.ItemGenericEssentiaContainer;
import thaumcraft.common.blocks.crafting.BlockThaumatorium;
import thaumcraft.common.blocks.devices.BlockInfernalFurnace;
import thaumcraft.common.blocks.misc.BlockPlaceholder;
import thaumcraft.common.golems.ItemGolemPlacer;
import thaumcraft.common.items.baubles.ItemVerdantCharm;
import thaumcraft.common.items.consumables.ItemPhial;

/** Port of 1.12.2 ConfigItems.TABTC. */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Thaumcraft.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> THAUMCRAFT = CREATIVE_MODE_TABS.register("thaumcraft", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.thaumcraft"))
            .icon(() -> ModItems.GOGGLES.get().getDefaultInstance())
            .displayItems((params, output) -> ModItems.ITEMS.getEntries().forEach(e -> {
                if (e.get() instanceof SpawnEggItem) {
                    return; // among those of vanilla
                }
                if (e == ModItems.ENCHANTED_PLACEHOLDER) {
                    return; // only for show
                }
                if (e == ModItems.THAUMONOMICON_CHEAT && !ModConfig.ALLOW_CHEAT_SHEET.get()) {
                    return;
                }
                // 1.12 setCreativeTab(null): made in the world only
                if (e.get() instanceof BlockItem item && item.getBlock() instanceof Block block
                            && (block instanceof BlockThaumatorium || block instanceof BlockInfernalFurnace || block instanceof BlockPlaceholder)) {
                    return;
                }
                // 1.12 getSubItems: essentia containers list one stack per aspect
                if (e.get() instanceof ItemPhial) {
                    output.accept(e.get());
                }

                if (e.get() instanceof ItemGenericEssentiaContainer container) {
                    Aspect.aspects.values().forEach(a -> output.accept(container.makeStack(a)));
                } else {
                    output.accept(ModItems.infused(e.get().getDefaultInstance()));
                }
                if (e == ModItems.GOLEM) {
                    ItemGolemPlacer.examples().forEach(output::accept);
                    return;
                }
                if (e == ModItems.VERDANT_CHARM) { // 1.12 getSubItems
                    for (int kind : new int[] {ItemVerdantCharm.LIFE, ItemVerdantCharm.SUSTAIN}) {
                        ItemStack charm = e.get().getDefaultInstance();
                        charm.set(ModDataComponents.CHARM_TYPE.get(), kind);
                        output.accept(charm);
                    }
                }
            }))
            .build());

    public static void addSpawnEggs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            ModItems.ITEMS.getEntries().stream().filter(e -> e.get() instanceof SpawnEggItem).forEach(e -> event.accept(e.get()));
        }
    }

    private ModCreativeTabs() {}
}
