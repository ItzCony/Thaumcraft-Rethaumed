package thaumcraft.client.gui;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;
import thaumcraft.client.gui.plugins.GuiImageButton;
import thaumcraft.client.gui.plugins.GuiSliderTC;
import thaumcraft.common.container.ContainerLogistics;
import thaumcraft.common.lib.network.LogisticsRequestPayload;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 GuiLogistics: choose what the golems should bring, and how much of it. */
public class GuiLogistics extends AbstractContainerScreen<ContainerLogistics> {
    private static final Identifier TEX = GuiUtil.texture("gui/gui_logistics");
    private static final Identifier BASE = GuiUtil.texture("gui/gui_base");
    private static final int NOTHING = -1;

    private EditBox search;
    private GuiSliderTC scrollBar;
    private GuiSliderTC countBar;
    /** What is there only while something is selected. */
    private List<GuiImageButton> orderButtons = List.of();
    /** The offers that {@link #found} was made of. */
    private @Nullable Map<ItemResource, Integer> known;
    private List<ItemStack> found = List.of();
    private int firstRow;
    private int selected = NOTHING;
    private ItemResource selectedItem = ItemResource.EMPTY;
    private int amount = 1;

    public GuiLogistics(ContainerLogistics menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 215, 215);
    }

    @Override
    protected void init() {
        super.init();
        String wanted = this.search == null ? "" : this.search.getValue();
        this.button(195, 16, 67, 0, () -> this.scrollTo(this.firstRow - 1));
        this.button(195, 180, 67, 10, () -> this.scrollTo(this.firstRow + 1));
        this.scrollBar = this.addRenderableWidget(new GuiSliderTC(this.leftPos + 196, this.topPos + 28, 8, 149, 0.0F, 0.0F, 0.0F, true,
                value -> this.show(Math.round(value))));
        this.countBar = this.addRenderableWidget(new GuiSliderTC(this.leftPos + 24, this.topPos + 196, 32, 8, 1.0F, 1.0F, 1.0F, false,
                value -> this.amount = Math.round(value)));
        this.orderButtons = List.of(
                this.button(13, 195, 0, 0, () -> this.setAmount(this.amount - 1)),
                this.button(57, 195, 10, 0, () -> this.setAmount(this.amount + 1)),
                this.addRenderableWidget(new GuiImageButton(this.leftPos + 116, this.topPos + 200, 40, 13, Component.translatable("tc.logistics.request"),
                        BASE, 37, 82, 40, 13, 0xFFFFFF, () -> ClientPacketDistributor.sendToServer(new LogisticsRequestPayload(this.selectedItem, this.amount)))));
        this.search = this.addRenderableWidget(new EditBox(this.font, this.leftPos + 142, this.topPos + 195, 57, 11, CommonComponents.EMPTY));
        this.search.setMaxLength(10);
        this.search.setHint(Component.translatable("tc.logistics.search").withColor(0x222222));
        this.search.setValue(wanted);
        this.search.setResponder(text -> this.find());
        this.find();
    }

    private GuiImageButton button(int x, int y, int u, int v, Runnable action) {
        return this.addRenderableWidget(new GuiImageButton(this.leftPos + x + 5, this.topPos + y + 5, 10, 10, CommonComponents.EMPTY, BASE, u, v, 10, 10,
                0xFFFFFF, action));
    }

    private static String name(ItemStack stack) {
        return stack.getHoverName().getString().toLowerCase(Locale.ROOT);
    }

    private void find() {
        this.known = this.menu.getOffers();
        String wanted = this.search.getValue().toLowerCase(Locale.ROOT);
        this.found = this.known.entrySet().stream().map(offer -> offer.getKey().toStack(offer.getValue()))
                .filter(stack -> name(stack).contains(wanted))
                // those of one name in an order that stays
                .sorted(Comparator.comparing(GuiLogistics::name).thenComparing(stack -> stack.getItem().toString())
                        .thenComparing(ItemStack::hashItemAndComponents))
                .toList();
        this.scrollBar.setMax(this.lastRow());
        this.scrollTo(this.firstRow);
    }

    private int lastRow() {
        return Math.max(0, Mth.positiveCeilDiv(this.found.size(), ContainerLogistics.COLUMNS) - ContainerLogistics.ROWS);
    }

    private void scrollTo(int row) {
        this.show(row);
        this.scrollBar.setValue(this.firstRow);
    }

    private void show(int row) {
        this.firstRow = Mth.clamp(row, 0, this.lastRow());
        int place = NOTHING;
        for (Slot slot : this.menu.slots) {
            int i = this.firstRow * ContainerLogistics.COLUMNS + slot.index;
            slot.set(i < this.found.size() ? this.found.get(i) : ItemStack.EMPTY);
            if (slot.hasItem() && this.selectedItem.matches(slot.getItem())) {
                place = slot.index;
            }
        }
        this.select(place);
    }

    private void select(int place) {
        this.selected = place;
        boolean any = place != NOTHING;
        this.selectedItem = any ? ItemResource.of(this.menu.getSlot(place).getItem()) : ItemResource.EMPTY;
        this.orderButtons.forEach(button -> button.visible = any);
        this.countBar.visible = any;
        if (any) {
            this.countBar.setMax(this.menu.getSlot(place).getItem().getCount());
            this.setAmount(this.amount);
        }
    }

    private void setAmount(int wanted) {
        this.amount = Mth.clamp(wanted, 1, this.menu.getSlot(this.selected).getItem().getCount());
        this.countBar.setValue(this.amount);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.known != this.menu.getOffers()) {
            this.find();
        }
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int button, ContainerInput input) {
        if (slot != null && slot.hasItem()) {
            GuiUtil.play(ModSounds.CLACK.get(), 0.66F, 1.0F);
            if (slot.index != this.selected) {
                this.amount = 1;
                this.select(slot.index);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (scrollY != 0.0) {
            this.scrollTo(this.firstRow - (int) Math.signum(scrollY));
        }
        return true;
    }

    /** What is typed into the search must not close the screen. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!event.isEscape() && (this.search.keyPressed(event) || this.search.canConsumeInput())) {
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        GuiUtil.rect(graphics, TEX, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        if (this.selected != NOTHING) {
            GuiUtil.rect(graphics, TEX, this.leftPos + 17 + this.selected % ContainerLogistics.COLUMNS * 19,
                    this.topPos + 17 + this.selected / ContainerLogistics.COLUMNS * 19, 222, 46, 20, 20);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (this.selected != NOTHING) {
            String text = Integer.toString(this.amount);
            graphics.text(this.font, text, 83 - this.font.width(text) / 2, 196, 0xFF333333, false);
        }
    }
}
