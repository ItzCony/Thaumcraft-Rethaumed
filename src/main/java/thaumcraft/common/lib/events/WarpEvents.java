package thaumcraft.common.lib.events;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.baubles.BaublesApi;
import thaumcraft.api.capabilities.PlayerWarp;
import thaumcraft.api.capabilities.PlayerWarp.WarpType;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.common.entities.monster.EntityBrainyZombie;
import thaumcraft.common.entities.monster.EntityEldritchGuardian;
import thaumcraft.common.entities.monster.EntityMindSpider;
import thaumcraft.common.entities.monster.cult.EntityCultistPortalLesser;
import thaumcraft.common.items.armor.ItemFortressArmor;
import thaumcraft.common.lib.network.MiscEventPayload;
import thaumcraft.common.lib.potions.Incurable;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.init.ModAttachments;
import thaumcraft.init.ModConfig;
import thaumcraft.init.ModEntities;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModMobEffects;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 WarpEvents, InternalMethodHandler.addWarpToPlayer and the warp parts of PlayerEvents.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class WarpEvents {
    private static final int INTERVAL = 2000;

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount == 0) {
            return;
        }
        if (player.tickCount % INTERVAL == 0 && !ModConfig.WUSS_MODE.get() && !player.hasEffect(ModMobEffects.WARP_WARD)) {
            checkWarpEvent(player);
        }
        if (player.tickCount % 20 == 0 && player.hasEffect(ModMobEffects.DEATH_GAZE)) {
            checkDeathGaze(player);
        }
    }

    public static void addWarp(ServerPlayer player, WarpType type, int amount) {
        PlayerWarp old = ThaumcraftCapabilities.getWarp(player);
        PlayerWarp warp = old.add(type, amount);
        if (amount == 0 || warp.equals(old) && amount < 0) {
            return;
        }
        if (amount > 0) {
            warp = warp.withCounter(warp.total());
        }
        player.setData(ModAttachments.WARP, warp);

        // 1.12 kept quiet about permanent warp but for the whispers
        if (type == WarpType.NORMAL) {
            player.sendOverlayMessage(Component.translatable(amount < 0 ? "tc.removewarpsticky" : "tc.addwarpsticky"));
        } else if (type == WarpType.TEMPORARY && amount > 0) {
            player.sendOverlayMessage(Component.translatable("tc.addwarptemp"));
        }
        if (type != WarpType.TEMPORARY && amount > 0) {
            onlyHears(player, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ModSounds.WHISPERS.get()), SoundSource.PLAYERS, player.position(), 0.5F, 1.0F);
            if (ThaumcraftCapabilities.knowsResearchStrict(player, "FIRSTSTEPS")
                    && ResearchManager.completeResearch(player, "WARP")) {
                ResearchManager.purpleMessage(player, "research.WARP.warn");
            }
        }
    }

    /** Now and then the warp of a player shows. The more there is, the worse it gets. */
    public static void checkWarpEvent(ServerPlayer player) {
        addWarp(player, WarpType.TEMPORARY, -1);
        PlayerWarp stored = ThaumcraftCapabilities.getWarp(player);
        RandomSource rand = player.level().getRandom();
        int gear = getWarpFromGear(player);
        int warp = stored.total() + gear;
        int counter = stored.counter();
        int roll = rand.nextInt(100);
        if (counter <= 0 || warp <= 0 || roll > Math.sqrt(counter)) {
            return;
        }
        warp = Math.min(100, (warp + warp + counter) / 3);
        counter = (int) (counter - Math.max(5.0, Math.sqrt(counter) * 2.0 - gear * 2));
        player.setData(ModAttachments.WARP, stored.withCounter(counter));

        PacketDistributor.sendToPlayer(player, new MiscEventPayload(MiscEventPayload.HEARTBEAT));
        int eff = rand.nextInt(warp) + gear;
        if (ItemFortressArmor.wearsMask(player, ItemFortressArmor.GRINNING_DEVIL)) {
            eff -= 2 + rand.nextInt(4);
        }
        event(player, eff, warp);

        int actual = stored.actual();
        if (actual > 10 && !knows(player, "BATHSALTS") && !knows(player, "!BATHSALTS")) {
            message(player, 8);
            ResearchManager.completeResearch(player, "!BATHSALTS");
        }
        if (actual > 25 && !knows(player, "ELDRITCHMINOR")) {
            ResearchManager.completeResearch(player, "ELDRITCHMINOR");
        }
        if (actual > 50 && !knows(player, "ELDRITCHMAJOR")) {
            ResearchManager.completeResearch(player, "ELDRITCHMAJOR");
        }
    }

    public static int getWarpFromGear(Player player) {
        int warp = PlayerEvents.getFinalWarp(player.getMainHandItem(), player);
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (slot.isArmor()) {
                warp += PlayerEvents.getFinalWarp(player.getItemBySlot(slot), player);
            }
        }
        for (ItemStack stack : BaublesApi.getBaubles(player).getItems()) {
            warp += PlayerEvents.getFinalWarp(stack, player);
        }
        return warp;
    }

    private static boolean knows(ServerPlayer player, String key) {
        return ThaumcraftCapabilities.getKnowledge(player).isResearchKnown(key);
    }

    /**
     * @param eff  which event, up to 100
     * @param warp how long or how bad it is
     */
    public static void event(ServerPlayer player, int eff, int warp) {
        ServerLevel level = player.level();
        RandomSource rand = level.getRandom();
        int amplifier = Math.min(3, warp / 15);
        if (eff <= 0) {
            return;
        }
        if (eff <= 4) {
            if (!ModConfig.NO_STRESS.get()) {
                onlyHears(player, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.CREEPER_PRIMED), SoundSource.AMBIENT, player.position(), 1.0F, 0.5F);
            }
        } else if (eff <= 8) {
            if (!ModConfig.NO_STRESS.get()) {
                onlyHears(player, SoundEvents.GENERIC_EXPLODE, SoundSource.AMBIENT, player.position().add(spread(rand) * 10.0F, spread(rand) * 10.0F, spread(rand) * 10.0F),
                        4.0F, (1.0F + spread(rand) * 0.2F) * 0.7F);
            }
        } else if (eff <= 12) {
            message(player, 11);
        } else if (eff <= 16) {
            Incurable.add(player, new MobEffectInstance(ModMobEffects.VIS_EXHAUST, 5000, amplifier, true, true));
            message(player, 1);
        } else if (eff <= 20) {
            Incurable.add(player, new MobEffectInstance(ModMobEffects.THAUMARHIA, Math.min(32000, 10 * warp), 0, true, true));
            message(player, 15);
        } else if (eff <= 24) {
            Incurable.add(player, new MobEffectInstance(ModMobEffects.UNNATURAL_HUNGER, 5000, amplifier, true, true));
            message(player, 2);
        } else if (eff <= 28) {
            message(player, 12);
        } else if (eff <= 32) {
            spawnMist(player, 1);
        } else if (eff <= 36) {
            player.addEffect(new MobEffectInstance(ModMobEffects.BLURRED_VISION, Math.min(32000, 10 * warp), 0, true, true));
        } else if (eff <= 40) {
            Incurable.add(player, new MobEffectInstance(ModMobEffects.SUN_SCORNED, 5000, amplifier, true, true));
            message(player, 5);
        } else if (eff <= 44) {
            player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 1200, amplifier, true, true));
            message(player, 9);
        } else if (eff <= 48) {
            Incurable.add(player, new MobEffectInstance(ModMobEffects.INFECTIOUS_VIS_EXHAUST, 6000, amplifier));
            message(player, 1);
        } else if (eff <= 52) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, Math.min(40 * warp, 6000), 0, true, true));
            message(player, 10);
        } else if (eff <= 56) {
            Incurable.add(player, new MobEffectInstance(ModMobEffects.DEATH_GAZE, 6000, amplifier, true, true));
            message(player, 4);
        } else if (eff <= 60) {
            suddenlySpiders(player, warp, false);
        } else if (eff <= 64) {
            message(player, 13);
        } else if (eff <= 68) {
            spawnMist(player, warp / 30);
        } else if (eff <= 72) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, Math.min(32000, 5 * warp), 0, true, true));
        } else if (eff == 76) {
            addWarp(player, WarpType.NORMAL, -1);
            message(player, 14);
        } else if (eff <= 80) {
            Incurable.add(player, new MobEffectInstance(ModMobEffects.UNNATURAL_HUNGER, 6000, amplifier, true, true));
            message(player, 2);
        } else if (eff <= 92) {
            if (eff <= 88) {
                spawnPortal(player);
            }
            suddenlySpiders(player, warp, true);
        } else {
            spawnMist(player, warp / 15);
        }
    }

    private static float spread(RandomSource rand) {
        return rand.nextFloat() - rand.nextFloat();
    }

    /** The old texts are purple and slanted. */
    private static void message(ServerPlayer player, int text) {
        player.sendOverlayMessage(Component.literal("§5§o").append(Component.translatable("warp.text." + text)));
    }

    private static void spawnMist(ServerPlayer player, int guardians) {
        PacketDistributor.sendToPlayer(player, new MiscEventPayload(MiscEventPayload.LONG_MIST));
        for (int i = Math.min(8, guardians); i > 0; i--) {
            EntityEldritchGuardian guardian = new EntityEldritchGuardian(ModEntities.ELDRITCH_GUARDIAN.get(), player.level());
            if (placeAround(player, guardian)) {
                guardian.setTarget(player);
                player.level().addFreshEntity(guardian);
            }
        }
        message(player, 6);
    }

    /** @param real whether they bite and everybody sees them */
    private static void suddenlySpiders(ServerPlayer player, int warp, boolean real) {
        ServerLevel level = player.level();
        for (int i = Math.min(50, warp); i > 0; i--) {
            EntityMindSpider spider = new EntityMindSpider(ModEntities.MIND_SPIDER.get(), level);
            if (placeAround(player, spider)) {
                spider.setTarget(player);
                if (!real) {
                    spider.setViewer(player.getScoreboardName());
                    spider.setHarmless(true);
                }
                level.addFreshEntity(spider);
            }
        }
        message(player, 7);
    }

    /** A sound in the head of the player; in 1.12 everybody nearby heard the creeper and the blast but them. */
    private static void onlyHears(ServerPlayer player, Holder<SoundEvent> sound, SoundSource source, Vec3 from, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(sound, source, from.x, from.y, from.z, volume, pitch, player.getRandom().nextLong()));
    }

    private static void spawnPortal(ServerPlayer player) {
        ServerLevel level = player.level();
        EntityCultistPortalLesser portal = new EntityCultistPortalLesser(ModEntities.CULTIST_PORTAL_LESSER.get(), level);
        // it hangs a block above the ground, like those of the world
        if (placeAround(player, portal, new Vec3(0.5, 1.0, 0.5), floor -> level.getBlockState(floor).isSolidRender())) {
            EventHooks.finalizeMobSpawn(portal, level, level.getCurrentDifficultyAt(portal.blockPosition()), EntitySpawnReason.EVENT, null);
            level.addFreshEntity(portal);
            message(player, 16);
        }
    }

    private static boolean placeAround(ServerPlayer player, Entity entity) {
        ServerLevel level = player.level();
        return placeAround(player, entity, Vec3.ZERO, floor -> level.getBlockState(floor).isCollisionShapeFullBlock(level, floor));
    }

    /** Finds a free place on a full block, usually 7 to 24 blocks away. */
    private static boolean placeAround(ServerPlayer player, Entity entity, Vec3 inBlock, Predicate<BlockPos> floor) {
        ServerLevel level = player.level();
        RandomSource rand = level.getRandom();
        for (int tries = 0; tries < 50; tries++) {
            BlockPos pos = player.blockPosition().offset(away(rand), away(rand), away(rand));
            if (floor.test(pos.below())) {
                entity.setPos(Vec3.atLowerCornerOf(pos).add(inBlock));
                if (level.isUnobstructed(entity) && level.noCollision(entity) && !level.containsAnyLiquid(entity.getBoundingBox())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int away(RandomSource rand) {
        return Mth.nextInt(rand, 7, 24) * Mth.nextInt(rand, -1, 1);
    }

    /** Whoever the player looks at withers. */
    private static void checkDeathGaze(ServerPlayer player) {
        MobEffectInstance gaze = player.getEffect(ModMobEffects.DEATH_GAZE);
        int range = Math.min(8 + gaze.getAmplifier() * 3, 24);
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range), e -> e != player)) {
            if (e.isPickable() && e.isAlive() && EntityUtils.isVisibleTo(0.75F, player, e, range) && player.hasLineOfSight(e)
                    && (!(e instanceof Player) || player.level().isPvpAllowed()) && !e.hasEffect(MobEffects.WITHER)) {
                e.setLastHurtByMob(player);
                e.setLastHurtMob(player);
                if (e instanceof PathfinderMob mob) {
                    mob.setTarget(player);
                }
                e.addEffect(new MobEffectInstance(MobEffects.WITHER, 80));
            }
        }
    }

    /** Only rotten things help against the unnatural hunger. */
    @SubscribeEvent
    static void onEaten(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MobEffectInstance hunger = player.getEffect(ModMobEffects.UNNATURAL_HUNGER);
        if (hunger == null) {
            return;
        }
        if (event.getItem().is(Items.ROTTEN_FLESH) || event.getItem().is(ModItems.BRAIN)) {
            int amplifier = hunger.getAmplifier() - 1;
            int duration = hunger.getDuration() - 600;
            player.removeEffect(ModMobEffects.UNNATURAL_HUNGER);
            if (duration > 0 && amplifier >= 0) {
                Incurable.add(player, new MobEffectInstance(ModMobEffects.UNNATURAL_HUNGER, duration, amplifier, true, false));
            }
            player.sendSystemMessage(Component.literal("§2§o").append(Component.translatable("warp.text.hunger.2")));
        } else if (event.getItem().has(DataComponents.FOOD)) {
            player.sendSystemMessage(Component.literal("§4§o").append(Component.translatable("warp.text.hunger.1")));
        }
    }

    /** One zombie in ten had a brain worth keeping. */
    @SubscribeEvent
    static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Zombie zombie && !(zombie instanceof EntityBrainyZombie) && event.isRecentlyHit()) {
            int looting = event.getSource().getEntity() instanceof LivingEntity killer
                    ? EnchantmentHelper.getEnchantmentLevel(zombie.registryAccess().getOrThrow(Enchantments.LOOTING), killer) : 0;
            if (zombie.level().getRandom().nextInt(10) - looting < 1) {
                event.getDrops().add(new ItemEntity(zombie.level(), zombie.getX(), zombie.getEyeY(), zombie.getZ(), new ItemStack(ModItems.BRAIN.get())));
            }
        }
    }

    private WarpEvents() {}
}
