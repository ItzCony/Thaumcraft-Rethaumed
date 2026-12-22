package thaumcraft.common.blocks.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import thaumcraft.common.lib.utils.LootBags;

/** Port of 1.12.2 BlockLoot: urns and crates full of loot. TODO(structures): they stand in barrows and ruins. */
public class BlockLoot extends Block {
    public static final VoxelShape URN = Block.box(2, 1, 2, 14, 13, 14);
    public static final VoxelShape CRATE = Block.box(1, 0, 1, 15, 14, 15);

    private final int rarity;
    private final VoxelShape shape;

    public BlockLoot(int rarity, VoxelShape shape, Properties properties) {
        super(properties);
        this.rarity = rarity;
        this.shape = shape;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shape;
    }

    /** The loot table only knows silk touch. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (!drops.isEmpty()) {
            return drops;
        }
        RandomSource rand = params.getLevel().getRandom();
        Float radius = params.getOptionalParameter(LootContextParams.EXPLOSION_RADIUS);
        drops = new ArrayList<>();
        int count = 1 + this.rarity + rand.nextInt(3);
        for (int a = 0; a < count; a++) {
            ItemStack loot = LootBags.generate(this.rarity, rand, params.getLevel().registryAccess());
            if (radius == null || rand.nextFloat() <= 1.0F / radius) {
                drops.add(loot);
            }
        }
        return drops;
    }
}
