package thaumcraft.common.entities.construct;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** Port of 1.12.2 ItemTurretPlacer, one item for each of its three kinds. */
public class ItemTurretPlacer extends Item {
    private final Supplier<? extends EntityType<? extends EntityPlacedConstruct>> type;

    public ItemTurretPlacer(Supplier<? extends EntityType<? extends EntityPlacedConstruct>> type, Properties properties) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        Direction side = context.getClickedFace();
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        BlockPos pos = level.getBlockState(clicked).canBeReplaced() ? clicked : clicked.relative(side);
        if (player == null || side == Direction.DOWN || !player.mayUseItemAt(pos, side, stack)
                || !level.getBlockState(pos).canBeReplaced() || !level.getBlockState(pos.above()).canBeReplaced()
                || !level.getEntities(null, new AABB(pos).expandTowards(0.0, 1.0, 0.0)).isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            EntityPlacedConstruct construct = this.type.get().create(server, EntitySpawnReason.SPAWN_ITEM_USE);
            if (construct == null) {
                return InteractionResult.FAIL;
            }
            level.removeBlock(pos, false);
            level.removeBlock(pos.above(), false);
            construct.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
            construct.setOwner(player);
            construct.setValidSpawn();
            if (construct instanceof EntityArcaneBore bore) {
                bore.setFacing(player.getDirection());
            }
            level.addFreshEntity(construct);
            level.playSound(null, pos, SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 0.75F, 0.8F);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }
}
