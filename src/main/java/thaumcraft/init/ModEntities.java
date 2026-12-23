package thaumcraft.init;

import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import thaumcraft.Thaumcraft;
import thaumcraft.common.entities.EntityFallingTaint;
import thaumcraft.common.entities.EntityFluxRift;
import thaumcraft.common.entities.EntityFollowingItem;
import thaumcraft.common.entities.EntitySpecialItem;
import thaumcraft.common.entities.construct.EntityArcaneBore;
import thaumcraft.common.entities.construct.EntityTurretCrossbow;
import thaumcraft.common.entities.construct.EntityTurretCrossbowAdvanced;
import thaumcraft.common.entities.monster.EntityBrainyZombie;
import thaumcraft.common.entities.monster.EntityEldritchCrab;
import thaumcraft.common.entities.monster.EntityEldritchGuardian;
import thaumcraft.common.entities.monster.EntityFireBat;
import thaumcraft.common.entities.monster.EntityGiantBrainyZombie;
import thaumcraft.common.entities.monster.EntityInhabitedZombie;
import thaumcraft.common.entities.monster.EntityMindSpider;
import thaumcraft.common.entities.monster.EntityPech;
import thaumcraft.common.entities.monster.EntitySpellBat;
import thaumcraft.common.entities.monster.EntityThaumicSlime;
import thaumcraft.common.entities.monster.EntityWisp;
import thaumcraft.common.entities.monster.boss.EntityCultistLeader;
import thaumcraft.common.entities.monster.boss.EntityCultistPortalGreater;
import thaumcraft.common.entities.monster.boss.EntityEldritchGolem;
import thaumcraft.common.entities.monster.boss.EntityEldritchWarden;
import thaumcraft.common.entities.monster.boss.EntityTaintacleGiant;
import thaumcraft.common.entities.monster.cult.EntityCultistCleric;
import thaumcraft.common.entities.monster.cult.EntityCultistKnight;
import thaumcraft.common.entities.monster.cult.EntityCultistPortalLesser;
import thaumcraft.common.entities.monster.tainted.EntityTaintCrawler;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeed;
import thaumcraft.common.entities.monster.tainted.EntityTaintSeedPrime;
import thaumcraft.common.entities.monster.tainted.EntityTaintSwarm;
import thaumcraft.common.entities.monster.tainted.EntityTaintacle;
import thaumcraft.common.entities.monster.tainted.EntityTaintacleSmall;
import thaumcraft.common.entities.projectile.EntityAlumentum;
import thaumcraft.common.entities.projectile.EntityBottleTaint;
import thaumcraft.common.entities.projectile.EntityCausalityCollapser;
import thaumcraft.common.entities.projectile.EntityEldritchOrb;
import thaumcraft.common.entities.projectile.EntityFocusCloud;
import thaumcraft.common.entities.projectile.EntityFocusMine;
import thaumcraft.common.entities.projectile.EntityFocusProjectile;
import thaumcraft.common.entities.projectile.EntityGolemDart;
import thaumcraft.common.entities.projectile.EntityGolemOrb;
import thaumcraft.common.entities.projectile.EntityGrapple;
import thaumcraft.common.golems.EntityThaumcraftGolem;

/** Port of 1.12.2 ConfigEntities. */
public final class ModEntities {
    public static final DeferredRegister.Entities ENTITY_TYPES = DeferredRegister.createEntities(Thaumcraft.MODID);

    public static final Supplier<EntityType<EntityFocusProjectile>> FOCUS_PROJECTILE = ENTITY_TYPES.registerEntityType("focus_projectile",
            EntityFocusProjectile::new, MobCategory.MISC, b -> b.sized(0.15F, 0.15F).noLootTable().clientTrackingRange(4).updateInterval(20));
    public static final Supplier<EntityType<EntityFocusCloud>> FOCUS_CLOUD = ENTITY_TYPES.registerEntityType("focus_cloud",
            EntityFocusCloud::new, MobCategory.MISC, b -> b.sized(1.0F, 0.5F).noLootTable().clientTrackingRange(4).updateInterval(20));
    public static final Supplier<EntityType<EntityFocusMine>> FOCUS_MINE = ENTITY_TYPES.registerEntityType("focus_mine",
            EntityFocusMine::new, MobCategory.MISC, b -> b.sized(0.15F, 0.15F).noLootTable().clientTrackingRange(4).updateInterval(20));
    public static final Supplier<EntityType<EntityAlumentum>> ALUMENTUM = ENTITY_TYPES.registerEntityType("alumentum",
            EntityAlumentum::new, MobCategory.MISC, b -> b.sized(0.25F, 0.25F).noLootTable().clientTrackingRange(4).updateInterval(20));

