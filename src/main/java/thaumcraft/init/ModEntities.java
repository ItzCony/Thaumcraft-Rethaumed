package thaumcraft.init;

import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.common.entities.EntityFallingTaint;
import thaumcraft.common.entities.EntityFluxRift;
import thaumcraft.common.entities.EntitySpecialItem;
import thaumcraft.common.entities.monster.EntityThaumicSlime;
import thaumcraft.common.entities.monster.tainted.EntityTaintCrawler;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeed;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeedPrime;
import thaumcraft.common.entities.monster.tainted.EntityTaintSwarm;
import thaumcraft.common.entities.monster.tainted.EntityTaintacle;
import thaumcraft.common.entities.monster.tainted.EntityTaintacleSmall;
import thaumcraft.common.entities.projectile.EntityAlumentum;
import thaumcraft.common.entities.projectile.EntityBottleTaint;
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

    // 1.12 followed most mobs for 64 blocks; here in chunks
    public static final Supplier<EntityType<EntityFallingTaint>> FALLING_TAINT = ENTITY_TYPES.registerEntityType("falling_taint",
            EntityFallingTaint::new, MobCategory.MISC, b -> b.sized(0.98F, 0.98F).noLootTable().clientTrackingRange(4).updateInterval(3));
    public static final Supplier<EntityType<EntityBottleTaint>> BOTTLE_TAINT = ENTITY_TYPES.registerEntityType("bottle_taint",
            EntityBottleTaint::new, MobCategory.MISC, b -> b.sized(0.25F, 0.25F).noLootTable().clientTrackingRange(4).updateInterval(20));
    public static final Supplier<EntityType<EntityThaumicSlime>> THAUM_SLIME = ENTITY_TYPES.registerEntityType("thaum_slime",
            EntityThaumicSlime::new, MobCategory.MONSTER, b -> b.sized(0.51F, 0.51F).eyeHeight(0.31875F).clientTrackingRange(4));
    public static final Supplier<EntityType<EntityTaintCrawler>> TAINT_CRAWLER = ENTITY_TYPES.registerEntityType("taint_crawler",
            EntityTaintCrawler::new, MobCategory.MONSTER, b -> b.sized(0.5F, 0.4F).eyeHeight(0.1F).clientTrackingRange(4));
    public static final Supplier<EntityType<EntityTaintacle>> TAINTACLE = ENTITY_TYPES.registerEntityType("taintacle",
            EntityTaintacle::new, MobCategory.MONSTER, b -> b.sized(0.8F, 3.0F).clientTrackingRange(4));
    public static final Supplier<EntityType<EntityTaintacleSmall>> TAINTACLE_TINY = ENTITY_TYPES.registerEntityType("taintacle_tiny",
            EntityTaintacleSmall::new, MobCategory.MONSTER, b -> b.sized(0.22F, 1.0F).noLootTable().clientTrackingRange(4));
    public static final Supplier<EntityType<EntityTaintSwarm>> TAINT_SWARM = ENTITY_TYPES.registerEntityType("taint_swarm",
            EntityTaintSwarm::new, MobCategory.MONSTER, b -> b.sized(2.0F, 2.0F).clientTrackingRange(4));
    public static final Supplier<EntityType<EntityTaintSeed>> TAINT_SEED = ENTITY_TYPES.registerEntityType("taint_seed",
            EntityTaintSeed::new, MobCategory.MONSTER, b -> b.sized(1.5F, 1.25F).clientTrackingRange(4).updateInterval(20));
    public static final Supplier<EntityType<EntityTaintSeedPrime>> TAINT_SEED_PRIME = ENTITY_TYPES.registerEntityType("taint_seed_prime",
            EntityTaintSeedPrime::new, MobCategory.MONSTER, b -> b.sized(2.0F, 2.0F).clientTrackingRange(4).updateInterval(20));

    public static void createAttributes(EntityAttributeCreationEvent event) {
        event.put(THAUM_SLIME.get(), Monster.createMonsterAttributes().build());
        event.put(TAINT_CRAWLER.get(), EntityTaintCrawler.createAttributes().build());
        event.put(TAINTACLE.get(), EntityTaintacle.createAttributes().build());
        event.put(TAINTACLE_TINY.get(), EntityTaintacleSmall.createAttributes().build());
        event.put(TAINT_SWARM.get(), EntityTaintSwarm.createAttributes().build());
        event.put(TAINT_SEED.get(), EntityTaintSeed.createAttributes().build());
        event.put(TAINT_SEED_PRIME.get(), EntityTaintSeedPrime.createAttributes().build());
    }

    private ModEntities() {}
}
