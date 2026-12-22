package thaumcraft.common.items.armor;

import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.items.IRechargable;
import thaumcraft.api.items.RechargeHelper;
import thaumcraft.init.ModDataComponents;

/** Port of 1.12.2 ItemBootsTraveller: faster and higher steps as long as they hold vis. Jumps and falls are in PlayerEvents. */
public class ItemBootsTraveller extends Item implements IRechargable {
    /** 1.12 ThaumcraftMaterials.ARMORMAT_SPECIAL; leather repairs the boots. */
    public static final ArmorMaterial MATERIAL = new ArmorMaterial(25,
            Map.of(ArmorType.BOOTS, 1, ArmorType.LEGGINGS, 2, ArmorType.CHESTPLATE, 3, ArmorType.HELMET, 1), 25,
            SoundEvents.ARMOR_EQUIP_LEATHER, 1.0F, 0.0F, ItemTags.REPAIRS_LEATHER_ARMOR,
            ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "traveller_boots")));
    /** 1.12 jumpMovementFactor. */
    public static final float AIR_SPEED = 0.05F;
    /** Seconds that one vis lasts. */
    private static final int ENERGY = 60;
    private static final Identifier STEP = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "traveller_boots");

    public ItemBootsTraveller(Properties properties) {
        super(properties);
    }

    @Override
    public int getMaxCharge(ItemStack stack, @Nullable LivingEntity user) {
        return 240;
    }

    @Override
    public EnumChargeDisplay showInHud(ItemStack stack, @Nullable LivingEntity user) {
        return EnumChargeDisplay.PERIODIC;
    }

    public static boolean isWorn(Player player) {
        return player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof ItemBootsTraveller;
    }

    public static boolean isCharged(Player player) {
        return isWorn(player) && RechargeHelper.getCharge(player.getItemBySlot(EquipmentSlot.FEET)) > 0;
    }

    /** Whether the boots push the player now: charged, and walking forwards. */
    public static boolean isActive(Player player) {
        boolean forwards = player instanceof ServerPlayer server
                ? server.getLastClientInput().forward() && !server.getLastClientInput().backward() : player.zza > 0.0F;
        return forwards && !player.getAbilities().flying && isCharged(player);
    }

    /** 1.12 onArmorTick and PlayerEvents.handleSpeedMods, on both sides. */
    public static void tick(Player player) {
        AttributeInstance step = player.getAttribute(Attributes.STEP_HEIGHT);
        if (!isWorn(player) || player.isShiftKeyDown()) {
            step.removeModifier(STEP);
        }
        boolean active = isActive(player);
        if (!player.level().isClientSide() && player.tickCount % 20 == 0 && isWorn(player)) {
            burn(player.getItemBySlot(EquipmentSlot.FEET), player);
        }
        if (!active) {
            return;
        }
        if (!player.isShiftKeyDown() && !step.hasModifier(STEP)) {
            // the server needs it too: a 1.12 server let every player step up a whole block
            step.addTransientModifier(new AttributeModifier(STEP, Math.max(0.0, 1.0 - step.getValue()), AttributeModifier.Operation.ADD_VALUE));
        }
        if (player.level().isClientSide()) {
            Vec3 forwards = new Vec3(0.0, 0.0, 1.0);
            if (player.onGround()) {
                player.moveRelative(player.isInWater() ? 0.0125F : 0.05F, forwards);
            } else if (player.isInWater()) {
                player.moveRelative(0.025F, forwards);
            }
        }
    }

    private static void burn(ItemStack stack, Player player) {
        int energy = stack.getOrDefault(ModDataComponents.ENERGY.get(), 0);
        if (energy > 0) {
            energy--;
        } else if (RechargeHelper.consumeCharge(stack, player, 1)) {
            energy = ENERGY;
        }
        stack.set(ModDataComponents.ENERGY.get(), energy);
    }
}
