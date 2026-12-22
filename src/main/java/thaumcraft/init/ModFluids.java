package thaumcraft.init;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import thaumcraft.Thaumcraft;
import thaumcraft.common.lib.fluids.ClassicFluid;

/** Port of the 1.12.2 fluids (ConfigBlocks.FluidPure and FluidDeath). TODO(taint): flux goo. */
public final class ModFluids {
    public static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Thaumcraft.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Thaumcraft.MODID);

    /** Only water and lava moved, carried and drowned anyone in 1.12: whoever is in this is not in a fluid. */
    public static class DryFluidType extends FluidType {
        public DryFluidType(Properties properties) {
            super(properties);
        }
    }

    public static final Supplier<FluidType> PURIFYING_FLUID_TYPE = type("purifying_fluid", 5, 1000);
    public static final Supplier<FluidType> LIQUID_DEATH_TYPE = type("liquid_death", 0, 1500);

    public static final Supplier<FlowingFluid> PURIFYING_FLUID = FLUIDS.register("purifying_fluid", () -> new ClassicFluid.Source(pure()));
    public static final Supplier<FlowingFluid> FLOWING_PURIFYING_FLUID =
            FLUIDS.register("flowing_purifying_fluid", () -> new ClassicFluid.Flowing(pure()));
    public static final Supplier<FlowingFluid> LIQUID_DEATH = FLUIDS.register("liquid_death", () -> new ClassicFluid.Source(death()));
    public static final Supplier<FlowingFluid> FLOWING_LIQUID_DEATH =
            FLUIDS.register("flowing_liquid_death", () -> new ClassicFluid.Flowing(death()));

    private static BaseFlowingFluid.Properties pure() {
        return properties(PURIFYING_FLUID_TYPE, PURIFYING_FLUID, FLOWING_PURIFYING_FLUID, ModItems.BUCKET_PURE, ModBlocks.PURIFYING_FLUID, 1, 5);
    }

    /** It gets only half as far as water: 1.12 setQuantaPerBlock(4). */
    private static BaseFlowingFluid.Properties death() {
        return properties(LIQUID_DEATH_TYPE, LIQUID_DEATH, FLOWING_LIQUID_DEATH, ModItems.BUCKET_DEATH, ModBlocks.LIQUID_DEATH, 2, 7);
    }

    private static Supplier<FluidType> type(String name, int light, int viscosity) {
        return TYPES.register(name, () -> new DryFluidType(FluidType.Properties.create().descriptionId("block.thaumcraft." + name)
                .lightLevel(light).viscosity(viscosity).rarity(Rarity.RARE).canPushEntity(false).canSwim(false).canDrown(false)
                .fallDistanceModifier(1.0F).pathType(null).adjacentPathType(null)));
    }

    private static BaseFlowingFluid.Properties properties(Supplier<FluidType> type, Supplier<FlowingFluid> still, Supplier<FlowingFluid> flowing,
            Supplier<? extends Item> bucket, Supplier<? extends LiquidBlock> block, int step, int tickRate) {
        return new BaseFlowingFluid.Properties(type, still, flowing).bucket(bucket).block(block).levelDecreasePerBlock(step)
                .tickRate(tickRate).explosionResistance(0.0F);
    }

    private ModFluids() {}
}
