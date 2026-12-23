package thaumcraft.common.lib.events;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.entities.IEldritchMob;
import thaumcraft.api.entities.ITaintedMob;
import thaumcraft.common.blocks.misc.BlockFluidDeath;
import thaumcraft.common.entities.construct.EntityOwnedConstruct;
import thaumcraft.common.entities.monster.boss.EntityThaumcraftBoss;
import thaumcraft.common.entities.monster.cult.EntityCultist;
import thaumcraft.common.entities.monster.mods.ChampionModifier;
import thaumcraft.common.items.armor.ItemFortressArmor;
import thaumcraft.common.items.consumables.ItemBathSalts;
import thaumcraft.common.lib.network.fx.ShieldPayload;
import thaumcraft.common.lib.utils.EntityUtils;
import thaumcraft.common.world.biomes.BiomeHandler;
import thaumcraft.init.ModAttachments;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModConfig;
import thaumcraft.init.ModDataMaps;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModMobEffects;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 EntityEvents, the parts for the fluids, the masks, runic shields and champions. */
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
        dropChampion(event);
        dropRites(event);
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

    /** Those who kill cultists find the book of their rites, most easily before they know about them. */
    private static void dropRites(LivingDropsEvent event) {
        if (event.getEntity() instanceof EntityCultist cultist && event.getSource().getEntity() instanceof Player player
                && !(player instanceof FakePlayer)) {
            int chance = ThaumcraftCapabilities.getKnowledge(player).isResearchKnown("!CrimsonCultist@2") ? 20 : 4;
            if (player.getInventory().getNonEquipmentItems().stream().anyMatch(stack -> stack.is(ModItems.CURIO_RITES))) {
                chance = 50;
            }
            if (cultist.getRandom().nextInt(chance) == 0) {
                event.getDrops().add(new ItemEntity(cultist.level(), cultist.getX(), cultist.getEyeY(), cultist.getZ(),
                        new ItemStack(ModItems.CURIO_RITES.get())));
            }
        }
    }

    /** The masks of the fortress helmet. In 1.12 they knew the damage before the armor had its say. */
    @SubscribeEvent
    static void onHurt(LivingDamageEvent.Pre event) {
        DamageContainer hit = event.getContainer();
        float damage = hit.getNewDamage() + hit.getReduction(DamageContainer.Reduction.ARMOR)
                + hit.getReduction(DamageContainer.Reduction.ENCHANTMENTS) + hit.getReduction(DamageContainer.Reduction.MOB_EFFECTS);
        RandomSource random = event.getEntity().getRandom();
        if (event.getSource().getEntity() instanceof Player leecher && ItemFortressArmor.wearsMask(leecher, ItemFortressArmor.SIPPING_FIEND)
                && random.nextFloat() < damage / 12.0F) {
            leecher.heal(1.0F);
        }
        if (event.getEntity() instanceof Player player && event.getSource().getEntity() instanceof LivingEntity attacker
                && ItemFortressArmor.wearsMask(player, ItemFortressArmor.ANGRY_GHOST) && random.nextFloat() < damage / 10.0F) {
            attacker.addEffect(new MobEffectInstance(MobEffects.WITHER, 80));
        }
        LivingEntity hurt = event.getEntity();
        if (hurt instanceof PathfinderMob mob && mob.getHealth() < 2.0F && !mob.isInvertedHealAndHarm() && !(mob instanceof ITaintedMob)
                && mob.hasEffect(ModMobEffects.FLUX_TAINT) && !(mob instanceof EntityOwnedConstruct) && random.nextBoolean()) {
            EntityUtils.makeTainted(mob);
            return;
        }
        Entity source = event.getSource().getEntity();
        ChampionModifier modifier = hurt instanceof Monster ? ChampionModifier.of(hurt) : null;
        if (hurt.getAbsorptionAmount() > 0.0F && (hurt instanceof IEldritchMob || modifier == ChampionModifier.WARDED)
                || hurt instanceof Player player && (int) player.getAbsorptionAmount() > 0 && PlayerEvents.hasRunicShield(player)) {
            int target = event.getSource().is(DamageTypes.FALL) ? ShieldPayload.FROM_BELOW
                    : event.getSource().is(DamageTypes.FALLING_BLOCK) ? ShieldPayload.FROM_ABOVE
                    : source != null ? source.getId() : ShieldPayload.ALL_AROUND;
            PacketDistributor.sendToPlayersNear((ServerLevel) hurt.level(), null, hurt.getX(), hurt.getY(), hurt.getZ(), 32.0,
                    new ShieldPayload(hurt.getId(), target));
            if (hurt instanceof Monster) { // silent in 1.12, its sounds.json spelled it wrong
                hurt.playSound(ModSounds.RUNIC_SHIELD_CHARGE.get(), 0.66F, 1.1F + random.nextFloat() * 0.1F);
            }
        } else if (modifier != null && source instanceof LivingEntity attacker) {
            modifier.onHurt((ServerLevel) hurt.level(), hurt, attacker, event.getSource());
        }
        // 1.12 looked at the attacker only when a monster was hurt, so the players never felt any of this
        if (damage > 0.0F && source instanceof Monster boss && ChampionModifier.of(boss) != null) {
            ChampionModifier.of(boss).onAttack(boss, hurt, damage);
        }
    }

    /** Before the armor has its say. */
    @SubscribeEvent
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Monster mob && ChampionModifier.of(mob) == ChampionModifier.ARMORED
                && event.getSource().getEntity() instanceof LivingEntity && !event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)
                && !(mob instanceof IEldritchMob && mob.getAbsorptionAmount() > 0.0F)) {
            event.setAmount(event.getAmount() * ChampionModifier.ARMOR);
        }
    }

    // ------------------------------------------------------------------------------------------------ champions

    @SubscribeEvent
    static void onTick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof PathfinderMob mob && !mob.level().isClientSide()) {
            ChampionModifier modifier = ChampionModifier.of(mob);
            if (modifier != null) {
                modifier.tick(mob);
            }
        }
    }

    /** Some animals ask their brain whom to attack, but the goals of {@link EntityUtils#resetAI} tell only the body. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof PathfinderMob mob && !(mob instanceof Monster) && ChampionModifier.of(mob) == ChampionModifier.TAINTED) {
            mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, Optional.ofNullable(event.getNewAboutToBeSetTarget()));
        }
    }

    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof PathfinderMob mob)) {
            return;
        }
        if (ChampionModifier.of(mob) == ChampionModifier.TAINTED) {
            EntityUtils.resetAI(mob);
        } else if (mob instanceof Monster monster && ChampionModifier.number(mob) == ChampionModifier.UNDECIDED) {
            Integer likelier = BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(mob.getType()).getData(ModDataMaps.CHAMPIONS);
            if (likelier != null && isChampion(level, monster, likelier, level.getRandom().nextInt(100))) {
                EntityUtils.makeChampion(monster, false);
            } else {
                mob.setData(ModAttachments.CHAMPION, ChampionModifier.NONE);
            }
        }
    }

    /** @param roll from 0 to 99, the lower the better */
    public static boolean isChampion(ServerLevel level, Monster mob, int likelier, int roll) {
        boolean allowed = ModConfig.ALLOW_CHAMPION_MOBS.get();
        if (level.getDifficulty() == Difficulty.EASY || !allowed) {
            roll += 2;
        }
        if (level.getDifficulty() == Difficulty.HARD && allowed) {
            roll -= 2;
        }
        if (BiomeHandler.isOuterLands(level)) {
            roll -= 3;
        }
        Holder<Biome> biome = level.getBiome(mob.blockPosition());
        if (biome.is(Tags.Biomes.IS_SPOOKY) || biome.is(BiomeTags.IS_NETHER) || biome.is(BiomeTags.IS_END)) {
            roll -= allowed ? 2 : 1;
        }
        if (allowed || mob instanceof EntityThaumcraftBoss) {
            roll -= Math.max(0, likelier - 1);
        }
        return roll <= 0 && mob.getAttributeBaseValue(Attributes.MAX_HEALTH) >= 10.0;
    }

    /** Some more experience and a loot bag. */
    private static void dropChampion(LivingDropsEvent event) {
        if (!event.isRecentlyHit() || event.getSource().getEntity() instanceof FakePlayer || !(event.getEntity() instanceof Monster mob)
                || mob instanceof EntityThaumcraftBoss) {
            return;
        }
        ChampionModifier modifier = ChampionModifier.of(mob);
        if (modifier == null || modifier == ChampionModifier.TAINTED) {
            return;
        }
        ServerLevel level = (ServerLevel) mob.level();
        ExperienceOrb.award(level, mob.position(), 5 + mob.getRandom().nextInt(3));
        int looting = event.getSource().getEntity() instanceof LivingEntity killer
                ? EnchantmentHelper.getEnchantmentLevel(level.registryAccess().getOrThrow(Enchantments.LOOTING), killer) : 0;
        Item bag = switch ((mob.getRandom().nextInt(9) + looting) / 5) {
            case 0 -> ModItems.LOOT_BAG_COMMON.get();
            case 1 -> ModItems.LOOT_BAG_UNCOMMON.get();
            default -> ModItems.LOOT_BAG_RARE.get();
        };
        event.getDrops().add(new ItemEntity(level, mob.getX(), mob.getEyeY(), mob.getZ(), new ItemStack(bag)));
    }

    private EntityEvents() {}
}
