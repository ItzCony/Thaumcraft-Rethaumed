package thaumcraft.common.lib.events;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.blocks.misc.BlockFluidDeath;
import thaumcraft.common.items.consumables.ItemBathSalts;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 EntityEvents, the part for the fluids. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class EntityEvents {
    @SubscribeEvent
    static void onItemExpire(ItemExpireEvent event) {
        ItemEntity item = event.getEntity();
        BlockPos pos = item.blockPosition();
        BlockState state = item.level().getBlockState(pos);
        if (item.getItem().getItem() instanceof ItemBathSalts && state.is(Blocks.WATER) && state.getFluidState().isSource()) {
            item.level().setBlockAndUpdate(pos, ModBlocks.PURIFYING_FLUID.get().defaultBlockState());
        }
    }

    /** Liquid death leaves the aspects of its victims. */
    @SubscribeEvent
    static void onDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        AspectList aspects = event.getSource().is(BlockFluidDeath.DISSOLVE) ? AspectHelper.getEntityAspects(entity) : null;
        if (aspects == null || aspects.size() == 0) {
            return;
        }
        RandomSource random = entity.getRandom();
        Aspect[] choices = aspects.getAspects();
        for (int i = Mth.nextInt(random, 1, 1 + aspects.visSize() / 10); i > 0; i--) {
            event.getDrops().add(new ItemEntity(entity.level(), entity.getX(), entity.getEyeY(), entity.getZ(),
                    ModItems.CRYSTAL_ESSENCE.get().makeStack(choices[random.nextInt(choices.length)])));
        }
    }

    private EntityEvents() {}
}
