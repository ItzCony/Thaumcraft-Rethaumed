package thaumcraft.init;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.common.container.ContainerArcaneWorkbench;
import thaumcraft.common.container.ContainerConstruct;
import thaumcraft.common.container.ContainerFocalManipulator;
import thaumcraft.common.container.ContainerFocusPouch;
import thaumcraft.common.container.ContainerGolemBuilder;
import thaumcraft.common.container.ContainerHandMirror;
import thaumcraft.common.container.ContainerLogistics;
import thaumcraft.common.container.ContainerPech;
import thaumcraft.common.container.ContainerPlayerExpanded;
import thaumcraft.common.container.ContainerPotionSprayer;
import thaumcraft.common.container.ContainerResearchTable;
import thaumcraft.common.container.ContainerSmelter;
import thaumcraft.common.container.ContainerSpa;
import thaumcraft.common.container.ContainerThaumatorium;
import thaumcraft.common.container.ContainerVoidSiphon;
import thaumcraft.common.container.SealBaseContainer;

/** Port of the 1.12.2 GUI ids (ProxyGUI). */
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Thaumcraft.MODID);

    public static final Supplier<MenuType<ContainerArcaneWorkbench>> ARCANE_WORKBENCH = MENUS.register("arcane_workbench",
            () -> new MenuType<>(ContainerArcaneWorkbench::new, FeatureFlags.DEFAULT_FLAGS));

    public static final Supplier<MenuType<ContainerSmelter>> SMELTER = MENUS.register("smelter",
            () -> new MenuType<>(ContainerSmelter::new, FeatureFlags.DEFAULT_FLAGS));

    public static final Supplier<MenuType<ContainerFocalManipulator>> WAND_WORKBENCH = MENUS.register("wand_workbench",
            () -> IMenuTypeExtension.create(ContainerFocalManipulator::new));
    public static final Supplier<MenuType<ContainerResearchTable>> RESEARCH_TABLE = MENUS.register("research_table",
            () -> IMenuTypeExtension.create(ContainerResearchTable::new));

    public static final Supplier<MenuType<ContainerThaumatorium>> THAUMATORIUM = MENUS.register("thaumatorium",
            () -> IMenuTypeExtension.create(ContainerThaumatorium::new));
    public static final Supplier<MenuType<ContainerHandMirror>> HAND_MIRROR = MENUS.register("hand_mirror",
            () -> new MenuType<>(ContainerHandMirror::new, FeatureFlags.DEFAULT_FLAGS));

    public static final Supplier<MenuType<ContainerVoidSiphon>> VOID_SIPHON = MENUS.register("void_siphon",
            () -> new MenuType<>(ContainerVoidSiphon::new, FeatureFlags.DEFAULT_FLAGS));

    public static final Supplier<MenuType<ContainerSpa>> SPA = MENUS.register("spa", () -> IMenuTypeExtension.create(ContainerSpa::new));

    public static final Supplier<MenuType<ContainerPotionSprayer>> POTION_SPRAYER = MENUS.register("potion_sprayer",
            () -> IMenuTypeExtension.create(ContainerPotionSprayer::new));

    public static final Supplier<MenuType<ContainerGolemBuilder>> GOLEM_BUILDER = MENUS.register("golem_builder",
            () -> IMenuTypeExtension.create(ContainerGolemBuilder::new));
    public static final Supplier<MenuType<ContainerLogistics>> LOGISTICS = MENUS.register("logistics",
            () -> new MenuType<>(ContainerLogistics::new, FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<MenuType<SealBaseContainer>> SEAL = MENUS.register("seal", () -> IMenuTypeExtension.create(SealBaseContainer::new));
    public static final Supplier<MenuType<ContainerConstruct>> CONSTRUCT = MENUS.register("construct",
            () -> IMenuTypeExtension.create(ContainerConstruct::new));
    public static final Supplier<MenuType<ContainerPech>> PECH = MENUS.register("pech", () -> IMenuTypeExtension.create(ContainerPech::new));

    public static final Supplier<MenuType<ContainerPlayerExpanded>> BAUBLES = MENUS.register("baubles",
            () -> new MenuType<>(ContainerPlayerExpanded::new, FeatureFlags.DEFAULT_FLAGS));

    public static final Supplier<MenuType<ContainerFocusPouch>> FOCUS_POUCH = MENUS.register("focus_pouch",
            () -> new MenuType<>(ContainerFocusPouch::new, FeatureFlags.DEFAULT_FLAGS));

    private ModMenus() {}
}
