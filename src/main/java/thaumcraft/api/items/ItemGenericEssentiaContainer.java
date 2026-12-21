package thaumcraft.api.items;

import org.jspecify.annotations.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.init.ModDataComponents;

/**
 * Port of 1.12.2 ItemGenericEssentiaContainer: an item whose aspects live on the stack (data component instead of
 * NBT). One creative stack per aspect; a stack without aspects picks a random one when ticked or crafted.
 */
public class ItemGenericEssentiaContainer extends Item implements IEssentiaContainerItem {
    protected int base;

    public ItemGenericEssentiaContainer(int base, Properties properties) {
        super(properties.stacksTo(64));
        this.base = base;
    }

    public int getBase() {
        return base;
    }

    /** 1.12 getSubItems: one stack per registered aspect. */
    public ItemStack makeStack(Aspect aspect) {
        ItemStack i = new ItemStack(this);
        this.setAspects(i, new AspectList().add(aspect, this.base));
        return i;
    }

    @Override
    public @Nullable AspectList getAspects(ItemStack itemstack) {
        AspectList aspects = itemstack.get(ModDataComponents.ASPECTS.get());
        return aspects != null && aspects.size() > 0 ? aspects.copy() : null;
    }

    @Override
    public void setAspects(ItemStack itemstack, AspectList aspects) {
        itemstack.set(ModDataComponents.ASPECTS.get(), aspects.copy());
    }

    @Override
    public boolean ignoreContainedAspects() {
        return false;
    }

    private void randomizeIfEmpty(ItemStack stack, net.minecraft.util.RandomSource random) {
        if (!stack.has(ModDataComponents.ASPECTS.get())) {
            Aspect[] displayAspects = Aspect.aspects.values().toArray(new Aspect[0]);
            this.setAspects(stack, new AspectList().add(displayAspects[random.nextInt(displayAspects.length)], this.base));
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        randomizeIfEmpty(stack, level.getRandom());
        super.inventoryTick(stack, level, owner, slot);
    }

    @Override
    public void onCraftedBy(ItemStack stack, Player player) {
        if (!player.level().isClientSide()) {
            randomizeIfEmpty(stack, player.getRandom());
        }
        super.onCraftedBy(stack, player);
    }
}
