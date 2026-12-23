package thaumcraft.common.lib.events;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.entities.IEldritchMob;
import thaumcraft.common.blocks.misc.BlockFluidDeath;
import thaumcraft.common.entities.monster.cult.EntityCultist;
import thaumcraft.common.items.armor.ItemFortressArmor;
import thaumcraft.common.items.consumables.ItemBathSalts;
import thaumcraft.common.lib.network.fx.ShieldPayload;
import thaumcraft.init.ModBlocks;
import thaumcraft.init.ModItems;

/** Port of 1.12.2 EntityEvents, the parts for the fluids, the masks and runic shields. TODO(champions): their shields. */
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
        // 1.12 also played runicshieldcharge for the eldritch, but its sounds.json spells that wrong, so nobody ever heard it
        LivingEntity shielded = event.getEntity();
        if (shielded instanceof IEldritchMob && shielded.getAbsorptionAmount() > 0.0F || shielded instanceof Player player && (int) player.getAbsorptionAmount() > 0 && PlayerEvents.hasRunicShield(player)) {
            Entity source = event.getSource().getEntity();
            int target = event.getSource().is(DamageTypes.FALL) ? ShieldPayload.FROM_BELOW
                    : event.getSource().is(DamageTypes.FALLING_BLOCK) ? ShieldPayload.FROM_ABOVE
                    : source != null ? source.getId() : ShieldPayload.ALL_AROUND;
            PacketDistributor.sendToPlayersNear((ServerLevel) shielded.level(), null, shielded.getX(), shielded.getY(), shielded.getZ(), 32.0,
                    new ShieldPayload(shielded.getId(), target));
        }
    }

    private EntityEvents() {}
}
