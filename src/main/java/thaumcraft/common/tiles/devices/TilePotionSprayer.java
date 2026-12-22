package thaumcraft.common.tiles.devices;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.common.blocks.devices.BlockPotionSprayer;
import thaumcraft.common.container.ContainerPotionSprayer;
import thaumcraft.common.lib.crafting.PotionAspects;
import thaumcraft.common.tiles.TileSingleItem;
import thaumcraft.init.ModBlockEntities;

/** Port of 1.12.2 TilePotionSprayer: copies its potion out of essentia, and sprays a copy with each redstone pulse. */
public class TilePotionSprayer extends TileSingleItem implements IAspectContainer, IEssentiaTransport, MenuProvider {
    public static final int MAX_CHARGES = 8;
    private static final int MAX_ASPECTS = 10;
    private static final int NO_COLOR = 0x333333;
    private static final int VENT_TICKS = 15;
    /** What brews no further potion, or is none. */
    private static final Set<Holder<Potion>> PLAIN = Set.of(Potions.WATER, Potions.AWKWARD, Potions.MUNDANE, Potions.THICK);

    /** Essentia for a copy, and what there is of it. */
    public AspectList recipe = new AspectList();
    public AspectList recipeProgress = new AspectList();
    public int charges;
    public int color = NO_COLOR;
    private int counter;
    /** The signal has been answered. */
    private boolean activated;
    private @Nullable Aspect currentSuction;
    /** Client: ticks that it still steams. */
    private int venting;

    public TilePotionSprayer(BlockPos pos, BlockState state) {
        super(ModBlockEntities.POTION_SPRAYER.get(), pos, state);
    }

