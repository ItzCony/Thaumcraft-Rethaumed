package thaumcraft.common.container;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.golems.IGolemProperties;
import thaumcraft.common.golems.GolemProperties;
import thaumcraft.common.tiles.crafting.TileGolemBuilder;
import thaumcraft.init.ModMenus;

/** Port of 1.12.2 ContainerGolemBuilder. Golems are ordered with a {@link thaumcraft.common.lib.network.GolemPressPayload}. */
public class ContainerGolemBuilder extends ContainerSingleSlot<TileGolemBuilder> {
    /** See {@link TileGolemBuilder#checkCraft}. */
    private int found;

    public ContainerGolemBuilder(int containerId, Inventory inventory, RegistryFriendlyByteBuf extra) {
        this(containerId, inventory, (TileGolemBuilder) inventory.player.level().getBlockEntity(extra.readBlockPos()));
    }

    /** The golem that the player looks at, none below 0. */
    private long chosen = -1L;

    public ContainerGolemBuilder(int containerId, Inventory inventory, TileGolemBuilder press) {
        super(ModMenus.GOLEM_BUILDER.get(), containerId, inventory, press, 160, 104, 24, 142);
        this.addData(() -> press.cost, value -> press.cost = value);
        this.addData(() -> press.maxCost, value -> press.maxCost = value);
        this.addData(() -> this.found, value -> this.found = value);
    }

    private void addData(IntSupplier getter, IntConsumer setter) {
        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return getter.getAsInt();
            }

            @Override
            public void set(int value) {
                setter.accept(value);
            }
        });
    }

    @Override
    protected boolean mayPlace(ItemStack stack) {
        return false;
    }

    /** 1.12 looked only when a golem was chosen, not when the chests changed. */
    @Override
    public void broadcastChanges() {
        if (this.chosen >= 0L && this.tile.getLevel().getGameTime() % 10L == 0L) {
            this.found = this.tile.checkCraft(this.chosen);
        }
        super.broadcastChanges();
    }

    /** Whether the blocks around have that component. */
    public boolean isFound(int component) {
        return (this.found >> component & 1) != 0;
    }

    /** 1.12 believed whatever the client asked for; here it has to be a new golem of parts that the player knows. */
    public void order(Player player, long golem, boolean start) {
        IGolemProperties properties = GolemProperties.fromLong(golem);
        properties.setRank(0);
        if (!start) {
            this.chosen = properties.toLong();
            this.found = this.tile.checkCraft(this.chosen);
        } else if (this.tile.cost <= 0 && isKnown(player, properties)) {
            this.tile.startCraft(properties.toLong(), player);
        }
    }

    private static boolean isKnown(Player player, IGolemProperties golem) {
        return List.of(golem.getMaterial().research, golem.getHead().research, golem.getArms().research, golem.getLegs().research,
                golem.getAddon().research).stream().allMatch(research -> isKnown(player, research));
    }

    public static boolean isKnown(Player player, List<String> research) {
        return research.stream().allMatch(key -> ThaumcraftCapabilities.knowsResearchStrict(player, key));
    }
}
