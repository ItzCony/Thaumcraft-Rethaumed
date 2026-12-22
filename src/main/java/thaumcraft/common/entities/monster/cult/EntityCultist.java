package thaumcraft.common.entities.monster.cult;

import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.entities.monster.boss.EntityCultistLeader;

/** Port of 1.12.2 EntityCultist: what those of the Crimson Cult have in common. */
public abstract class EntityCultist extends Monster {
    protected EntityCultist(EntityType<? extends EntityCultist> type, Level level) {
        super(type, level);
        this.xpReward = 10;
        this.getNavigation().setCanOpenDoors(true);
        this.setDropChance(EquipmentSlot.HEAD, 0.05F);
        this.setDropChance(EquipmentSlot.CHEST, 0.05F);
        this.setDropChance(EquipmentSlot.LEGS, 0.05F);
        this.setDropChance(EquipmentSlot.FEET, 0.05F);
    }

    protected static AttributeSupplier.Builder createCultistAttributes(double health) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 4.0);
    }

    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData groupData) {
        this.populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        this.populateDefaultEquipmentEnchantments(level, level.getRandom(), difficulty);
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    /** 1.12 EnchantmentHelper.addRandomEnchantment on what it holds, without the treasures. */
    public static void enchantHeld(Mob mob, ServerLevelAccessor level, RandomSource random, float chance, int cost) {
        ItemStack held = mob.getMainHandItem();
        if (!held.isEmpty() && random.nextFloat() < chance) {
            mob.setItemSlot(EquipmentSlot.MAINHAND, EnchantmentHelper.enchantItem(random, held, cost, level.registryAccess(),
                    Optional.of(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(EnchantmentTags.NON_TREASURE))));
        }
    }

    public static boolean isOfTheCult(Entity entity) {
        return entity instanceof EntityCultist || entity instanceof EntityCultistLeader;
    }

    @Override
    protected boolean considersEntityAsAlly(Entity other) {
        return isOfTheCult(other);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isOfTheCult(target) && super.canAttack(target);
    }

    @Override
    public void spawnAnim() {
        if (this.level().isClientSide()) {
            spawnParticles(this);
        } else {
            super.spawnAnim();
        }
    }

    public static void spawnParticles(Mob mob) {
        RandomSource random = mob.getRandom();
        for (int i = 0; i < 20; i++) {
            double x = random.nextGaussian() * 0.05;
            double y = random.nextGaussian() * 0.05;
            double z = random.nextGaussian() * 0.05;
            FXDispatcher.INSTANCE.cultistSpawn(
                    mob.getX() + random.nextFloat() * mob.getBbWidth() * 2.0F - mob.getBbWidth() + x * 2.0,
                    mob.getY() + random.nextFloat() * mob.getBbHeight() + y * 2.0,
                    mob.getZ() + random.nextFloat() * mob.getBbWidth() * 2.0F - mob.getBbWidth() + z * 2.0, x, y, z);
        }
    }
}
