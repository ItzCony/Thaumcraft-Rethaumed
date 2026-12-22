package thaumcraft.common.entities;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.init.ModEntities;

/** Port of 1.12.2 EntitySpecialItem: a dropped item that hovers and that no explosion destroys. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public class EntitySpecialItem extends ItemEntity {
    public EntitySpecialItem(EntityType<? extends EntitySpecialItem> type, Level level) {
        super(type, level);
    }

    public EntitySpecialItem(Level level, double x, double y, double z, ItemStack stack) {
        this(ModEntities.SPECIAL_ITEM.get(), level);
        this.setPos(x, y, z);
        this.setItem(stack);
        this.setYRot(this.random.nextFloat() * 360.0F);
        this.setDeltaMovement(this.random.nextFloat() * 0.2F - 0.1F, 0.2F, this.random.nextFloat() * 0.2F - 0.1F);
    }

    @Override
    public void tick() {
        if (this.tickCount > 1) {
            double up = this.getDeltaMovement().y;
            // what it gains here is what gravity takes away again
            this.setDeltaMovement(this.getDeltaMovement().x, (up > 0.0 ? up * 0.9F : up) + 0.04F, this.getDeltaMovement().z);
            super.tick();
        }
    }

    @SubscribeEvent
    static void onHurt(EntityInvulnerabilityCheckEvent event) {
        if (event.getEntity() instanceof EntitySpecialItem && event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            event.setInvulnerable(true);
        }
    }
}