    private Direction facing() {
        return this.getBlockState().getValue(BlockPotionSprayer.FACING);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TilePotionSprayer tile) {
        if (tile.venting <= 0) {
            return;
        }
        tile.venting--;
        RandomSource random = level.getRandom();
        Direction facing = tile.facing();
        for (int i = 0; i < tile.venting / 2; i++) {
            FXDispatcher.INSTANCE.drawVentParticles2(
                    pos.getX() + 0.6 - random.nextFloat() * 0.2 + facing.getStepX() / 2.0,
                    pos.getY() + 0.6 - random.nextFloat() * 0.2 + facing.getStepY() / 2.0,
                    pos.getZ() + 0.6 - random.nextFloat() * 0.2 + facing.getStepZ() / 2.0,
                    random.nextGaussian() * 0.06 + facing.getStepX() * 0.25,
                    random.nextGaussian() * 0.06 + facing.getStepY() * 0.25,
                    random.nextGaussian() * 0.06 + facing.getStepZ() * 0.25, tile.color, 4.0F);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TilePotionSprayer tile) {
        if (++tile.counter % 5 == 0) {
            tile.currentSuction = null;
            if (tile.getTheItem().isEmpty() || tile.charges >= MAX_CHARGES) {
                return; // sic: a pulse that ends before the next tick is missed
            }
            tile.brew(level);
        }
        if (state.getValue(BlockPotionSprayer.ENABLED)) {
            tile.activated = false;
        } else {
            if (!tile.activated && tile.charges > 0) {
                tile.spray((ServerLevel) level);
            }
            tile.activated = true;
        }
    }

    private void brew(Level level) {
        for (Aspect aspect : this.recipe.getAspectsSortedByName()) {
            if (this.recipeProgress.getAmount(aspect) < this.recipe.getAmount(aspect)) {
                this.currentSuction = aspect;
                this.fill(level, aspect);
                return;
            }
        }
        this.recipeProgress = new AspectList();
        this.charges++;
        this.sync();
    }

    /** From any side but the front, also those of the block above. */
    private void fill(Level level, Aspect aspect) {
        for (int y = 0; y <= 1; y++) {
            for (Direction side : Direction.values()) {
                Direction back = side.getOpposite();
                IEssentiaTransport source = side == this.facing() ? null : IEssentiaTransport.connectable(level, this.worldPosition.above(y), side);
                if (source != null && source.getEssentiaAmount(back) > 0 && source.getSuctionAmount(back) < this.getSuctionAmount(null)
                        && this.getSuctionAmount(null) >= source.getMinimumSuction()) {
                    int taken = source.takeEssentia(aspect, 1, back);
                    if (taken > 0) {
                        this.addToContainer(aspect, taken);
                        return;
                    }
                }
            }
        }
    }

    private void spray(ServerLevel level) {
        this.charges--;
        PotionContents potion = this.getTheItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(this.worldPosition.relative(this.facing(), 2)).inflate(1.0))) {
            if (target.isAlive() && target.isAffectedByPotions()) {
                for (MobEffectInstance effect : potion.getAllEffects()) {
                    MobEffect type = effect.getEffect().value();
                    if (type.isInstantenous()) {
                        type.applyInstantenousEffect(level, null, null, target, effect.getAmplifier(), 1.0);
                    } else {
                        target.addEffect(new MobEffectInstance(effect.getEffect(), effect.getDuration(), effect.getAmplifier()));
                    }
                }
            }
        }
        level.playSound(null, this.worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.25F,
                2.6F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.8F);
        level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), 0, 0);
        this.sync();
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        this.venting = VENT_TICKS;
        return true;
    }

    // ---------------------------------------------------------------- the potion

    public static boolean isValidPotion(ItemStack stack) {
        return (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION))
                && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).potion().filter(p -> !PLAIN.contains(p)).isPresent();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isValidPotion(stack);
    }

    @Override
    public void setTheItem(ItemStack stack) {
        super.setTheItem(stack);
        this.recalculate();
    }

    @Override
    public ItemStack splitTheItem(int count) {
        ItemStack split = super.splitTheItem(count);
        this.recalculate();
        return split;
    }

    private void recalculate() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        ItemStack stack = this.getTheItem();
        this.color = stack.isEmpty() ? NO_COLOR : stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getColor() & 0xFFFFFF;
        this.recipe = stack.isEmpty() ? new AspectList() : AspectHelper.cullTags(PotionAspects.of(stack), MAX_ASPECTS);
        this.recipeProgress = new AspectList();
        this.charges = 0;
        this.sync();
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ContainerPotionSprayer(containerId, inventory, this);
    }

    // ---------------------------------------------------------------- container

    @Override
    public AspectList getAspects() {
        return this.recipeProgress;
    }

    @Override
    public void setAspects(AspectList aspects) {
        this.recipeProgress = aspects;
    }

    @Override
    public boolean doesContainerAccept(Aspect tag) {
        return true;
    }

    @Override
    public int addToContainer(Aspect tag, int amount) {
        int added = Math.min(this.recipe.getAmount(tag) - this.recipeProgress.getAmount(tag), amount);
        if (added <= 0) {
            return amount;
        }
        this.recipeProgress.add(tag, added);
        this.sync();
        return amount - added;
    }

    @Override
    public boolean takeFromContainer(@Nullable Aspect tag, int amount) {
        return false;
    }

    @Override
    public boolean doesContainerContainAmount(Aspect tag, int amount) {
        return this.recipeProgress.getAmount(tag) >= amount;
    }

    @Override
    public int containerContains(Aspect tag) {
        return this.recipeProgress.getAmount(tag);
    }

    // ---------------------------------------------------------------- transport

    @Override
    public boolean isConnectable(Direction face) {
        return face != this.facing();
    }

    @Override
    public boolean canInputFrom(Direction face) {
        return face != this.facing();
    }

    @Override
    public boolean canOutputTo(Direction face) {
        return false;
    }

    @Override
    public void setSuction(@Nullable Aspect aspect, int amount) {
        this.currentSuction = aspect;
    }

    @Override
    public @Nullable Aspect getSuctionType(@Nullable Direction face) {
        return this.currentSuction;
    }

    @Override
    public int getSuctionAmount(@Nullable Direction face) {
        return this.currentSuction == null ? 0 : 128;
    }

    @Override
    public @Nullable Aspect getEssentiaType(@Nullable Direction face) {
        return null;
    }

    @Override
    public int getEssentiaAmount(@Nullable Direction face) {
        return 0;
    }

    @Override
    public int takeEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        return 0;
    }

    @Override
    public int addEssentia(@Nullable Aspect aspect, int amount, Direction face) {
        return aspect != null && this.canInputFrom(face) ? amount - this.addToContainer(aspect, amount) : 0;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    // ---------------------------------------------------------------- persistence

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("recipe", AspectList.CODEC, this.recipe);
        output.store("progress", AspectList.CODEC, this.recipeProgress);
        output.putInt("charges", this.charges);
        output.putInt("color", this.color);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.recipe = input.read("recipe", AspectList.CODEC).orElseGet(AspectList::new);
        this.recipeProgress = input.read("progress", AspectList.CODEC).orElseGet(AspectList::new);
        this.charges = input.getIntOr("charges", 0);
        this.color = input.getIntOr("color", NO_COLOR);
    }
}
