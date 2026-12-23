package thaumcraft.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemProperties;
import thaumcraft.api.golems.parts.GolemAddon;
import thaumcraft.api.golems.parts.GolemArm;
import thaumcraft.api.golems.parts.GolemHead;
import thaumcraft.api.golems.parts.GolemLeg;
import thaumcraft.api.golems.parts.GolemMaterial;
import thaumcraft.api.golems.parts.GolemPart;
import thaumcraft.common.container.ContainerGolemBuilder;
import thaumcraft.common.golems.GolemProperties;
import thaumcraft.common.lib.network.GolemPressPayload;
import thaumcraft.common.lib.utils.InventoryUtils;
import thaumcraft.common.tiles.crafting.TileGolemBuilder;

/** Port of 1.12.2 GuiGolemBuilder: one part of each kind is chosen, below is what makes the golem. */
public class GuiGolemBuilder extends AbstractContainerScreen<ContainerGolemBuilder> {
    private static final Identifier TEX = GuiUtil.texture("gui/gui_golembuilder");
    private static final Identifier BASE = GuiUtil.texture("gui/gui_base");
    private static final Identifier GOLEM = GuiUtil.texture("item/golem");
    private static final int CRAFT_X = 120;
    private static final int CRAFT_Y = 104;
    /** The chosen part of each kind, for as long as the game runs. */
    private static final int[] CHOSEN = new int[5];

    private final List<Choice> choices = new ArrayList<>();
    private IGolemProperties golem = new GolemProperties();
    private List<EnumGolemTrait> traits = List.of();
    private List<ItemStack> components = List.of();
    private float hearts;
    private float armor;
    private float damage;

    /** Parts of one kind that the player knows; x and y are of the middle of the picture. */
    private record Choice(int kind, int x, int y, List<Option> options) {
        Option chosen() {
            return this.options.get(CHOSEN[this.kind]);
        }
    }

    /** @param icon null when nothing is shown */
    private record Option(Component name, Component text, @Nullable Identifier icon, int color, Consumer<IGolemProperties> set) {}

