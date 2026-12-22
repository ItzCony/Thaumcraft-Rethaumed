package thaumcraft.common.items.tools;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.phys.BlockHitResult;
import thaumcraft.api.ThaumcraftMaterials;
import thaumcraft.client.fx.FXDispatcher;

/** Port of 1.12.2 ItemElementalHoe: tills 3x3 blocks, or else makes plants grow. Sneaking it is an ordinary hoe. */
public class ItemElementalHoe extends HoeItem {
    public ItemElementalHoe(Properties properties) {
        super(ThaumcraftMaterials.TOOLMAT_ELEMENTAL, -3.0F, 0.0F, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isShiftKeyDown()) {
            return super.useOn(context);
        }
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        boolean did = false;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos pos = clicked.offset(x, 0, z);
                BlockHitResult hit = new BlockHitResult(context.getClickLocation().add(x, 0.0, z), context.getClickedFace(), pos, context.isInside());
                if (super.useOn(new UseOnContext(level, player, context.getHand(), context.getItemInHand(), hit)).consumesAction()) {
                    did = true;
                    if (level.isClientSide()) {
                        FXDispatcher.INSTANCE.drawBamf(pos.getX() + 0.5, pos.getY() + 1.01, pos.getZ() + 0.5,
                                0.3F, 0.12F, 0.1F, x == 0 && z == 0, false, Direction.UP);
                    }
                }
            }
        }
        if (!did && BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, clicked, player)) {
            context.getItemInHand().hurtAndBreak(3, player, context.getHand().asEquipmentSlot());
            if (level.isClientSide()) {
                FXDispatcher.INSTANCE.drawBlockMistParticles(clicked, 0x40FF40);
            } else {
                level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, clicked, 0);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
