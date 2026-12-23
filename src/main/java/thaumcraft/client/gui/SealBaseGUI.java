package thaumcraft.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.seals.ISealConfigFilter;
import thaumcraft.api.golems.seals.ISealConfigToggles;
import thaumcraft.api.golems.seals.ISealConfigToggles.SealToggle;
import thaumcraft.api.golems.seals.ISealGui;
import thaumcraft.common.container.SealBaseContainer;
import thaumcraft.common.golems.seals.SealEntity;

/** Port of 1.12.2 SealBaseGUI. sic: the world behind it stays bright and the items show no tooltips. */
public class SealBaseGUI extends AbstractContainerScreen<SealBaseContainer> {
    private static final Identifier TEX = GuiUtil.texture("gui/gui_base");
    private static final int TITLE = 0xFFBBAAFF;
    private static final int CAPTION = 0xFFDDDDDD;
    private static final int MIDDLE_X = 88;
    private static final int MIDDLE_Y = 72;
    private static final int RADIUS = 86;

    private final SealEntity seal;
    private final List<Button> buttons = new ArrayList<>();
    /** The middle of the round part. */
    private int cx;
    private int cy;

    /** @param id what the menu gets told, or less than 0 for what is only to be pointed at */
    private record Button(int id, int x, int y, int width, int height, Painter painter) {
        private boolean isOver(double mouseX, double mouseY) {
            return GuiUtil.inside(this.x, this.y, this.width, this.height, mouseX, mouseY);
        }
    }

    private interface Painter {
        void paint(GuiGraphicsExtractor g, int x, int y, boolean hovered);
    }

