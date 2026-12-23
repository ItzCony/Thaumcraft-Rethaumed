package thaumcraft.common.golems;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemProperties;
import thaumcraft.api.golems.parts.GolemAddon;
import thaumcraft.api.golems.parts.GolemArm;
import thaumcraft.api.golems.parts.GolemHead;
import thaumcraft.api.golems.parts.GolemLeg;
import thaumcraft.api.golems.parts.GolemMaterial;
import thaumcraft.api.golems.parts.GolemPart;
import thaumcraft.api.golems.parts.PartModel;
import thaumcraft.api.golems.parts.PartModel.EnumAttachPoint;
import thaumcraft.common.golems.parts.GolemArmDart;
import thaumcraft.common.golems.parts.GolemLegLevitator;
import thaumcraft.common.golems.parts.GolemLegWheels;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 GolemProperties: a byte of a long for each part, and one for the rank. */
public class GolemProperties implements IGolemProperties {
    private static final int MATERIAL = 0;
    private static final int HEAD = 1;
    private static final int ARMS = 2;
    private static final int LEGS = 3;
    private static final int ADDON = 4;
    private static final int RANK = 5;

    static {
        GolemMaterial.register(new GolemMaterial("WOOD", List.of("MATSTUDWOOD"), id("textures/entity/golems/mat_wood.png"), 5059370, 6, 2, 1,
                stack(ModBlocks.PLANK_GREATWOOD, 1), stack(ModItems.MECHANISM_SIMPLE, 1), EnumGolemTrait.LIGHT));
        GolemMaterial.register(new GolemMaterial("IRON", List.of("MATSTUDIRON"), id("textures/entity/golems/mat_iron.png"), 16777215, 20, 8, 3,
                stack(ModItems.PLATE_IRON, 1), stack(ModItems.MECHANISM_SIMPLE, 1), EnumGolemTrait.HEAVY, EnumGolemTrait.FIREPROOF, EnumGolemTrait.BLASTPROOF));
        GolemMaterial.register(new GolemMaterial("CLAY", List.of("MATSTUDCLAY"), id("textures/entity/golems/mat_clay.png"), 13071447, 10, 4, 2,
                stack(() -> Items.TERRACOTTA, 1), stack(ModItems.MECHANISM_SIMPLE, 1), EnumGolemTrait.FIREPROOF));
        GolemMaterial.register(new GolemMaterial("BRASS", List.of("MATSTUDBRASS"), id("textures/entity/golems/mat_brass.png"), 15638812, 16, 6, 3,
                stack(ModItems.PLATE_BRASS, 1), stack(ModItems.MECHANISM_SIMPLE, 1), EnumGolemTrait.LIGHT));
        GolemMaterial.register(new GolemMaterial("THAUMIUM", List.of("MATSTUDTHAUMIUM"), id("textures/entity/golems/mat_thaumium.png"), 5257074, 24, 10, 4,
                stack(ModItems.PLATE_THAUMIUM, 1), stack(ModItems.MECHANISM_SIMPLE, 1), EnumGolemTrait.HEAVY, EnumGolemTrait.FIREPROOF, EnumGolemTrait.BLASTPROOF));
        GolemMaterial.register(new GolemMaterial("VOID", List.of("MATSTUDVOID"), id("textures/entity/golems/mat_void.png"), 1445161, 20, 6, 4,
                stack(ModItems.PLATE_VOID, 1), stack(ModItems.MECHANISM_SIMPLE, 1), EnumGolemTrait.REPAIR));
        GolemHead.register(new GolemHead("BASIC", List.of("MINDCLOCKWORK"), id("textures/misc/golem/head_basic.png"),
                new PartModel(id("models/obj/golem_head_basic.obj"), null, EnumAttachPoint.HEAD),
                List.of(part(ModItems.MIND_CLOCKWORK, 1))));
        GolemHead.register(new GolemHead("SMART", List.of("MINDBIOTHAUMIC"), id("textures/misc/golem/head_smart.png"),
                new PartModel(id("models/obj/golem_head_smart.obj"), id("textures/entity/golems/golem_head_other.png"), EnumAttachPoint.HEAD),
                List.of(part(ModItems.MIND_BIOTHAUMIC, 1)), EnumGolemTrait.SMART, EnumGolemTrait.FRAGILE));
        GolemHead.register(new GolemHead("SMART_ARMORED", List.of("MINDBIOTHAUMIC", "GOLEMCOMBATADV"), id("textures/misc/golem/head_smartarmor.png"),
                new PartModel(id("models/obj/golem_head_smart_armor.obj"), null, EnumAttachPoint.HEAD),
                List.of(part(ModItems.MIND_BIOTHAUMIC, 1), part(ModItems.PLATE_BRASS, 1), GolemPart.BASE, part(() -> Items.WHITE_WOOL, 1)), EnumGolemTrait.SMART));
        GolemHead.register(new GolemHead("SCOUT", List.of("GOLEMVISION"), id("textures/misc/golem/head_scout.png"),
                new PartModel(id("models/obj/golem_head_scout.obj"), id("textures/entity/golems/golem_head_other.png"), EnumAttachPoint.HEAD),
                List.of(part(ModItems.MIND_CLOCKWORK, 1), part(ModItems.MODULE_VISION, 1)), EnumGolemTrait.SCOUT, EnumGolemTrait.FRAGILE));
        GolemHead.register(new GolemHead("SMART_SCOUT", List.of("GOLEMVISION", "MINDBIOTHAUMIC"), id("textures/misc/golem/head_smartscout.png"),
                new PartModel(id("models/obj/golem_head_scout_smart.obj"), id("textures/entity/golems/golem_head_other.png"), EnumAttachPoint.HEAD),
                List.of(part(ModItems.MIND_BIOTHAUMIC, 1), part(ModItems.MODULE_VISION, 1)), EnumGolemTrait.SCOUT, EnumGolemTrait.SMART, EnumGolemTrait.FRAGILE));
        GolemArm.register(new GolemArm("BASIC", List.of("MINDCLOCKWORK"), id("textures/misc/golem/arms_basic.png"),
                new PartModel(id("models/obj/golem_arms_basic.obj"), null, EnumAttachPoint.ARMS),
                List.of()));
        GolemArm.register(new GolemArm("FINE", List.of("MATSTUDBRASS"), id("textures/misc/golem/arms_fine.png"),
                new PartModel(id("models/obj/golem_arms_fine.obj"), null, EnumAttachPoint.ARMS),
                List.of(part(ModItems.MECHANISM_SIMPLE, 1), GolemPart.BASE), EnumGolemTrait.DEFT, EnumGolemTrait.FRAGILE));
        GolemArm.register(new GolemArm("CLAWS", List.of("GOLEMCOMBATADV"), id("textures/misc/golem/arms_claws.png"),
                new PartModel(id("models/obj/golem_arms_claws.obj"), id("textures/entity/golems/golem_arms_claws.png"), EnumAttachPoint.ARMS),
                List.of(part(ModItems.MODULE_AGGRESSION, 1), part(() -> Items.SHEARS, 2), GolemPart.BASE), EnumGolemTrait.FIGHTER, EnumGolemTrait.CLUMSY, EnumGolemTrait.BRUTAL));
        GolemArm.register(new GolemArm("BREAKERS", List.of("GOLEMBREAKER"), id("textures/misc/golem/arms_breakers.png"),
                new PartModel(id("models/obj/golem_arms_breakers.obj"), id("textures/entity/golems/golem_arms_breakers.png"), EnumAttachPoint.ARMS),
                List.of(part(() -> Items.DIAMOND, 2), GolemPart.BASE, part(() -> Items.PISTON, 2)), EnumGolemTrait.BREAKER, EnumGolemTrait.CLUMSY, EnumGolemTrait.BRUTAL));
        GolemArm.register(new GolemArm("DARTS", List.of("GOLEMCOMBATADV"), id("textures/misc/golem/arms_darts.png"),
                new PartModel(id("models/obj/golem_arms_darter.obj"), id("textures/entity/golems/golem_arms_darter.png"), EnumAttachPoint.ARMS),
                List.of(part(ModItems.MODULE_AGGRESSION, 1), part(() -> Items.DISPENSER, 2), part(() -> Items.ARROW, 32), GolemPart.MECH), new GolemArmDart(), EnumGolemTrait.FIGHTER, EnumGolemTrait.CLUMSY, EnumGolemTrait.RANGED, EnumGolemTrait.FRAGILE));
        GolemLeg.register(new GolemLeg("WALKER", List.of("MINDCLOCKWORK"), id("textures/misc/golem/legs_walker.png"),
                new PartModel(id("models/obj/golem_legs_walker.obj"), null, EnumAttachPoint.LEGS),
                List.of(GolemPart.BASE, GolemPart.MECH)));
        GolemLeg.register(new GolemLeg("ROLLER", List.of("MINDCLOCKWORK"), id("textures/misc/golem/legs_roller.png"),
                new PartModel(id("models/obj/golem_legs_wheel.obj"), id("textures/entity/golems/golem_legs_wheel.png"), EnumAttachPoint.BODY),
                List.of(part(() -> Items.BOWL, 2), part(() -> Items.LEATHER, 1), GolemPart.MECH), new GolemLegWheels(), EnumGolemTrait.WHEELED));
        GolemLeg.register(new GolemLeg("CLIMBER", List.of("GOLEMCLIMBER"), id("textures/misc/golem/legs_climber.png"),
                new PartModel(id("models/obj/golem_legs_climber.obj"), id("textures/block/base_metal.png"), EnumAttachPoint.LEGS),
                List.of(part(() -> Items.FLINT, 4), GolemPart.BASE, GolemPart.MECH, GolemPart.MECH), EnumGolemTrait.CLIMBER));
        GolemLeg.register(new GolemLeg("FLYER", List.of("GOLEMFLYER"), id("textures/misc/golem/legs_flyer.png"),
                new PartModel(id("models/obj/golem_legs_floater.obj"), id("textures/entity/golems/golem_legs_floater.png"), EnumAttachPoint.BODY),
                List.of(part(ModBlocks.LEVITATOR, 1), part(ModItems.PLATE_BRASS, 4), part(() -> Items.SLIME_BALL, 1), GolemPart.MECH), new GolemLegLevitator(), EnumGolemTrait.FLYER, EnumGolemTrait.FRAGILE));
        GolemAddon.register(new GolemAddon("NONE", List.of("MINDCLOCKWORK"), id("textures/block/blank.png"),
                null, List.of()));
        GolemAddon.register(new GolemAddon("ARMORED", List.of("GOLEMCOMBATADV"), id("textures/misc/golem/addon_armored.png"),
                new PartModel(id("models/obj/golem_armor.obj"), null, EnumAttachPoint.BODY),
                List.of(GolemPart.BASE, GolemPart.BASE, GolemPart.BASE, GolemPart.BASE), EnumGolemTrait.ARMORED, EnumGolemTrait.HEAVY));
        GolemAddon.register(new GolemAddon("FIGHTER", List.of("SEALGUARD"), id("textures/misc/golem/addon_fighter.png"),
                null, List.of(part(ModItems.MODULE_AGGRESSION, 1), GolemPart.MECH), EnumGolemTrait.FIGHTER));
        GolemAddon.register(new GolemAddon("HAULER", List.of("MINDCLOCKWORK"), id("textures/misc/golem/addon_hauler.png"),
                new PartModel(id("models/obj/golem_hauler.obj"), id("textures/entity/golems/golem_hauler.png"), EnumAttachPoint.BODY),
                List.of(part(() -> Items.LEATHER, 1), part(() -> Items.CHEST, 1)), EnumGolemTrait.HAULER));
    }

