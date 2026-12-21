package thaumcraft.common.blocks.world.plants;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

import thaumcraft.Thaumcraft;

/**
 * Port of 1.12.2 BlockSaplingTC.
 * 1.12.2: greatwood grows only from a 2x2 of saplings (like dark oak), silverwood from a single one.
 * The configured features thaumcraft:greatwood / thaumcraft:silverwood arrive with the worldgen port;
 * until then TreeGrower finds no feature and the sapling simply does not grow (no crash).
 */
public class BlockSaplingTC extends SaplingBlock {
    public static final ResourceKey<ConfiguredFeature<?, ?>> GREATWOOD_TREE = featureKey("greatwood");
    public static final ResourceKey<ConfiguredFeature<?, ?>> SILVERWOOD_TREE = featureKey("silverwood");

    public static final TreeGrower GREATWOOD = new TreeGrower(Thaumcraft.MODID + ":greatwood",
            Optional.of(GREATWOOD_TREE), Optional.empty(), Optional.empty());
    public static final TreeGrower SILVERWOOD = new TreeGrower(Thaumcraft.MODID + ":silverwood",
            Optional.empty(), Optional.of(SILVERWOOD_TREE), Optional.empty());

    public BlockSaplingTC(TreeGrower treeGrower, Properties properties) {
        super(treeGrower, properties);
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> featureKey(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, name));
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 60;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return 30;
    }
}