    public SealBaseGUI(SealBaseContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 232);
        this.seal = menu.seal;
    }

    @Override
    protected void init() {
        super.init();
        this.cx = this.leftPos + MIDDLE_X;
        this.cy = this.topPos + MIDDLE_Y;
        this.setupCategories();
    }

    // ------------------------------------------------------------------ buttons

    private void setupCategories() {
        this.buttons.clear();
        int[] categories = this.menu.categories;
        float slice = 60.0F / categories.length;
        float start = -180.0F + (categories.length - 1) * slice / 2.0F; // sic: with the slice from before it is limited
        slice = Mth.clamp(slice, 12.0F, 24.0F);
        for (int i = 0; i <= categories.length; i++) {
            float angle = (start - i * slice) * Mth.DEG_TO_RAD;
            int x = this.cx + (int) (Mth.cos(angle) * RADIUS) - 8;
            int y = this.cy + (int) (Mth.sin(angle) * RADIUS) - 8;
            if (i == categories.length) {
                this.add(SealBaseContainer.REDSTONE_ON, x, y, 16, this::redstone);
            } else if (categories.length > 1) {
                int category = categories[i];
                this.add(i, x, y, 16, (g, bx, by, hovered) -> this.category(g, bx, by, hovered, category));
            }
        }
        switch (this.menu.category) {
            case ISealGui.CAT_PRIORITY -> {
                this.addPlusMinus(SealBaseContainer.PRIORITY, this.cx - 19, this.cx + 9, this.cy - 17);
                this.addPlusMinus(SealBaseContainer.COLOR, this.cx + 6, this.cx + 29, this.cy + 4);
                this.add(SealBaseContainer.LOCK, this.cx - 32, this.cy, 16, (g, x, y, hovered) ->
                        this.icon(g, x, y, this.seal.isLocked() ? 32 : 48, hovered, this.seal.isLocked() ? "golem.prop.lock" : "golem.prop.unlock"));
            }
            case ISealGui.CAT_FILTER -> {
                if (this.seal.getSeal() instanceof ISealConfigFilter filter) {
                    this.add(SealBaseContainer.BLACKLIST, this.cx - 8, this.cy + (filter.getFilterSize() - 1) / 3 * 12 + 11, 16, (g, x, y, hovered) ->
                            this.icon(g, x, y, filter.isBlacklist() ? 0 : 16, hovered, filter.isBlacklist() ? "button.bl" : "button.wl"));
                }
            }
            case ISealGui.CAT_AREA -> {
                this.addPlusMinus(SealBaseContainer.AREA_Y, this.cx - 19, this.cx + 9, this.cy - 25);
                this.addPlusMinus(SealBaseContainer.AREA_X, this.cx - 19, this.cx + 9, this.cy);
                this.addPlusMinus(SealBaseContainer.AREA_Z, this.cx - 19, this.cx + 9, this.cy + 25);
            }
            case ISealGui.CAT_TOGGLES -> {
                if (this.seal.getSeal() instanceof ISealConfigToggles config) {
                    this.addToggles(config.getToggles());
                }
            }
            case ISealGui.CAT_TAGS -> {
                this.addTraits(this.seal.getSeal().getRequiredTags(), this.cy - 16);
                this.addTraits(this.seal.getSeal().getForbiddenTags(), this.cy + 16);
            }
            default -> {}
        }
    }

    private void add(int id, int x, int y, int size, Painter painter) {
        this.buttons.add(new Button(id, x, y, size, size, painter));
    }

    private void addPlusMinus(int id, int minusX, int plusX, int y) {
        this.add(id, minusX, y, 10, (g, bx, by, hovered) -> GuiUtil.rect(g, TEX, bx, by, 0, 0, 10, 10, gray(hovered ? 1.0F : 0.9F)));
        this.add(id + 1, plusX, y, 10, (g, bx, by, hovered) -> GuiUtil.rect(g, TEX, bx, by, 10, 0, 10, 10, gray(hovered ? 1.0F : 0.9F)));
    }

    private void addToggles(SealToggle[] toggles) {
        int step = toggles.length < 4 ? 8 : toggles.length < 6 ? 7 : toggles.length < 9 ? 6 : 5;
        int width = 12;
        for (SealToggle toggle : toggles) {
            width = Math.max(width, (12 + Math.min(100, this.font.width(I18n.get(toggle.name)))) / 2);
        }
        for (int i = 0; i < toggles.length; i++) {
            SealToggle toggle = toggles[i];
            this.add(SealBaseContainer.TOGGLE_ON + i, this.cx - width, this.cy - 5 - (toggles.length - 1) * step + i * step * 2, 8, (g, x, y, hovered) -> {
                GuiUtil.rect(g, TEX, x - 2, y - 2, 2, 18, 12, 12);
                if (toggle.value) {
                    GuiUtil.rect(g, TEX, x - 2, y - 2, 18, 18, 12, 12);
                }
                g.text(this.font, I18n.get(toggle.name), x + 12, y, GuiUtil.WHITE);
            });
        }
    }

    private void addTraits(List<EnumGolemTrait> traits, int y) {
        for (int i = 0; i < traits.size(); i++) {
            EnumGolemTrait trait = traits.get(i);
            this.add(-1, this.cx + i * 18 - (traits.size() - 1) * 9 - 8, y, 16, (g, bx, by, hovered) ->
                    GuiUtil.full(g, trait.icon, bx, by, 16, gray(hovered ? 1.0F : 0.9F)));
        }
    }

    private void category(GuiGraphicsExtractor g, int x, int y, boolean hovered, int category) {
        GuiUtil.rect(g, TEX, x, y, category * 16, 120, 16, 16, gray(this.menu.category == category ? 1.0F : hovered ? 0.9F : 0.7F));
        if (hovered) {
            this.textLeftOf(g, "button.category." + category, x - 2, y + 4);
        }
    }

    private void redstone(GuiGraphicsExtractor g, int x, int y, boolean hovered) {
        boolean sensitive = this.seal.isRedstoneSensitive();
        GuiUtil.rect(g, TEX, x, y, sensitive ? 64 : 80, 136, 16, 16, gray(hovered ? 1.0F : 0.9F));
        if (hovered) {
            this.textLeftOf(g, sensitive ? "golem.prop.redon" : "golem.prop.redoff", x - 2, y + 4);
        }
    }

    private void icon(GuiGraphicsExtractor g, int x, int y, int u, boolean hovered, String key) {
        GuiUtil.rect(g, TEX, x, y, u, 136, 16, 16, gray(hovered ? 1.0F : 0.9F));
        if (hovered) {
            this.centered(g, I18n.get(key), 8 + x, y + 17, GuiUtil.WHITE);
        }
    }

    private static int gray(float shade) {
        return ARGB.colorFromFloat(shade, shade, shade, shade);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (Button button : this.buttons) {
                if (button.id >= 0 && button.isOver(event.x(), event.y())) {
                    GuiUtil.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25F, 1.0F);
                    this.press(button.id);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** The server hears what the setting should be, not that it should change. */
    private void press(int id) {
        int button = id;
        if (id == SealBaseContainer.LOCK && this.menu.isOwner(this.minecraft.player) && this.seal.isLocked()) {
            button = SealBaseContainer.UNLOCK;
        } else if (id == SealBaseContainer.REDSTONE_ON && this.menu.isOwner(this.minecraft.player) && this.seal.isRedstoneSensitive()) {
            button = SealBaseContainer.REDSTONE_OFF;
        } else if (id == SealBaseContainer.BLACKLIST && this.seal.getSeal() instanceof ISealConfigFilter filter && filter.isBlacklist()) {
            button = SealBaseContainer.WHITELIST;
        } else if (id >= SealBaseContainer.TOGGLE_ON && id < SealBaseContainer.TOGGLE_OFF && this.seal.getSeal() instanceof ISealConfigToggles config
                && config.getToggles()[id - SealBaseContainer.TOGGLE_ON].value) {
            button = id - SealBaseContainer.TOGGLE_ON + SealBaseContainer.TOGGLE_OFF;
        }
        if (this.menu.clickMenuButton(this.minecraft.player, button)) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
            if (button < this.menu.categories.length) {
                this.setupCategories();
            }
        }
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        GuiUtil.rect(g, TEX, this.cx - 80, this.cy - 80, 96, 0, 160, 160);
        GuiUtil.rect(g, TEX, this.leftPos, this.topPos + 143, 0, 167, 176, 89);
        this.centered(g, I18n.get("button.category." + this.menu.category), this.cx, this.cy - 64, GuiUtil.WHITE);
        switch (this.menu.category) {
            case ISealGui.CAT_PRIORITY -> this.priority(g, mouseX, mouseY);
            case ISealGui.CAT_FILTER -> {
                if (this.seal.getSeal() instanceof ISealConfigFilter filter) {
                    int last = filter.getFilterSize() - 1;
                    for (int i = 0; i <= last; i++) {
                        GuiUtil.rect(g, TEX, this.cx + i % 3 * 24 - last % 3 * 12 - 16, this.cy + i / 3 * 24 - last / 3 * 12 - 16, 0, 56, 32, 32);
                    }
                }
            }
            case ISealGui.CAT_AREA -> {
                BlockPos area = this.seal.getArea();
                this.area(g, "button.caption.y", area.getY(), this.cy - 24);
                this.area(g, "button.caption.x", area.getX(), this.cy);
                this.area(g, "button.caption.z", area.getZ(), this.cy + 24);
            }
            case ISealGui.CAT_TAGS -> {
                this.centered(g, I18n.get("button.caption.required"), this.cx, this.cy - 26, CAPTION);
                this.centered(g, I18n.get("button.caption.forbidden"), this.cx, this.cy + 6, CAPTION);
            }
            default -> {}
        }
        for (Button button : this.buttons) {
            button.painter.paint(g, button.x, button.y, button.isOver(mouseX, mouseY));
        }
    }

    private void priority(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        DyeColor color = this.seal.getColor() > 0 ? DyeColor.byId(this.seal.getColor() - 1) : null;
        GuiUtil.rect(g, TEX, this.cx + 17, this.cy + 3, 2, 18, 12, 12);
        if (color != null) {
            GuiUtil.rect(g, TEX, this.cx + 20, this.cy + 6, 74, 31, 6, 6, ARGB.opaque(color.getTextureDiffuseColor()));
        }
        if (mouseX >= this.cx + 5 && mouseX <= this.cx + 41 && mouseY >= this.cy + 3 && mouseY <= this.cy + 15) {
            String text = color == null ? I18n.get("golem.prop.colorall") : I18n.get("golem.prop.color", I18n.get("color.minecraft." + color.getName()));
            this.centered(g, text, this.cx + 23, this.cy + 17, GuiUtil.WHITE);
        }
        this.centered(g, I18n.get("golem.prop.priority"), this.cx, this.cy - 28, TITLE);
        this.centered(g, "" + this.seal.getPriority(), this.cx, this.cy - 16, GuiUtil.WHITE);
        if (this.menu.isOwner(this.minecraft.player)) {
            this.centered(g, I18n.get("golem.prop.owner"), this.cx, this.cy + 32, TITLE);
        }
    }

    private void area(GuiGraphicsExtractor g, String caption, int size, int y) {
        this.centered(g, I18n.get(caption), this.cx, y - 9, CAPTION);
        this.centered(g, "" + size, this.cx, y, GuiUtil.WHITE);
    }

    private void centered(GuiGraphicsExtractor g, String text, int x, int y, int color) {
        g.centeredText(this.font, text, x, y, color);
    }

    private void textLeftOf(GuiGraphicsExtractor g, String key, int x, int y) {
        String text = I18n.get(key);
        g.text(this.font, text, x - this.font.width(text), y, GuiUtil.WHITE);
    }

    /** How many of each the filter means. */
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractRenderState(g, mouseX, mouseY, a);
        if (this.menu.category == ISealGui.CAT_FILTER && this.seal.getSeal() instanceof ISealConfigFilter filter && !filter.isBlacklist()) {
            g.nextStratum();
            for (int i = 0; i < filter.getFilterSize(); i++) {
                Slot slot = this.menu.slots.get(i);
                if (slot.hasItem()) {
                    int size = filter.getFilterSlotSize(i);
                    String text = size == 0 ? ChatFormatting.GOLD + "*" : "" + size;
                    g.text(this.font, text, this.leftPos + slot.x + 17 - this.font.width(text), this.topPos + slot.y + 9, GuiUtil.WHITE);
                }
            }
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (this.menu.category == ISealGui.CAT_TAGS) {
            this.traitTooltip(g, this.seal.getSeal().getRequiredTags(), this.cy - 16, mouseX, mouseY);
            this.traitTooltip(g, this.seal.getSeal().getForbiddenTags(), this.cy + 16, mouseX, mouseY);
        }
    }

    private void traitTooltip(GuiGraphicsExtractor g, List<EnumGolemTrait> traits, int y, int mouseX, int mouseY) {
        for (int i = 0; i < traits.size(); i++) {
            if (GuiUtil.inside(this.cx + i * 18 - (traits.size() - 1) * 9 - 8, y, 16, 16, mouseX, mouseY)) {
                EnumGolemTrait trait = traits.get(i);
                g.setComponentTooltipForNextFrame(this.font, List.of(trait.getLocalizedName(),
                        trait.getLocalizedDescription().copy().withStyle(ChatFormatting.ITALIC, ChatFormatting.BLUE)), mouseX, mouseY);
            }
        }
    }

    /** 1.12 showed no titles. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {}
}