    private long data;
    private @Nullable Set<EnumGolemTrait> traits;

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, path);
    }

    private static Supplier<ItemStack> stack(Supplier<? extends ItemLike> item, int count) {
        return () -> new ItemStack(item.get(), count);
    }

    private static Function<GolemMaterial, ItemStack> part(Supplier<? extends ItemLike> item, int count) {
        return material -> new ItemStack(item.get(), count);
    }

    public static GolemProperties fromLong(long data) {
        GolemProperties properties = new GolemProperties();
        properties.data = data;
        return properties;
    }

    @Override
    public long toLong() {
        return this.data;
    }

    private int get(int index) {
        return (byte) (this.data >> index * 8);
    }

    private void set(int index, int value) {
        this.data = this.data & ~(0xFFL << index * 8) | (value & 0xFFL) << index * 8;
        this.traits = null;
    }

    /** The first one if there is no such part. */
    private <T> T get(int index, List<T> parts) {
        int part = this.get(index);
        return parts.get(part >= 0 && part < parts.size() ? part : 0);
    }

    @Override
    public Set<EnumGolemTrait> getTraits() {
        if (this.traits == null) {
            this.traits = EnumSet.noneOf(EnumGolemTrait.class);
            this.getMaterial().traits.forEach(this::addTraitSmart);
            this.getHead().traits.forEach(this::addTraitSmart);
            this.getArms().traits.forEach(this::addTraitSmart);
            this.getLegs().traits.forEach(this::addTraitSmart);
            this.getAddon().traits.forEach(this::addTraitSmart);
        }
        return this.traits;
    }

    private void addTraitSmart(EnumGolemTrait trait) {
        if (trait.opposite == null || !this.traits.remove(trait.opposite)) {
            this.traits.add(trait);
        }
    }

    @Override
    public boolean hasTrait(EnumGolemTrait trait) {
        return this.getTraits().contains(trait);
    }

    @Override
    public void setMaterial(GolemMaterial material) {
        this.set(MATERIAL, material.getId());
    }

    @Override
    public GolemMaterial getMaterial() {
        return this.get(MATERIAL, GolemMaterial.getMaterials());
    }

    @Override
    public void setHead(GolemHead head) {
        this.set(HEAD, head.getId());
    }

    @Override
    public GolemHead getHead() {
        return this.get(HEAD, GolemHead.getHeads());
    }

    @Override
    public void setArms(GolemArm arms) {
        this.set(ARMS, arms.getId());
    }

    @Override
    public GolemArm getArms() {
        return this.get(ARMS, GolemArm.getArms());
    }

    @Override
    public void setLegs(GolemLeg legs) {
        this.set(LEGS, legs.getId());
    }

    @Override
    public GolemLeg getLegs() {
        return this.get(LEGS, GolemLeg.getLegs());
    }

    @Override
    public void setAddon(GolemAddon addon) {
        this.set(ADDON, addon.getId());
    }

    @Override
    public GolemAddon getAddon() {
        return this.get(ADDON, GolemAddon.getAddons());
    }

    @Override
    public void setRank(int rank) {
        this.set(RANK, rank);
    }

    @Override
    public int getRank() {
        return this.get(RANK);
    }

    @Override
    public List<ItemStack> generateComponents() {
        List<ItemStack> components = new ArrayList<>();
        ItemStack base = this.getMaterial().componentBase.get();
        base.setCount(base.getCount() * 2);
        add(components, base);
        add(components, this.getMaterial().componentMechanism.get());
        for (GolemPart<?> part : List.of(this.getArms(), this.getLegs(), this.getHead(), this.getAddon())) {
            part.components.forEach(component -> add(components, component.apply(this.getMaterial())));
        }
        return components;
    }

    private static void add(List<ItemStack> components, ItemStack component) {
        for (ItemStack stack : components) {
            if (ItemStack.isSameItemSameComponents(stack, component)) {
                stack.grow(component.getCount());
                return;
            }
        }
        components.add(component);
    }
}
