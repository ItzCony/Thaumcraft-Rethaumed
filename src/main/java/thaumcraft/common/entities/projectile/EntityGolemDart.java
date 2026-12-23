package thaumcraft.common.entities.projectile;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import thaumcraft.init.ModEntities;

/** Port of 1.12.2 EntityGolemDart: a small arrow. TODO(golems): the dart launcher shoots it. */
public class EntityGolemDart extends AbstractArrow {
    public EntityGolemDart(EntityType<? extends EntityGolemDart> type, Level level) {
        super(type, level);
    }

    public EntityGolemDart(Level level, LivingEntity owner) {
        super(ModEntities.GOLEM_DART.get(), owner, level, new ItemStack(Items.ARROW), null);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Items.ARROW);
    }
}
