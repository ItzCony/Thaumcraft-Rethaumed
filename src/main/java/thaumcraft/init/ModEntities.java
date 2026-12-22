package thaumcraft.init;

import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.common.entities.EntityFluxRift;
import thaumcraft.common.entities.EntitySpecialItem;
import thaumcraft.common.entities.projectile.EntityAlumentum;
import thaumcraft.common.entities.projectile.EntityCausalityCollapser;

/** Port of 1.12.2 ConfigEntities. */
public final class ModEntities {
    public static final DeferredRegister.Entities ENTITY_TYPES = DeferredRegister.createEntities(Thaumcraft.MODID);

    public static final Supplier<EntityType<EntityAlumentum>> ALUMENTUM = ENTITY_TYPES.registerEntityType("alumentum",
            EntityAlumentum::new, MobCategory.MISC, b -> b.sized(0.25F, 0.25F).noLootTable().clientTrackingRange(4).updateInterval(20));

    public static final Supplier<EntityType<EntitySpecialItem>> SPECIAL_ITEM = ENTITY_TYPES.registerEntityType("special_item",
            EntitySpecialItem::new, MobCategory.MISC, b -> b.sized(0.25F, 0.25F).noLootTable().clientTrackingRange(4).updateInterval(20));

    public static final Supplier<EntityType<EntityCausalityCollapser>> CAUSALITY_COLLAPSER = ENTITY_TYPES.registerEntityType("causality_collapser",
            EntityCausalityCollapser::new, MobCategory.MISC, b -> b.sized(0.25F, 0.25F).noLootTable().clientTrackingRange(4).updateInterval(20));
    public static final Supplier<EntityType<EntityFluxRift>> FLUX_RIFT = ENTITY_TYPES.registerEntityType("flux_rift",
            EntityFluxRift::new, MobCategory.MISC, b -> b.sized(2.0F, 2.0F).noLootTable().fireImmune().clientTrackingRange(4).updateInterval(20));

    private ModEntities() {}
}