    public GuiGolemBuilder(ContainerGolemBuilder menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 208, 224);
    }

    @Override
    protected void init() {
        super.init();
        this.choices.clear();
        this.choose(120, 24, this.options(GolemHead.getHeads(), IGolemProperties::setHead));
        this.choose(24, 24, GolemMaterial.getMaterials().stream().filter(material -> this.isKnown(material.research))
                .map(material -> new Option(material.getLocalizedName(), material.getLocalizedDescription(), GOLEM, material.itemColor,
                        properties -> properties.setMaterial(material))).toList());
        this.choose(120, 48, this.options(GolemArm.getArms(), IGolemProperties::setArms));
        this.choose(120, 72, this.options(GolemLeg.getLegs(), IGolemProperties::setLegs));
        this.choose(24, 72, this.options(GolemAddon.getAddons(), IGolemProperties::setAddon));
        this.gatherInfo();
    }

    private void choose(int x, int y, List<Option> options) {
        int kind = this.choices.size();
        if (CHOSEN[kind] >= options.size()) {
            CHOSEN[kind] = 0;
        }
        this.choices.add(new Choice(kind, x, y, options));
    }

    private boolean isKnown(List<String> research) {
        return ContainerGolemBuilder.isKnown(this.minecraft.player, research);
    }

    private <P extends GolemPart<?>> List<Option> options(List<P> parts, BiConsumer<IGolemProperties, P> set) {
        return parts.stream().filter(part -> this.isKnown(part.research))
                .map(part -> new Option(part.getLocalizedName(), part.getLocalizedDescription(),
                        part.key.equalsIgnoreCase("none") ? null : part.icon, GuiUtil.WHITE, properties -> set.accept(properties, part)))
                .toList();
    }

    private void gatherInfo() {
        if (this.choices.stream().anyMatch(choice -> choice.options.isEmpty())) {
            return; // 1.12 crashed for whoever knew nothing of golems
        }
        this.golem = new GolemProperties();
        this.choices.forEach(choice -> choice.chosen().set.accept(this.golem));
        this.traits = List.copyOf(this.golem.getTraits());
        this.components = this.golem.generateComponents();
        GolemMaterial material = this.golem.getMaterial();
        boolean fragile = this.golem.hasTrait(EnumGolemTrait.FRAGILE);
        int health = 10 + material.healthMod;
        this.hearts = (fragile ? (int) (health * 0.75) : health) / 2.0F;
        int points = material.armor;
        if (this.golem.hasTrait(EnumGolemTrait.ARMORED)) {
            points = (int) Math.max(points * 1.5, points + 1);
        }
        this.armor = (fragile ? (int) (points * 0.75) : points) / 2.0F;
        double blow = this.golem.hasTrait(EnumGolemTrait.FIGHTER) ? material.damage : 0.0;
        if (this.golem.hasTrait(EnumGolemTrait.BRUTAL)) {
            blow = Math.max(blow * 1.5, blow + 1.0);
        }
        this.damage = (float) (blow / 2.0);
        ClientPacketDistributor.sendToServer(new GolemPressPayload(this.golem.toLong(), false));
    }

    private boolean isWorking() {
        return this.menu.tile.cost > 0;
    }

    /** sic: what lay around the press when the golem was chosen counts until another one is. */
    private boolean isOwned(int component) {
        return this.menu.isFound(component)
                || InventoryUtils.isPlayerCarryingAmount(this.minecraft.player, this.components.get(component), true);
    }

    private boolean canCraft() {
        for (int i = 0; i < this.components.size(); i++) {
            if (!this.isOwned(i)) {
                return false;
            }
        }
        return !this.components.isEmpty() && !this.isWorking();
    }

    // ------------------------------------------------------------ places

    /** The middle of a component, four to a column below the machina. */
    private static int componentX(int i) {
        return 152 + (i + 1) / 4 * 16;
    }

    private static int componentY(int i) {
        return 24 + (i + 1) % 4 * 16;
    }

    private int traitX(int i) {
        return 72 + i / 4 * 16 - (this.traits.size() - 1) / 4 % 4 * 8;
    }

    private int traitY(int i) {
        int size = this.traits.size();
        return 48 + i % 4 * 16 - (size <= 4 ? (size - 1) % 4 * 8 : 24);
    }

    private boolean isOverIcon(int x, int y, double mouseX, double mouseY) {
        return this.isOver(x - 8, y - 8, 16, 16, mouseX, mouseY);
    }

    private boolean isOver(int x, int y, int width, int height, double mouseX, double mouseY) {
        return GuiUtil.inside(this.leftPos + x, this.topPos + y, width, height, mouseX, mouseY);
    }

    // ------------------------------------------------------------ drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        int x = this.leftPos;
        int y = this.topPos;
        GuiUtil.rect(g, TEX, x, y, 0, 0, this.imageWidth, this.imageHeight);
        boolean working = this.isWorking();
        for (int i = 0; i < this.components.size(); i++) {
            if (!this.isOwned(i)) {
                GuiUtil.rect(g, TEX, x + componentX(i) - 8, y + componentY(i) - 8, 240, 0, 16, 16, ARGB.white(0.5F));
            }
        }
        if (working) {
            TileGolemBuilder press = this.menu.tile;
            GuiUtil.rect(g, TEX, x + 145, y + 89, 209, 89, (int) (46.0F * (1.0F - (float) press.cost / press.maxCost)), 6);
        }
        g.centeredText(this.font, "" + this.hearts, x + 48, y + 108, GuiUtil.WHITE);
        g.centeredText(this.font, "" + this.armor, x + 72, y + 108, GuiUtil.WHITE);
        g.centeredText(this.font, "" + this.damage, x + 97, y + 108, GuiUtil.WHITE);

        boolean craft = this.canCraft();
        int shade = shade(GuiUtil.WHITE, craft && this.isOver(CRAFT_X, CRAFT_Y, 24, 16, mouseX, mouseY));
        GuiUtil.rect(g, TEX, x + CRAFT_X, y + CRAFT_Y, 216, 64, 24, 16, shade);
        if (!craft) {
            GuiUtil.rect(g, TEX, x + CRAFT_X, y + CRAFT_Y, 216, 40, 24, 16, shade);
        }
        for (Choice choice : this.choices) {
            if (choice.options.size() > 1) {
                this.arrow(g, choice.x - 19, choice.y - 5, 20, mouseX, mouseY);
                this.arrow(g, choice.x + 9, choice.y - 5, 30, mouseX, mouseY);
            }
            if (!choice.options.isEmpty() && choice.chosen().icon != null) {
                this.icon(g, choice.chosen().icon, choice.x, choice.y, choice.chosen().color, mouseX, mouseY);
            }
        }
        for (int i = 0; i < this.traits.size(); i++) {
            this.icon(g, this.traits.get(i).icon, this.traitX(i), this.traitY(i), GuiUtil.WHITE, mouseX, mouseY);
        }
        if (!this.components.isEmpty()) {
            int color = Aspect.MECHANISM.getColor();
            boolean bright = !working && this.isOverIcon(152, 24, mouseX, mouseY);
            GuiUtil.full(g, Aspect.MECHANISM.getImage(), x + 144, y + 16, 16,
                    bright ? ARGB.opaque(color) : ARGB.multiply(ARGB.opaque(color), ARGB.colorFromFloat(0.9F, 0.88F, 0.88F, 0.88F)));
        }
        for (int i = 0; i < this.components.size(); i++) {
            int raised = !working && this.isOverIcon(componentX(i), componentY(i), mouseX, mouseY) ? 1 : 0;
            int left = x + componentX(i) - 8;
            int top = y + componentY(i) - 8 - raised;
            g.item(this.components.get(i), left, top);
            g.itemDecorations(this.font, this.components.get(i), left, top);
        }
    }

    private void arrow(GuiGraphicsExtractor g, int x, int y, int u, int mouseX, int mouseY) {
        boolean bright = !this.isWorking() && this.isOver(x, y, 10, 10, mouseX, mouseY);
        GuiUtil.rect(g, BASE, this.leftPos + x, this.topPos + y, u, 0, 10, 10, shade(GuiUtil.WHITE, bright));
    }

    private void icon(GuiGraphicsExtractor g, Identifier icon, int x, int y, int color, int mouseX, int mouseY) {
        boolean bright = !this.isWorking() && this.isOverIcon(x, y, mouseX, mouseY);
        GuiUtil.full(g, icon, this.leftPos + x - 8, this.topPos + y - 8, 16, shade(color, bright));
    }

    private static int shade(int color, boolean bright) {
        return bright ? ARGB.opaque(color) : ARGB.multiply(ARGB.opaque(color), ARGB.colorFromFloat(0.9F, 0.9F, 0.9F, 0.9F));
    }

    /** 1.12 showed no titles; the frames lie over the pictures. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (!this.components.isEmpty()) {
            String cost = "" + TileGolemBuilder.getCost(this.golem, this.components);
            g.text(this.font, cost, 162 - this.font.width(cost), 24, GuiUtil.WHITE);
        }
        for (Choice choice : this.choices) {
            GuiUtil.rect(g, TEX, choice.x - 12, choice.y - 12, 228, 124, 24, 24);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractTooltip(g, mouseX, mouseY);
        for (Choice choice : this.choices) {
            if (!choice.options.isEmpty() && choice.chosen().icon != null) {
                this.tip(g, choice.x, choice.y, choice.chosen().name, choice.chosen().text, mouseX, mouseY);
            }
        }
        for (int i = 0; i < this.traits.size(); i++) {
            EnumGolemTrait trait = this.traits.get(i);
            this.tip(g, this.traitX(i), this.traitY(i), trait.getLocalizedName(), trait.getLocalizedDescription(), mouseX, mouseY);
        }
        if (!this.components.isEmpty()) {
            this.tip(g, 152, 24, Component.literal(Aspect.MECHANISM.getName()), Aspect.MECHANISM.getLocalizedDescription(), mouseX, mouseY);
        }
        for (int i = 0; i < this.components.size(); i++) {
            if (this.isOverIcon(componentX(i), componentY(i), mouseX, mouseY)) {
                g.setTooltipForNextFrame(this.font, this.components.get(i), mouseX, mouseY);
            }
        }
    }

    private void tip(GuiGraphicsExtractor g, int x, int y, Component name, Component text, int mouseX, int mouseY) {
        if (this.isOverIcon(x, y, mouseX, mouseY)) {
            g.setComponentTooltipForNextFrame(this.font, List.of(name, text.copy().withStyle(ChatFormatting.ITALIC, ChatFormatting.BLUE)),
                    mouseX, mouseY);
        }
    }

    // ------------------------------------------------------------ buttons

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && !this.isWorking()) {
            for (Choice choice : this.choices) {
                int size = choice.options.size();
                int step = this.isOver(choice.x - 19, choice.y - 5, 10, 10, event.x(), event.y()) ? size - 1
                        : this.isOver(choice.x + 9, choice.y - 5, 10, 10, event.x(), event.y()) ? 1 : 0;
                if (size > 1 && step > 0) {
                    CHOSEN[choice.kind] = (CHOSEN[choice.kind] + step) % size;
                    this.gatherInfo();
                    GuiUtil.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25F, 1.0F);
                    return true;
                }
            }
            if (this.isOver(CRAFT_X, CRAFT_Y, 24, 16, event.x(), event.y()) && this.canCraft()) {
                ClientPacketDistributor.sendToServer(new GolemPressPayload(this.golem.toLong(), true));
                GuiUtil.play(SoundEvents.UI_BUTTON_CLICK.value(), 0.25F, 1.0F);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