    public static final Supplier<EntityType<EntitySpecialItem>> SPECIAL_ITEM = ENTITY_TYPES.registerEntityType("special_item",
            EntitySpecialItem::new, MobCategory.MISC, b -> b.sized(0.25F, 0.25F).noLootTable().clientTrackingRange(4).updateInterval(20));

    public static final Supplier<EntityType<EntityFollowingItem>> FOLLOWING_ITEM = ENTITY_TYPES.registerEntityType("following_item",
            EntityFollowingItem::new, MobCategory.MISC, b -> b.sized(0.25F, 0.25F).noLootTable().clientTrackingRange(4).updateInterval(20));

    public static final Supplier<EntityType<EntityCausalityCollapser>> CAUSALITY_COLLAPSER = ENTITY_TYPES.registerEntityType("causality_collapser",
            EntityCausalityCollapser::new, MobCategory.MISC, b -> b.sized(0.25F, 0.25F).noLootTable().clientTrackingRange(4).updateInterval(20));
    public static final Supplier<EntityType<EntityFluxRift>> FLUX_RIFT = ENTITY_TYPES.registerEntityType("flux_rift",
            EntityFluxRift::new, MobCategory.MISC, b -> b.sized(2.0F, 2.0F).noLootTable().fireImmune().clientTrackingRange(4).updateInterval(20));

