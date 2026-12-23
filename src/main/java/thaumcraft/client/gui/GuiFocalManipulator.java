package thaumcraft.client.gui;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.casters.FocusEffect;
import thaumcraft.api.casters.FocusEngine;
import thaumcraft.api.casters.FocusModSplit;
import thaumcraft.api.casters.FocusNode;
import thaumcraft.api.casters.IFocusElement;
import thaumcraft.api.casters.NodeSetting;
import thaumcraft.client.gui.plugins.GuiFocusSettingSpinnerButton;
import thaumcraft.client.gui.plugins.GuiImageButton;
import thaumcraft.client.gui.plugins.GuiSliderTC;
import thaumcraft.common.container.ContainerFocalManipulator;
import thaumcraft.common.items.casters.ItemFocus;
import thaumcraft.common.lib.network.FocusNamePayload;
import thaumcraft.common.lib.network.FocusNodesPayload;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.tiles.crafting.FocusElementNode;
import thaumcraft.common.tiles.crafting.FocusTree;
import thaumcraft.common.tiles.crafting.TileFocalManipulator;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 GuiFocalManipulator: the plan of a focus, the elements to put into it and what it all takes. */
public class GuiFocalManipulator extends AbstractContainerScreen<ContainerFocalManipulator> {
    private static final Identifier TEX = GuiUtil.texture("gui/gui_wandtable");
    private static final Identifier BACK = GuiUtil.texture("gui/gui_wandtable2");
    private static final Identifier SIDE = GuiUtil.texture("gui/gui_wandtable3");
    private static final Identifier BASE = GuiUtil.texture("gui/gui_base");
    private static final Identifier COMPLEXITY = GuiUtil.texture("gui/complex");
    private static final Identifier LEVELS = GuiUtil.texture("gui/costxp");
    private static final Identifier VIS = GuiUtil.texture("gui/costvis");
    /** Elements shown at once. */
    private static final int SHOWN = 6;
    private static final int CRYSTALS_IN_ROW = 5;
    private static final int GOLD = 0xFFFFAA00;
    private static final int AQUA = 0xFF55FFFF;
    private static final int GREEN = 0xFF99FF99;
    private static final int RED = 0xFFF67278;
    private static final int YELLOW = 0xFFFFC237;

    private final TileFocalManipulator table;
    private final FocusTree tree;
    /** Those that change with the plan. */
    private final List<AbstractWidget> parts = new ArrayList<>();
    private GuiImageButton confirm;
    private EditBox nameField;
    private @Nullable GuiSliderTC scrollParts;
    private @Nullable GuiSliderTC scrollSide;
    private @Nullable GuiSliderTC scrollBottom;
    private double scrollX;
    private double scrollY;
    private List<String> shown = List.of();
    private int firstShown;
    private int selected = -1;
    private int hovered = -1;
    private FocusTree.Cost cost = new FocusTree.Cost(0, new AspectList(), true);
    private int maxComplexity;
    private boolean valid;

