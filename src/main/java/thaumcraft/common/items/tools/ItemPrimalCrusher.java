package thaumcraft.common.items.tools;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.ThaumcraftMaterials;

/** Port of 1.12.2 ItemPrimalCrusher: pickaxe and shovel in one, and no taint withstands it. It mends itself. */
public class ItemPrimalCrusher extends Item implements VoidGear {
    public ItemPrimalCrusher(Properties properties) {
        super(properties.tool(ThaumcraftMaterials.TOOLMAT_PRIMALVOID, ThaumcraftMaterials.MINEABLE_WITH_CRUSHER, 3.5F, -2.8F, 0.0F));
    }

    /** All but wood and plants, which is one block more than it is fast with. */
    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return state.is(Blocks.COBWEB) || super.isCorrectToolForDrops(stack, state);
    }

    @Override
    public int getWarp(ItemStack stack, @Nullable Player player) {
        return 2;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        VoidGear.mend(stack, level, owner);
    }
}