    // 1.12 followed most mobs for 64 blocks; here in chunks
    public static final Supplier<EntityType<EntityFallingTaint>> FALLING_TAINT = ENTITY_TYPES.registerEntityType("falling_taint",
            EntityFallingTaint::new, MobCategory.MISC, b -> b.sized(0.98F, 0.98F).noLootTable().clientTrackingRange(4).updateInterval(3));
    public static final Supplier<EntityType<EntityBottleTaint>> BOTTLE_TAINT = ENTITY_TYPES.registerEntityType("bottle_taint",
            EntityBottleTaint::new, MobCategory.MISC, b -> b.sized(0.25F, 0.25F).noLootTable().clientTrackingRange(4).updateInterval(20));
    public static final Supplier<EntityType<EntityBrainyZombie>> BRAINY_ZOMBIE = ENTITY_TYPES.registerEntityType("brainy_zombie",
            EntityBrainyZombie::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.95F).eyeHeight(1.74F).passengerAttachments(2.0125F).ridingOffset(-0.7F).clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityGiantBrainyZombie>> GIANT_BRAINY_ZOMBIE = ENTITY_TYPES.registerEntityType("giant_brainy_zombie",
            EntityGiantBrainyZombie::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.95F).eyeHeight(1.74F).passengerAttachments(2.0125F).ridingOffset(-0.7F).clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityWisp>> WISP = ENTITY_TYPES.registerEntityType("wisp",
            EntityWisp::new, MobCategory.MONSTER, b -> b.sized(0.9F, 0.9F).noLootTable().clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityFireBat>> FIREBAT = ENTITY_TYPES.registerEntityType("firebat",
            EntityFireBat::new, MobCategory.MONSTER, b -> b.sized(0.5F, 0.9F).fireImmune().clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntitySpellBat>> SPELL_BAT = ENTITY_TYPES.registerEntityType("spellbat",
            EntitySpellBat::new, MobCategory.MONSTER, b -> b.sized(0.5F, 0.9F).noLootTable().clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityPech>> PECH = ENTITY_TYPES.registerEntityType("pech",
            EntityPech::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.8F).eyeHeight(1.188F).clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityMindSpider>> MIND_SPIDER = ENTITY_TYPES.registerEntityType("mind_spider",
            EntityMindSpider::new, MobCategory.MONSTER, b -> b.sized(0.7F, 0.5F).eyeHeight(0.45F).noLootTable().clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityThaumicSlime>> THAUM_SLIME = ENTITY_TYPES.registerEntityType("thaum_slime",
            EntityThaumicSlime::new, MobCategory.MONSTER, b -> b.sized(0.51F, 0.51F).eyeHeight(0.31875F).clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityTaintCrawler>> TAINT_CRAWLER = ENTITY_TYPES.registerEntityType("taint_crawler",
            EntityTaintCrawler::new, MobCategory.MONSTER, b -> b.sized(0.5F, 0.4F).eyeHeight(0.1F).clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityTaintacle>> TAINTACLE = ENTITY_TYPES.registerEntityType("taintacle",
            EntityTaintacle::new, MobCategory.MONSTER, b -> b.sized(0.8F, 3.0F).clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityTaintacleSmall>> TAINTACLE_TINY = ENTITY_TYPES.registerEntityType("taintacle_tiny",
            EntityTaintacleSmall::new, MobCategory.MONSTER, b -> b.sized(0.22F, 1.0F).noLootTable().clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityTaintSwarm>> TAINT_SWARM = ENTITY_TYPES.registerEntityType("taint_swarm",
            EntityTaintSwarm::new, MobCategory.MONSTER, b -> b.sized(2.0F, 2.0F).clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityTaintSeed>> TAINT_SEED = ENTITY_TYPES.registerEntityType("taint_seed",
            EntityTaintSeed::new, MobCategory.MONSTER, b -> b.sized(1.5F, 1.25F).clientTrackingRange(4).notInPeaceful().updateInterval(20));
    public static final Supplier<EntityType<EntityTaintSeedPrime>> TAINT_SEED_PRIME = ENTITY_TYPES.registerEntityType("taint_seed_prime",
            EntityTaintSeedPrime::new, MobCategory.MONSTER, b -> b.sized(2.0F, 2.0F).clientTrackingRange(4).notInPeaceful().updateInterval(20));

    public static final Supplier<EntityType<EntityCultistPortalGreater>> CULTIST_PORTAL_GREATER = ENTITY_TYPES.registerEntityType("cultist_portal_greater",
            EntityCultistPortalGreater::new, MobCategory.MONSTER, b -> b.sized(1.5F, 3.0F).noLootTable().fireImmune().clientTrackingRange(4).updateInterval(20).notInPeaceful());
    public static final Supplier<EntityType<EntityCultistPortalLesser>> CULTIST_PORTAL_LESSER = ENTITY_TYPES.registerEntityType("cultist_portal_lesser",
            EntityCultistPortalLesser::new, MobCategory.MONSTER, b -> b.sized(1.5F, 3.0F).noLootTable().fireImmune().clientTrackingRange(4).updateInterval(20).notInPeaceful());
    public static final Supplier<EntityType<EntityCultistLeader>> CULTIST_LEADER = ENTITY_TYPES.registerEntityType("cultist_leader",
            EntityCultistLeader::new, MobCategory.MONSTER, b -> b.sized(0.75F, 2.25F).noLootTable().clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityCultistKnight>> CULTIST_KNIGHT = ENTITY_TYPES.registerEntityType("cultist_knight",
            EntityCultistKnight::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.8F).clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityCultistCleric>> CULTIST_CLERIC = ENTITY_TYPES.registerEntityType("cultist_cleric",
            EntityCultistCleric::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.8F).clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityEldritchWarden>> ELDRITCH_WARDEN = ENTITY_TYPES.registerEntityType("eldritch_warden",
            EntityEldritchWarden::new, MobCategory.MONSTER, b -> b.sized(1.5F, 3.5F).eyeHeight(3.1F).noLootTable().clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityEldritchGolem>> ELDRITCH_GOLEM = ENTITY_TYPES.registerEntityType("eldritch_golem",
            EntityEldritchGolem::new, MobCategory.MONSTER, b -> b.sized(1.75F, 3.5F).eyeHeight(3.0F).noLootTable().fireImmune().clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityTaintacleGiant>> TAINTACLE_GIANT = ENTITY_TYPES.registerEntityType("taintacle_giant",
            EntityTaintacleGiant::new, MobCategory.MONSTER, b -> b.sized(1.1F, 6.0F).noLootTable().clientTrackingRange(6).notInPeaceful());
    public static final Supplier<EntityType<EntityEldritchGuardian>> ELDRITCH_GUARDIAN = ENTITY_TYPES.registerEntityType("eldritch_guardian",
            EntityEldritchGuardian::new, MobCategory.MONSTER, b -> b.sized(0.8F, 2.25F).eyeHeight(2.1F).noLootTable().clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityEldritchCrab>> ELDRITCH_CRAB = ENTITY_TYPES.registerEntityType("eldritch_crab",
            EntityEldritchCrab::new, MobCategory.MONSTER, b -> b.sized(0.8F, 0.6F).clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityInhabitedZombie>> INHABITED_ZOMBIE = ENTITY_TYPES.registerEntityType("inhabited_zombie",
            EntityInhabitedZombie::new, MobCategory.MONSTER, b -> b.sized(0.6F, 1.95F).eyeHeight(1.74F).passengerAttachments(2.0125F).ridingOffset(-0.7F)
                    .noLootTable().clientTrackingRange(4).notInPeaceful());
    public static final Supplier<EntityType<EntityEldritchOrb>> ELDRITCH_ORB = ENTITY_TYPES.registerEntityType("eldritch_orb",
            EntityEldritchOrb::new, MobCategory.MISC, b -> b.sized(0.25F, 0.25F).noLootTable().clientTrackingRange(4).updateInterval(20));
    public static final Supplier<EntityType<EntityGolemOrb>> GOLEM_ORB = ENTITY_TYPES.registerEntityType("golem_orb",
            EntityGolemOrb::new, MobCategory.MISC, b -> b.sized(0.25F, 0.25F).noLootTable().clientTrackingRange(4).updateInterval(3));

    public static final Supplier<EntityType<EntityGrapple>> GRAPPLE = ENTITY_TYPES.registerEntityType("grapple",
            EntityGrapple::new, MobCategory.MISC, b -> b.sized(0.1F, 0.1F).noLootTable().clientTrackingRange(4).updateInterval(20));
    public static final Supplier<EntityType<EntityThaumcraftGolem>> GOLEM = ENTITY_TYPES.registerEntityType("golem",
            EntityThaumcraftGolem::new, MobCategory.MISC, b -> b.sized(0.4F, 0.9F).eyeHeight(0.7F).noLootTable().clientTrackingRange(4).updateInterval(3));
    public static final Supplier<EntityType<EntityTurretCrossbow>> TURRET_BASIC = ENTITY_TYPES.registerEntityType("turret_basic",
            EntityTurretCrossbow::new, MobCategory.MISC, b -> b.sized(0.95F, 1.25F).eyeHeight(1.25F * 0.66F).clientTrackingRange(4).updateInterval(3));
    public static final Supplier<EntityType<EntityTurretCrossbowAdvanced>> TURRET_ADVANCED = ENTITY_TYPES.registerEntityType("turret_advanced",
            EntityTurretCrossbowAdvanced::new, MobCategory.MISC, b -> b.sized(0.95F, 1.5F).eyeHeight(1.0F).clientTrackingRange(4).updateInterval(3));
    public static final Supplier<EntityType<EntityArcaneBore>> ARCANE_BORE = ENTITY_TYPES.registerEntityType("arcane_bore",
            EntityArcaneBore::new, MobCategory.MISC, b -> b.sized(0.9F, 0.9F).eyeHeight(0.8125F).clientTrackingRange(4).updateInterval(3));
    public static final Supplier<EntityType<EntityGolemDart>> GOLEM_DART = ENTITY_TYPES.registerEntityType("golem_dart",
            EntityGolemDart::new, MobCategory.MISC, b -> b.sized(0.2F, 0.2F).noLootTable().clientTrackingRange(4).updateInterval(20)
                    .setShouldReceiveVelocityUpdates(false));

    public static void createAttributes(EntityAttributeCreationEvent event) {
        event.put(BRAINY_ZOMBIE.get(), EntityBrainyZombie.createAttributes().build());
        event.put(GIANT_BRAINY_ZOMBIE.get(), EntityGiantBrainyZombie.createAttributes().build());
        event.put(WISP.get(), EntityWisp.createAttributes().build());
        event.put(FIREBAT.get(), EntityFireBat.createAttributes().build());
        event.put(SPELL_BAT.get(), EntitySpellBat.createAttributes().build());
        event.put(PECH.get(), EntityPech.createAttributes().build());
        event.put(MIND_SPIDER.get(), EntityMindSpider.createAttributes().build());
        event.put(THAUM_SLIME.get(), Monster.createMonsterAttributes().build());
        event.put(TAINT_CRAWLER.get(), EntityTaintCrawler.createAttributes().build());
        event.put(TAINTACLE.get(), EntityTaintacle.createAttributes().build());
        event.put(TAINTACLE_TINY.get(), EntityTaintacleSmall.createAttributes().build());
        event.put(TAINT_SWARM.get(), EntityTaintSwarm.createAttributes().build());
        event.put(TAINT_SEED.get(), EntityTaintSeed.createAttributes().build());
        event.put(TAINT_SEED_PRIME.get(), EntityTaintSeedPrime.createAttributes().build());
        event.put(CULTIST_PORTAL_GREATER.get(), EntityCultistPortalGreater.createAttributes().build());
        event.put(CULTIST_PORTAL_LESSER.get(), EntityCultistPortalLesser.createAttributes().build());
        event.put(CULTIST_LEADER.get(), EntityCultistLeader.createAttributes().build());
        event.put(CULTIST_KNIGHT.get(), EntityCultistKnight.createAttributes().build());
        event.put(CULTIST_CLERIC.get(), EntityCultistCleric.createAttributes().build());
        event.put(ELDRITCH_WARDEN.get(), EntityEldritchWarden.createAttributes().build());
        event.put(ELDRITCH_GOLEM.get(), EntityEldritchGolem.createAttributes().build());
        event.put(TAINTACLE_GIANT.get(), EntityTaintacleGiant.createAttributes().build());
        event.put(GOLEM.get(), EntityThaumcraftGolem.createAttributes().build());
        event.put(TURRET_BASIC.get(), EntityTurretCrossbow.createAttributes(30.0).build());
        event.put(TURRET_ADVANCED.get(), EntityTurretCrossbow.createAttributes(40.0).build());
        event.put(ARCANE_BORE.get(), EntityArcaneBore.createAttributes().build());
        event.put(ELDRITCH_GUARDIAN.get(), EntityEldritchGuardian.createAttributes().build());
        event.put(ELDRITCH_CRAB.get(), EntityEldritchCrab.createAttributes().build());
        event.put(INHABITED_ZOMBIE.get(), EntityInhabitedZombie.createAttributes().build());
    }

    /** What else they ask for is in their checkSpawnRules. Where they live is in the biome modifiers. */
    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        onGround(event, BRAINY_ZOMBIE.get(), Monster::checkMonsterSpawnRules);
        onGround(event, GIANT_BRAINY_ZOMBIE.get(), Monster::checkMonsterSpawnRules);
        onGround(event, PECH.get(), Monster::checkMonsterSpawnRules);
        onGround(event, ELDRITCH_GUARDIAN.get(), Monster::checkAnyLightMonsterSpawnRules);
        onGround(event, INHABITED_ZOMBIE.get(), Monster::checkMonsterSpawnRules);
        onGround(event, WISP.get(), Mob::checkMobSpawnRules);
        onGround(event, FIREBAT.get(), Mob::checkMobSpawnRules);
    }

    private static <T extends Mob> void onGround(RegisterSpawnPlacementsEvent event, EntityType<T> type, SpawnPlacements.SpawnPredicate<T> rules) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private ModEntities() {}
}
