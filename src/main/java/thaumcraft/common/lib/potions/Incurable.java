package thaumcraft.common.lib.potions;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ClearAllStatusEffectsConsumeEffect;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.init.ModAttachments;

/** Effects that milk does not wash off (1.12 emptied PotionEffect.getCurativeItems, which is gone). */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class Incurable {
    private Incurable() {}

    public static void add(LivingEntity entity, MobEffectInstance effect) {
        if (entity.addEffect(effect)) {
            Set<Holder<MobEffect>> all = new HashSet<>(entity.getData(ModAttachments.INCURABLE));
            all.add(effect.getEffect());
            entity.setData(ModAttachments.INCURABLE, Set.copyOf(all));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    static void onRemoved(MobEffectEvent.Remove event) {
        LivingEntity entity = event.getEntity();
        if (entity.hasData(ModAttachments.INCURABLE) && entity.getData(ModAttachments.INCURABLE).contains(event.getEffect())) {
            if (drinksMilk(entity)) {
                event.setCanceled(true);
            } else {
                forget(entity, event.getEffect());
            }
        }
    }

    @SubscribeEvent
    static void onExpired(MobEffectEvent.Expired event) {
        if (event.getEntity().hasData(ModAttachments.INCURABLE)) {
            forget(event.getEntity(), event.getEffectInstance().getEffect());
        }
    }

    private static void forget(LivingEntity entity, Holder<MobEffect> effect) {
        Set<Holder<MobEffect>> left = new HashSet<>(entity.getData(ModAttachments.INCURABLE));
        left.remove(effect);
        if (left.isEmpty()) {
            entity.removeData(ModAttachments.INCURABLE);
        } else {
            entity.setData(ModAttachments.INCURABLE, Set.copyOf(left));
        }
    }

    /** The effects are cleared while the item is still in use. */
    private static boolean drinksMilk(LivingEntity entity) {
        Consumable consumable = entity.isUsingItem() ? entity.getUseItem().get(DataComponents.CONSUMABLE) : null;
        return consumable != null && consumable.onConsumeEffects().contains(ClearAllStatusEffectsConsumeEffect.INSTANCE);
    }
}