    public GuiFocalManipulator(ContainerFocalManipulator menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 231, 231);
        this.table = menu.table;
        this.tree = menu.table.tree;
    }

    @Override
    protected void init() {
        super.init();
        this.parts.clear();
        this.confirm = this.addRenderableWidget(new GuiImageButton(this.leftPos + 242, this.topPos + 18, 24, 16, CommonComponents.EMPTY,
                BASE, 232, 240, 24, 16, 0xFFFFFF,
                () -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, ContainerFocalManipulator.BUTTON_CRAFT)));
        this.confirm.setTooltip(Tooltip.create(
                Component.translatable("wandtable.text3").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC)));
        this.nameField = this.addRenderableWidget(new EditBox(this.font, this.leftPos + 30, this.topPos + 11, 170, 12, CommonComponents.EMPTY));
        this.nameField.setMaxLength(TileFocalManipulator.MAX_NAME);
        this.nameField.setBordered(false);
        this.nameField.setTextColor(GuiUtil.WHITE);
        this.nameField.setValue(this.table.focusName);
        this.nameField.setResponder(name -> {
            if (!name.equals(this.table.focusName)) {
                this.table.focusName = name;
                ClientPacketDistributor.sendToServer(new FocusNamePayload(name));
            }
        });
        this.gather(false);
    }

    // ------------------------------------------------------------------ the plan

    /** After every change of the plan: what it takes, what can be put in and the buttons for it. */
    private void gather(boolean send) {
        this.parts.forEach(this::removeWidget);
        this.parts.clear();
        this.scrollParts = null;
        this.scrollSide = null;
        this.scrollBottom = null;

        List<NodeSetting> settings = this.settings();
        for (int i = 0; i < settings.size(); i++) {
            NodeSetting setting = settings.get(i);
            this.addPart(new GuiFocusSettingSpinnerButton(this.leftPos + this.imageWidth, this.settingY(i) + 13,
                    setting.getType() instanceof NodeSetting.NodeSettingIntList ? 72 : 32, setting, () -> this.gather(true)));
        }

        ItemStack focus = this.table.getTheItem();
        this.maxComplexity = focus.getItem() instanceof ItemFocus item ? item.getMaxComplexity() : 0;
        this.cost = this.tree.cost();
        this.valid = !this.tree.isEmpty() && !this.cost.unfinished() && this.cost.complexity() <= this.maxComplexity && this.ownsCrystals();

        this.firstShown = 0;
        this.shown = this.tree.parts(this.selected, this.minecraft.player);
        if (this.shown.size() > SHOWN) {
            this.scrollParts = this.addPart(new GuiSliderTC(this.leftPos + 51, this.topPos + 30, 8, 149, 0.0F, this.shown.size() - SHOWN,
                    0.0F, true, value -> this.firstShown = Math.round(value)));
        }

        int left = 0;
        int right = 0;
        int bottom = 0;
        for (FocusElementNode node : this.tree.nodes.values()) {
            left = Math.min(left, node.x * 24);
            right = Math.max(right, node.x * 24);
            bottom = Math.max(bottom, node.y * 32);
        }
        this.scrollX = Mth.clamp(this.scrollX, left, right);
        if (bottom > 130) {
            this.scrollY = Mth.clamp(this.scrollY, 0.0, bottom - 96);
            this.scrollSide = this.addPart(new GuiSliderTC(this.leftPos + 203, this.topPos + 32, 8, 156, 0.0F, bottom - 96,
                    (float) this.scrollY, true, value -> this.scrollY = Math.round(value)));
        } else {
            this.scrollY = 0.0;
        }
        if (left < -70 || right > 70) {
            this.scrollBottom = this.addPart(new GuiSliderTC(this.leftPos + 64, this.topPos + 195, 132, 8, left, right,
                    (float) this.scrollX, false, value -> this.scrollX = Math.round(value)));
        } else {
            this.scrollX = 0.0;
        }
        if (send) {
            ClientPacketDistributor.sendToServer(FocusNodesPayload.of(this.table));
        }
    }

    private <T extends AbstractWidget> T addPart(T widget) {
        this.parts.add(widget);
        return this.addRenderableWidget(widget);
    }

    private boolean ownsCrystals() {
        AspectList crystals = this.cost.crystals();
        for (Aspect aspect : crystals.getAspects()) {
            if (!InventoryUtils.isPlayerCarryingAmount(this.minecraft.player, TileFocalManipulator.crystal(crystals, aspect), false)) {
                return false;
            }
        }
        return crystals.size() > 0;
    }

    /** The settings of the selected element that the player knows about. */
    private List<NodeSetting> settings() {
        FocusElementNode place = this.tree.nodes.get(this.selected);
        List<NodeSetting> settings = new ArrayList<>();
        if (place != null && place.node != null) {
            for (String key : place.node.getSettingList()) {
                NodeSetting setting = place.node.getSetting(key);
                if (setting.getResearch() == null || ThaumcraftCapabilities.knowsResearchStrict(this.minecraft.player, setting.getResearch())) {
                    settings.add(setting);
                }
            }
        }
        return settings;
    }

    private Component castCost() {
        return Component.translatable("item.Focus.cost1").append(": " + new DecimalFormat("#.##").format(this.cost.complexity() / 5.0F));
    }

    /** What sticks out of the window: the inventory on the left, costs and settings on the right. JEI keeps off it. */
    public List<Rect2i> outside() {
        int right = this.leftPos + this.imageWidth;
        List<Rect2i> outside = new ArrayList<>();
        outside.add(new Rect2i(this.leftPos - 71, this.topPos - 3, 71, 239));

        int width = 48;
        int bottom = 74;
        if (this.cost.complexity() > 0) {
            width = Math.max(width, this.font.width(this.castCost()));
            bottom = 90;
        }
        int crystals = this.cost.crystals().size();
        if (crystals > 0) {
            width = Math.max(width, Math.max(this.font.width(Component.translatable("wandtable.text4")), Math.min(crystals, CRYSTALS_IN_ROW) * 16));
            bottom = 102 + Mth.positiveCeilDiv(crystals, CRYSTALS_IN_ROW) * 16;
        }
        outside.add(new Rect2i(right, this.topPos + 18, width, bottom - 18));

        List<NodeSetting> settings = this.settings();
        for (int i = 0; i < settings.size(); i++) {
            outside.add(new Rect2i(right, this.settingY(i), this.font.width(settings.get(i).getLocalizedName()), 9));
        }
        for (AbstractWidget part : this.parts) {
            if (part.getX() >= right) {
                outside.add(new Rect2i(part.getX(), part.getY(), part.getWidth(), part.getHeight()));
            }
        }
        return outside;
    }

    private int settingY(int index) {
        return this.topPos + this.imageHeight - 10 - this.tree.nodes.get(this.selected).node.getSettingList().size() * 26 + index * 26;
    }

    /** Puts an element in a place and goes on to the next one. */
    private void put(int place, String key) {
        this.selected = this.tree.set(place, key);
        this.tree.layout();
        this.gather(true);
    }

    /** Another focus means another plan. */
    private void checkFocus() {
        ItemStack focus = this.table.getTheItem();
        if (!this.table.doGuiReset && focus.isEmpty() == this.tree.isEmpty()) {
            return;
        }
        this.table.doGuiReset = false;
        this.table.focusName = focus.isEmpty() ? "" : focus.getHoverName().getString();
        this.nameField.setValue(this.table.focusName);
        this.scrollX = 0.0;
        this.scrollY = 0.0;
        if (focus.isEmpty()) {
            this.tree.clear();
            this.selected = -1;
        } else {
            this.selected = this.tree.reset();
            this.tree.layout();
        }
        this.gather(!focus.isEmpty());
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        this.checkFocus();
        this.confirm.active = this.table.vis <= 0.0F && this.valid;
        this.nameField.visible = !this.tree.isEmpty();

        int x = this.leftPos;
        int y = this.topPos;
        GuiUtil.rect(g, BACK, x, y, 0, 0, this.imageWidth, this.imageHeight);
        GuiUtil.rect(g, SIDE, x - 71, y - 3, 0, 0, 71, 239);
        this.drawNodes(g, x + 132 - (int) this.scrollX, y + 48 - (int) this.scrollY, mouseX, mouseY);
        // the frame hides what of the plan sticks out
        g.nextStratum();
        GuiUtil.rect(g, TEX, x, y, 0, 0, this.imageWidth, this.imageHeight);

        List<NodeSetting> settings = this.settings();
        for (int i = 0; i < settings.size(); i++) {
            g.text(this.font, settings.get(i).getLocalizedName(), x + this.imageWidth, this.settingY(i), GOLD, true);
        }
        if (this.maxComplexity > 0) {
            g.text(this.font, this.cost.complexity() + "/" + this.maxComplexity, x + 242, y + 36,
                    this.cost.complexity() > this.maxComplexity ? RED : YELLOW, true);
        }
        // 1.12 showed 0 or 1 level here, whatever it took
        int levels = this.maxComplexity > 0 ? this.cost.levels() : 0;
        g.text(this.font, "" + levels, x + 242, y + 50, levels > this.minecraft.player.experienceLevel ? RED : GREEN, true);
        int vis = this.table.vis > 0.0F ? (int) this.table.vis : this.maxComplexity > 0 ? this.cost.vis(this.maxComplexity) : 0;
        g.text(this.font, "" + vis, x + 242, y + 64, AQUA, true);
        if (this.cost.complexity() > 0) {
            g.text(this.font, this.castCost(), x + 230, y + 80, AQUA, true);
        }
        if (this.cost.crystals().size() > 0) {
            g.text(this.font, Component.translatable("wandtable.text4"), x + 230, y + 92, GOLD, true);
        }
        this.drawCost(g, mouseX, mouseY);

        if (!this.tree.isEmpty()) {
            for (int i = 0; i <= 22; i++) {
                GuiUtil.rect(g, BASE, x + 24 + i * 8, y + 8, i == 0 ? 192 : i < 22 ? 200 : 208, 224, 8, 14);
            }
        }
    }

    /** The icons that say what the numbers are, and the crystals. */
    private void drawCost(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        this.icon(g, COMPLEXITY, "wandtable.text5", 39, mouseX, mouseY);
        this.icon(g, LEVELS, "wandtable.text2", 53, mouseX, mouseY);
        this.icon(g, VIS, "wandtable.text1", 67, mouseX, mouseY);
        int i = 0;
        for (Aspect aspect : this.cost.crystals().getAspects()) {
            ItemStack stack = TileFocalManipulator.crystal(this.cost.crystals(), aspect);
            int left = this.leftPos + 226 + i % CRYSTALS_IN_ROW * 16;
            int top = this.topPos + 102 + i / CRYSTALS_IN_ROW * 16;
            boolean over = GuiUtil.inside(left, top, 16, 16, mouseX, mouseY);
            g.item(stack, left, over ? top - 1 : top);
            g.itemDecorations(this.font, stack, left, over ? top - 1 : top);
            if (over) {
                g.setTooltipForNextFrame(this.font, stack, mouseX, mouseY);
            }
            i++;
        }
    }

    private void icon(GuiGraphicsExtractor g, Identifier tex, String text, int middle, int mouseX, int mouseY) {
        int left = this.leftPos + 225;
        int top = this.topPos + middle - 8;
        boolean over = GuiUtil.inside(left, top, 32, 16, mouseX, mouseY);
        GuiUtil.full(g, tex, left, top, 16, over ? GuiUtil.WHITE : ARGB.gray(0.9F));
        if (over) {
            g.setTooltipForNextFrame(this.font, Component.translatable(text), mouseX, mouseY);
        }
    }

    private void drawNodes(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        int over = -1;
        for (FocusElementNode place : this.tree.nodes.values()) {
            int xx = x + place.x * 24;
            int yy = y + place.y * 32;
            boolean isOver = this.isInPlan(mouseX, mouseY) && this.isHovering(xx - 10 - this.leftPos, yy - 10 - this.topPos, 20, 20, mouseX, mouseY);
            if (isOver && place.parent >= 0) {
                over = place.id;
            }
            if (place.node == null) {
                this.clipped(g, xx - 12, yy - 12, 120, 232, 24, 24);
            } else if (this.isHovering(48, 16, 154, 192, xx - 8, yy - 8)) {
                GuiUtil.focusPart(g, place.node, xx, yy, 32.0F, isOver);
            }
            if (this.selected == place.id || isOver && place.parent >= 0) {
                this.clipped(g, xx - 12, yy - 12, 96, 232, 24, 24);
            }
            FocusElementNode above = this.tree.nodes.get(place.parent);
            if (above == null) {
                continue;
            }
            this.clipped(g, xx - 6, yy - 22, 54, 232, 12, 12);
            if (above.node instanceof FocusModSplit) {
                boolean isLeft = place.x < above.x;
                for (int i = 0; i < Math.abs(place.x - above.x); i++) {
                    if (i > 0) {
                        this.clipped(g, xx - 12 + (isLeft ? i : -i) * 24, yy - 36, 72, 240, 24, 16);
                    } else if (isLeft) {
                        this.clipped(g, xx - 4, yy - 36, 8, 240, 16, 16);
                    } else {
                        this.clipped(g, xx - 12, yy - 36, 24, 240, 16, 16);
                    }
                }
            }
            if (place.node == null && this.isHovering(48, 16, 168, 192, xx - 4, yy - 4)) {
                int apart = above.target && above.trajectory ? 4 : 0;
                if (above.target) {
                    this.small(g, xx - apart, yy, 152);
                }
                if (above.trajectory) {
                    this.small(g, xx + apart, yy, 168);
                }
            }
        }
        if (over >= 0 && this.hovered != over) {
            GuiUtil.play(ModSounds.CLACK.get(), 0.4F, 2.0F);
        }
        this.hovered = over;
    }

    /** A sign of what an empty place gets, at half size. */
    private void small(GuiGraphicsExtractor g, int x, int y, int u) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(0.5F);
        GuiUtil.rect(g, TEX, -8, -8, u, 240, 16, 16);
        g.pose().popMatrix();
    }

    private void clipped(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h) {
        if (this.isHovering(48, 26, 166, 174, x + w / 2, y + h / 2)) {
            GuiUtil.rect(g, TEX, x, y, u, v, w, h);
        }
    }

    private boolean isInPlan(double x, double y) {
        return this.isHovering(63, 31, 136, 160, x, y);
    }

    @Override
    public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractContents(g, mouseX, mouseY, a);
        for (int i = 0; i < SHOWN && this.firstShown + i < this.shown.size(); i++) {
            FocusNode node = (FocusNode) FocusEngine.getElement(this.shown.get(this.firstShown + i));
            GuiUtil.focusPart(g, node, this.leftPos + 38, this.topPos + 43 + 25 * i,
                    node.getType() == IFocusElement.EnumUnitType.MOD ? 24.0F : 32.0F, this.isHovering(28, 32 + 24 * i, 20, 20, mouseX, mouseY));
            if (this.isHovering(28, 33 + 25 * i, 20, 20, mouseX, mouseY)) {
                this.describe(g, node, null, this.leftPos + 44, this.topPos + 46 + 24 * i);
            }
        }
        FocusElementNode place = this.tree.nodes.get(this.hovered);
        if (place != null && place.node != null) {
            this.describe(g, place.node, place, this.leftPos + 140 - (int) this.scrollX + place.x * 24,
                    this.topPos + 50 - (int) this.scrollY + place.y * 32);
        }
    }

    /** @param place where the element is in the plan, null when it is not there yet */
    private void describe(GuiGraphicsExtractor g, FocusNode node, @Nullable FocusElementNode place, int x, int y) {
        DecimalFormat format = new DecimalFormat("#.##");
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(node.getUnlocalizedName()));
        lines.add(Component.translatable(node.getUnlocalizedText()).withStyle(ChatFormatting.DARK_PURPLE));
        float times = place == null ? 1.0F : place.complexityMultiplier;
        MutableComponent complexity = Component.literal(" " + (int) (node.getComplexity() * times));
        lines.add(Component.translatable("focuspart.com").withStyle(ChatFormatting.GOLD)
                .append(times > 1.0F ? complexity.withStyle(ChatFormatting.RED) : complexity));
        float power = place == null ? node.getPowerMultiplier() : place.getPower(this.tree.nodes);
        if (power != 1.0F) {
            lines.add(Component.translatable("focuspart.eff").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(" x" + format.format(power)).withStyle(power < 1.0F ? ChatFormatting.RED : ChatFormatting.GREEN)));
        }
        if (node instanceof FocusEffect effect) {
            float damage = effect.getDamageForDisplay(place == null ? 1.0F : power);
            if (damage > 0.0F) {
                lines.add(Component.translatable("attribute.modifier.equals.0", format.format(damage),
                        Component.translatable("attribute.name.attack_damage")).withStyle(ChatFormatting.DARK_RED));
            } else if (damage < 0.0F) {
                lines.add(Component.translatable("attribute.modifier.equals.0", format.format(-damage),
                        Component.translatable("focus.heal.power")).withStyle(ChatFormatting.DARK_GREEN));
            }
        }
        List<FormattedCharSequence> wrapped = new ArrayList<>();
        int width = Math.max(100, this.width - (this.leftPos + this.imageWidth - 16));
        lines.forEach(line -> wrapped.addAll(this.font.split(line, width)));
        g.setTooltipForNextFrame(this.font, wrapped, x, y);
    }

    /** 1.12 showed no titles. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean handled = super.mouseClicked(event, doubleClick);
        if (this.table.vis > 0.0F || this.tree.isEmpty()) {
            return handled;
        }
        if (this.hovered >= 0) {
            this.selected = this.hovered;
            FocusElementNode place = this.tree.nodes.get(this.selected);
            FocusElementNode above = this.tree.nodes.get(place.parent);
            if (event.button() == 1 && place.node != null && above.node != null) {
                this.put(above.id, above.node.getKey());
            } else {
                this.gather(false);
            }
            GuiUtil.play(ModSounds.CLACK.get(), 0.4F, 1.0F);
            return true;
        }
        for (int i = 0; i < SHOWN && this.firstShown + i < this.shown.size(); i++) {
            if (this.isHovering(28, 32 + 24 * i, 20, 20, event.x(), event.y())) {
                this.put(this.selected, this.shown.get(this.firstShown + i));
                return true;
            }
        }
        return handled;
    }

    /** The plan can be pulled along. */
    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (event.button() == 0 && this.isInPlan(event.x(), event.y()) && !(this.isDragging() && this.getFocused() instanceof GuiSliderTC)) {
            if (this.scrollBottom != null) {
                this.scrollX = Mth.clamp(this.scrollX - dx, this.scrollBottom.getMin(), this.scrollBottom.getMax());
                this.scrollBottom.setValue((float) this.scrollX);
            }
            if (this.scrollSide != null) {
                this.scrollY = Mth.clamp(this.scrollY - dy, this.scrollSide.getMin(), this.scrollSide.getMax());
                this.scrollSide.setValue((float) this.scrollY);
            }
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (this.scrollParts != null && scrollY != 0.0 && this.isHovering(24, 24, 32, 157, x, y)) {
            this.firstShown = Mth.clamp(this.firstShown - (int) Math.signum(scrollY), 0, this.shown.size() - SHOWN);
            this.scrollParts.setValue(this.firstShown);
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    /** What is typed into the name must not close the screen. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!event.isEscape() && (this.nameField.keyPressed(event) || this.nameField.canConsumeInput())) {
            return true;
        }
        return super.keyPressed(event);
    }
}
