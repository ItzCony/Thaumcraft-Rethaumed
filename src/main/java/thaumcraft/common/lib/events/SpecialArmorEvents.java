package thaumcraft.common.lib.events;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.ArmorHurtEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.common.items.armor.ISpecialArmor;

/** Port of ArmorProperties.applyArmor of Forge 1.12: how {@link ISpecialArmor} protects a player. */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class SpecialArmorEvents {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};

    /** The latest hit to a player in such armor. Hits come one after another on the server thread. */
    private static @Nullable Hit hit;

    private static final class Hit {
        private final Player player;
        private final DamageContainer damage;
        /** A falling anvil wears the helmet down beforehand. */
        private boolean helmetFirst;
        private boolean shared;
        private float left;
        private float armor;
        private float toughness;

        private Hit(Player player, DamageContainer damage) {
            this.player = player;
            this.damage = damage;
            this.helmetFirst = damage.getSource().is(DamageTypeTags.DAMAGES_HELMET) && !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        }

        /** Gives the special armor its shares and leaves the rest to all of the armor. */
        private void share() {
            if (this.shared) {
                return;
            }
            this.shared = true;
            this.armor = this.player.getArmorValue();
            this.toughness = (float) this.player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
            for (EquipmentSlot slot : ARMOR) {
                if (this.player.getItemBySlot(slot).getItem() instanceof ISpecialArmor special) {
                    this.armor += special.getExtraArmor(this.player);
                    this.toughness += special.getExtraToughness(this.player);
                }
            }
            double damage = this.damage.getNewDamage();
            damage -= this.takeShares(damage, true);
            damage -= this.takeShares(damage, false);
            this.left = (float) Math.max(0.0, damage);
        }

        private double takeShares(double damage, boolean first) {
            double taken = 0.0;
            for (EquipmentSlot slot : ARMOR) {
                ItemStack stack = this.player.getItemBySlot(slot);
                if (damage > 0.0 && stack.getItem() instanceof ISpecialArmor special) {
                    ISpecialArmor.Share share = special.getShare(this.damage.getSource());
                    double absorbed = Math.min(damage * share.ratio(), stack.getMaxDamage() + 1 - stack.getDamageValue());
                    if (share.first() == first && absorbed > 0.0) {
                        stack.hurtAndBreak((int) Math.max(1.0, absorbed), this.player, slot);
                        taken += absorbed;
                    }
                }
            }
            return taken;
        }

        private float reduction() {
            this.share();
            DamageSource source = this.damage.getSource();
            return this.damage.getNewDamage() - CombatRules.getDamageAfterAbsorb(this.player, this.left, source, this.armor, this.toughness);
        }
    }

    @SubscribeEvent
    static void onIncoming(LivingIncomingDamageEvent event) {
        hit = null;
        if (event.getEntity() instanceof Player player && !event.getSource().is(DamageTypeTags.BYPASSES_ARMOR) && wearsSpecialArmor(player)) {
            Hit taken = new Hit(player, event.getContainer());
            hit = taken;
            event.addReductionModifier(DamageContainer.Reduction.ARMOR, (_, _) -> taken.reduction());
        }
    }

    /** All of the armor wears down by what the special armor has left, not by the whole hit. */
    @SubscribeEvent
    static void onArmorHurt(ArmorHurtEvent event) {
        Hit taken = hit;
        if (taken == null || taken.player != event.getEntity() || taken.damage.getSource() != event.getDamageSource()) {
            return;
        }
        if (taken.helmetFirst) {
            taken.helmetFirst = false;
            return;
        }
        taken.share();
        float wear = taken.left > 0.0F ? Math.max(1.0F, taken.left / 4.0F) : 0.0F;
        event.getArmorMap().values().forEach(entry -> entry.newDamage = entry.newDamage > 0.0F ? wear : 0.0F);
    }

    private static boolean wearsSpecialArmor(Player player) {
        for (EquipmentSlot slot : ARMOR) {
            if (player.getItemBySlot(slot).getItem() instanceof ISpecialArmor) {
                return true;
            }
        }
        return false;
    }

    /** 1.12 ForgeHooks.getTotalArmorValue without the plain armor points: what the bar shows on top of them. */
    public static int getArmorDisplay(Player player) {
        int display = 0;
        for (EquipmentSlot slot : ARMOR) {
            if (player.getItemBySlot(slot).getItem() instanceof ISpecialArmor special) {
                display += special.getArmorDisplay(player);
            }
        }
        return display;
    }

    private SpecialArmorEvents() {}
}
