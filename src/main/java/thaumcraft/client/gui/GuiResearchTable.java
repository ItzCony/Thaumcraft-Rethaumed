package thaumcraft.client.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.joml.Vector2i;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;
import thaumcraft.api.research.theorycraft.ITheorycraftAid;
import thaumcraft.api.research.theorycraft.ResearchTableData;
import thaumcraft.api.research.theorycraft.ResearchTableData.CardChoice;
import thaumcraft.api.research.theorycraft.TheorycraftManager;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.client.gui.plugins.GuiImageButton;
import thaumcraft.common.container.ContainerResearchTable;
import thaumcraft.common.lib.network.StartTheoryPayload;
import thaumcraft.common.tiles.crafting.TileResearchTable;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 GuiResearchTable: choose the aids, draw cards from the pile on the left, play them to the right. */
public class GuiResearchTable extends AbstractContainerScreen<ContainerResearchTable> {
    private static final Identifier BACKGROUND = GuiUtil.texture("gui/gui_research_table");
    private static final Identifier BASE = GuiUtil.texture("gui/gui_base");
    private static final Identifier PAPER = GuiUtil.texture("gui/paper");
    private static final Identifier PAPER_GILDED = GuiUtil.texture("gui/papergilded");
    private static final Identifier QUESTION = GuiUtil.texture("aspects/_unknown");
    private static final int SX = 128;
    private static final int CARD_WIDTH = 110;

    private final TileResearchTable table;
    private final Player player;
    private @Nullable CardChoice lastDraw;
    private float[] cardHover = new float[3];
    private float[] cardZoomOut = new float[3];
    private float[] cardZoomIn = new float[3];
    private boolean[] cardActive = {true, true, true};
    private boolean cardSelected;
    /** The totals on the screen, which count up and down to the real ones. */
    private final Map<String, Integer> tempCatTotals = new HashMap<>();
    private long nextCatCheck;
    private long nextCheck;
    private int dummyInspirationStart;
    private Set<String> currentAids = new HashSet<>();
    private final Set<String> selectedAids = new HashSet<>();
    /** The cards on the screen; the table forgets them while they still move. */
    private final List<CardChoice> cardChoices = new ArrayList<>();
    private GuiImageButton buttonCreate;
    private GuiImageButton buttonComplete;
    private GuiImageButton buttonScrap;

    public GuiResearchTable(ContainerResearchTable menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 255, 255);
        this.table = menu.table;
        this.player = inventory.player;
        if (this.table.data != null) {
            this.tempCatTotals.putAll(this.table.data.categoryTotals);
            this.cardChoices.addAll(this.table.data.cardChoices);
            this.lastDraw = this.table.data.lastDraw;
        }
    }

    @Override
    protected void init() {
        super.init();
        this.buttonCreate = this.button(128, 22, "button.create.theory", 0x88FFAA, () -> {
            ClientPacketDistributor.sendToServer(new StartTheoryPayload(List.copyOf(this.selectedAids)));
        });
        this.buttonComplete = this.button(191, 96, "button.complete.theory", 0x88FFAA, () -> this.endTheory(ContainerResearchTable.COMPLETE));
        this.buttonScrap = this.button(128, 168, "button.scrap.theory", 0xFF2222, () -> this.endTheory(ContainerResearchTable.SCRAP));
        this.checkButtons();
    }

    private GuiImageButton button(int x, int y, String key, int color, Runnable action) {
        return this.addRenderableWidget(new GuiImageButton(this.leftPos + x, this.topPos + y, 49, 11, Component.translatable(key), BASE, 37, 66, 51, 13, color,
                () -> {
                    GuiUtil.play(ModSounds.CLACK.get(), 0.4F, 1.0F);
                    action.run();
                }));
    }

    private void endTheory(int button) {
        this.send(button);
        this.tempCatTotals.clear();
        this.lastDraw = null;
        this.table.data = null;
        this.cardChoices.clear();
    }

    private void send(int button) {
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
    }

    private void checkButtons() {
        ResearchTableData data = this.table.data;
        this.buttonCreate.visible = data == null;
        this.buttonCreate.active = data == null && this.hasInk();
        this.buttonComplete.visible = this.buttonComplete.active = data != null && data.isComplete();
        this.buttonScrap.visible = this.buttonScrap.active = data != null && !data.isComplete();
    }

    private boolean hasInk() {
        ItemStack tools = this.table.getItem(0);
        return tools.getDamageValue() != tools.getMaxDamage();
    }

    // ------------------------------------------------------------------ the table

    /** 1.12 showed no titles. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {}

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partialTicks) {
        super.extractBackground(g, mx, my, partialTicks);
        this.checkButtons();
        GuiUtil.rect(g, BACKGROUND, this.leftPos, this.topPos, 0, 0, 255, 255);
        if (this.table.data == null) {
            this.drawAids(g);
        } else {
            this.checkCards();
            this.drawTheory(g, this.table.data, mx, my);
            this.drawCards(g, mx, my, partialTicks);
        }
    }

    private void drawInspiration(GuiGraphicsExtractor g, int y, int total, int left) {
        g.pose().pushMatrix();
        g.pose().translate(this.leftPos + 128 - total * 5, this.topPos + y);
        g.pose().scale(0.5F, 0.5F);
        for (int a = 0; a < total; a++) {
            GuiUtil.rect(g, BASE, 20 * a, 0, left <= a ? 48 : 32, 96, 16, 16);
        }
        g.pose().popMatrix();
    }

    @FunctionalInterface
    private interface AidVisitor {
        /** @param x relative to the corner of the screen, as is y */
        void visit(String key, ITheorycraftAid aid, int x, int y);
    }

    private void forEachAid(AidVisitor visitor) {
        int side = Math.min(this.currentAids.size(), 6);
        int c = 0;
        int r = 0;
        for (String key : List.copyOf(this.currentAids)) {
            ITheorycraftAid aid = TheorycraftManager.aids.get(key);
            if (aid != null) {
                visitor.visit(key, aid, 128 + 20 * c - side * 10, 85 + 35 * r);
                if (++c >= side) {
                    r++;
                    c = 0;
                }
            }
        }
    }

    private void drawAids(GuiGraphicsExtractor g) {
        if (this.nextCheck < this.player.tickCount) {
            this.currentAids = this.table.checkSurroundingAids();
            this.dummyInspirationStart = ResearchTableData.getAvailableInspiration(this.player);
            this.nextCheck = this.player.tickCount + 100;
        }
        this.drawInspiration(g, 55, this.dummyInspirationStart, this.dummyInspirationStart - this.selectedAids.size());
        this.forEachAid((key, aid, x, y) -> {
            if (this.selectedAids.contains(key)) {
                GuiUtil.rect(g, BASE, this.leftPos + x, this.topPos + y, 0, 96, 16, 16);
            }
            if (aid.getAidObject() instanceof ItemStack stack) {
                g.fakeItem(stack, this.leftPos + x, this.topPos + y);
            } else if (aid.getAidObject() instanceof Block block) {
                g.fakeItem(new ItemStack(block), this.leftPos + x, this.topPos + y); // sic: a portal is no item and shows nothing
            }
        });
    }

    private void drawTheory(GuiGraphicsExtractor g, ResearchTableData data, int mx, int my) {
        int xx = this.leftPos;
        int yy = this.topPos;
        for (int a = 0; a < data.bonusDraws; a++) {
            GuiUtil.rect(g, BASE, xx + 15 + a * 2, yy + 150 + a, 64, 96, 16, 16);
        }
        this.drawInspiration(g, 16, data.inspirationStart, data.inspiration);

        if (!data.isComplete()) {
            int sheets = 1 + this.table.getItem(1).getCount() / 4;
            Random r = new Random(55L);
            for (int a = 0; a < sheets; a++) {
                this.drawSheet(g, xx + 65, yy + 100, 6.0F, r, 1.0F, 1.0F, null);
            }
            boolean highlight = this.cardChoices.isEmpty() && this.overPile(mx, my);
            float scale = highlight ? 1.75F : 1.5F;
            g.pose().pushMatrix();
            g.pose().translate(xx + 65, yy + 100);
            g.pose().scale(scale, scale);
            GuiUtil.full(g, QUESTION, -8, -8, 16, ARGB.white(highlight ? 1.0F : 0.5F));
            g.pose().popMatrix();
        }

        for (long seed : data.savedCards) {
            this.drawSheet(g, xx + 191, yy + 100, 6.0F, new Random(seed), 1.0F, 1.0F, null);
        }
        if (this.lastDraw != null) {
            this.drawSheet(g, xx + 191, yy + 100, 6.0F, new Random(this.lastDraw.card.getSeed()), 1.0F, 1.0F, this.lastDraw);
        }
        this.drawTotals(g, data, mx, my);
    }

    private boolean overPile(double mx, double my) {
        return GuiUtil.inside(this.leftPos + 25, this.topPos + 55, 75, 90, mx, my);
    }

    private void drawTotals(GuiGraphicsExtractor g, ResearchTableData data, int mx, int my) {
        Set<String> sparkle = new HashSet<>();
        if (this.nextCatCheck < this.player.tickCount) {
            for (String cat : ResearchCategories.CATEGORIES.keySet()) {
                int t0 = data.getTotal(cat);
                int t1 = this.tempCatTotals.getOrDefault(cat, 0);
                if (t0 == 0 && t1 == 0) {
                    this.tempCatTotals.remove(cat);
                    continue;
                }
                if (t1 > t0) {
                    t1--;
                }
                if (t1 < t0) {
                    t1++;
                    sparkle.add(cat);
                }
                this.tempCatTotals.put(cat, t1);
            }
            this.nextCatCheck = this.player.tickCount + 1;
        }

        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(this.tempCatTotals.entrySet());
        sorted.removeIf(total -> total.getValue() == 0);
        sorted.sort(Map.Entry.<String, Integer>comparingByValue().reversed());
        int i = 0;
        for (Map.Entry<String, Integer> total : sorted) {
            String field = total.getKey();
            boolean penalty = i > data.penaltyStart;
            int x = this.leftPos;
            int y = this.topPos + i * 18;
            g.pose().pushMatrix();
            g.pose().translate(x + 253, y + 16 + (i > 0 ? 4 : 0));
            g.pose().scale(0.0625F, 0.0625F);
            GuiUtil.rect(g, ResearchCategories.CATEGORIES.get(field).icon(), 0, 0, 0, 0, 255, 255);
            g.pose().popMatrix();
            String s = total.getValue() + "%";
            if (penalty) {
                s = s + " (-" + total.getValue() / 3 + ")";
            }
            g.text(this.font, s, x + 276, y + 20 + (penalty ? 4 : 0),
                    data.categoriesBlocked.contains(field) ? 0xFF606060 : penalty ? 0xFFFFFFFF : 0xFF00E0C0, true);
            if (sparkle.contains(field)) {
                RandomSource rand = this.player.getRandom();
                for (int q = 0; q < 2; q++) {
                    float rr = Mth.nextInt(rand, 255, 255) / 255.0F;
                    float gg = Mth.nextInt(rand, 189, 255) / 255.0F;
                    float bb = Mth.nextInt(rand, 64, 255) / 255.0F;
                    FXDispatcher.INSTANCE.drawSimpleSparkleGui(rand, x + 276 + rand.nextFloat() * this.font.width(s),
                            y + 20 + rand.nextFloat() * 8.0F + (penalty ? 4 : 0), rand.nextGaussian() * 0.5, rand.nextGaussian() * 0.5,
                            24.0F, rr, gg, bb, 0, 0.9F, -1.0F);
                }
            }
            if (GuiUtil.inside(x + 256, y + 16 + (penalty ? 4 : 0), 16, 16, mx, my)) {
                g.setComponentTooltipForNextFrame(this.font,
                        List.of(Component.translatable("tc.research_category." + field).withStyle(ChatFormatting.AQUA)), mx + 8, my + 8);
            }
            i++;
        }
    }

    // ------------------------------------------------------------------ the cards

    /** Starts to show the cards the table has drawn, and the choice once the table has accepted it. */
    private void checkCards() {
        List<CardChoice> choices = this.table.data.cardChoices;
        if (this.cardChoices.isEmpty()) {
            this.cardChoices.addAll(choices);
        }
        if (this.cardSelected || choices.size() < this.cardChoices.size() || choices.stream().noneMatch(choice -> choice.selected)) {
            return;
        }
        for (int a = 0; a < this.cardChoices.size(); a++) {
            this.cardActive[a] = choices.get(a).selected;
        }
        this.cardSelected = true;
        GuiUtil.play(ModSounds.PAGETURN.get(), 1.0F, 1.0F);
        this.send(ContainerResearchTable.CARD_DONE);
    }

    private void drawCards(GuiGraphicsExtractor g, int mx, int my, float partialTicks) {
        int sz = this.cardChoices.size();
        for (int a = 0; a < sz; a++) {
            CardChoice choice = this.cardChoices.get(a);
            if (this.cardZoomOut[a] >= 0.95 && !this.cardSelected) {
                if (this.overCard(a, mx, my)) {
                    this.cardHover[a] += Math.max((0.25F - this.cardHover[a]) / 3.0F * partialTicks, 0.0025F);
                } else {
                    this.cardHover[a] -= 0.1F * partialTicks;
                }
            }
            if (a == sz - 1 || this.cardZoomOut[a + 1] > 0.6) {
                float before = this.cardZoomOut[a];
                this.cardZoomOut[a] += Math.max((1.0F - this.cardZoomOut[a]) / 5.0F * partialTicks, 0.0025F);
                if (this.cardZoomOut[a] > 0.0F && before == 0.0F) {
                    GuiUtil.play(ModSounds.PAGE.get(), 1.0F, 1.0F);
                }
            }

            float prevZoomIn = this.cardZoomIn[a];
            if (this.cardSelected) {
                this.cardZoomIn[a] += this.cardActive[a] ? Math.max((1.0F - this.cardZoomIn[a]) / 3.0F * partialTicks, 0.0025F) : 0.3F * partialTicks;
                this.cardHover[a] = 1.0F - this.cardZoomIn[a];
            }
            this.cardZoomIn[a] = Mth.clamp(this.cardZoomIn[a], 0.0F, 1.0F);
            this.cardHover[a] = Mth.clamp(this.cardHover[a], 0.0F, 0.25F);
            this.cardZoomOut[a] = Mth.clamp(this.cardZoomOut[a], 0.0F, 1.0F);

            this.drawSheet(g, this.leftPos + this.cardX(a), this.topPos + 100, 6.0F + this.cardZoomOut[a] * 2.0F - this.cardZoomIn[a] * 2.0F + this.cardHover[a],
                    new Random(choice.card.getSeed()), this.cardActive[a] ? 1.0F : 1.0F - this.cardZoomIn[a],
                    Math.max(1.0F - this.cardZoomOut[a], this.cardZoomIn[a]), choice);

            if (this.cardSelected && this.cardActive[a] && this.cardZoomIn[a] >= 1.0F && prevZoomIn < 1.0F) {
                GuiUtil.play(ModSounds.WRITE.get(), 0.3F, 1.0F);
                this.cardChoices.clear();
                this.cardSelected = false;
                this.lastDraw = this.table.data.lastDraw;
                break;
            }
        }
    }

    /** The middle of a card on its way from the pile to its place, and from there to the played ones. */
    private float cardX(int a) {
        float dx = 55 + SX - 55 * this.cardChoices.size() + CARD_WIDTH * a - 65;
        float fx = 65 + dx * this.cardZoomOut[a];
        return this.cardActive[a] ? fx + (191 - fx) * this.cardZoomIn[a] : fx;
    }

    private boolean overCard(int a, double mx, double my) {
        return GuiUtil.inside(this.leftPos + 5 + SX - 55 * this.cardChoices.size() + CARD_WIDTH * a, this.topPos + 40, 100, 120, mx, my);
    }

    /** @param tilt how much of the crookedness of the sheet shows */
    private void drawSheet(GuiGraphicsExtractor g, float x, float y, float scale, Random r, float alpha, float tilt, @Nullable CardChoice choice) {
        if (alpha <= 0.0F) {
            return;
        }
        int white = ARGB.white(alpha);
        g.pose().pushMatrix();
        g.pose().translate(x + (float) r.nextGaussian(), y + (float) r.nextGaussian());
        g.pose().scale(scale, scale);
        g.pose().rotate((float) r.nextGaussian() * tilt * Mth.DEG_TO_RAD);

        boolean turned = r.nextBoolean();
        boolean mirrored = r.nextBoolean() != turned; // half a turn is mirrored both ways
        g.blit(RenderPipelines.GUI_TEXTURED, choice != null && choice.fromAid ? PAPER_GILDED : PAPER, -8, -8,
                mirrored ? 16.0F : 0.0F, turned ? 16.0F : 0.0F, 16, 16, mirrored ? -16 : 16, turned ? -16 : 16, 16, 16, white);
        if (choice != null && alpha == 1.0F) {
            this.drawCard(g, choice);
        }
        g.pose().popMatrix();
    }

    private void drawCard(GuiGraphicsExtractor g, CardChoice choice) {
        String key = choice.card.getResearchCategory();
        ResearchCategory category = key == null ? null : ResearchCategories.CATEGORIES.get(key);
        if (category != null) {
            g.pose().pushMatrix();
            g.pose().scale(0.5F, 0.5F);
            GuiUtil.full(g, category.icon(), -8, -8, 16, ARGB.white(1.0F / 6.0F));
            g.pose().popMatrix();
        }

        g.pose().pushMatrix();
        g.pose().scale(0.0625F, 0.0625F);
        String name = ChatFormatting.BOLD + choice.card.getLocalizedName() + ChatFormatting.RESET;
        g.text(this.font, name, -this.font.width(name) / 2, -65, 0xFF000000, false);
        g.textWithWordWrap(this.font, FormattedText.of(choice.card.getLocalizedText()), -70, -48, 140, 0xFF000000, false);

        int cost = choice.card.getInspirationCost();
        boolean add = cost < 0;
        int icons = add ? 1 - cost : cost;
        for (int a = 0; a < icons; a++) {
            boolean plus = add && a == 0;
            GuiUtil.rect(g, BASE, -10 * icons + 20 * a, -95, plus ? 48 : 32, plus ? 0 : 96, 16, 16);
        }
        g.pose().popMatrix();

        ItemStack[] items = choice.card.getRequiredItems();
        if (items == null) {
            return;
        }
        boolean[] consumed = choice.card.getRequiredItemsConsumed();
        g.pose().pushMatrix();
        g.pose().scale(0.125F, 0.125F);
        for (int a = 0; a < items.length; a++) {
            int x = -9 * items.length + 18 * a;
            if (items[a] == null || items[a].isEmpty()) {
                GuiUtil.full(g, QUESTION, x, 35, 16, 0xFFBFBFBF);
                continue;
            }
            g.fakeItem(items[a], x, 35);
            if (consumed != null && a < consumed.length && consumed[a]) {
                float s = Mth.sin((this.player.tickCount + a * 2 + this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 2.0F) * 0.03F;
                g.pose().pushMatrix();
                g.pose().translate(x - 2, 45.0F + s * 10.0F);
                g.pose().scale(0.5F, 0.5F + s);
                GuiUtil.rect(g, BASE, 0, 0, 64, 120, 16, 16);
                g.pose().popMatrix();
            }
        }
        g.pose().popMatrix();
    }

    // ------------------------------------------------------------------ above everything

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partialTicks) {
        super.extractRenderState(g, mx, my, partialTicks);
        if (this.table.data == null) {
            this.forEachAid((key, aid, x, y) -> {
                if (this.isHovering(x, y, 16, 16, mx, my) && !this.selectedAids.contains(key)) {
                    GuiUtil.rect(g, BASE, this.leftPos + x, this.topPos + y, 0, 96, 16, 16, ARGB.white(0.2F));
                }
            });
            return;
        }

        if (!this.cardSelected) {
            for (int a = 0; a < this.cardChoices.size(); a++) {
                if (this.cardZoomOut[a] >= 1.0F) {
                    this.drawItemTooltips(g, this.cardX(a), this.cardChoices.get(a), mx, my);
                }
            }
        }
        int y = 60;
        if (!this.hasInk()) {
            this.drawWarning(g, y, Component.translatable("tile.researchtable.noink.0"), Component.translatable("tile.researchtable.noink.1"));
            y += 40;
        }
        if (this.table.getItem(1).isEmpty()) {
            this.drawWarning(g, y, Component.translatable("tile.researchtable.nopaper.0"));
        }
    }

    private void drawItemTooltips(GuiGraphicsExtractor g, float x, CardChoice choice, int mx, int my) {
        ItemStack[] items = choice.card.getRequiredItems();
        for (int a = 0; items != null && a < items.length; a++) {
            if (this.isHovering((int) (x - 9 * items.length + 18 * a), 136, 15, 15, mx, my)) {
                if (items[a] != null && !items[a].isEmpty()) {
                    g.setTooltipForNextFrame(this.font, items[a], mx, my);
                } else {
                    g.setTooltipForNextFrame(Component.translatable("tc.card.unknown"), mx, my);
                }
            }
        }
    }

    /** A tooltip that is always there, whatever else the mouse shows. */
    private void drawWarning(GuiGraphicsExtractor g, int y, Component... lines) {
        List<ClientTooltipComponent> text = new ArrayList<>();
        int width = 0;
        for (Component line : lines) {
            width = Math.max(width, this.font.width(line));
            text.add(ClientTooltipComponent.create(line.copy().withStyle(text.isEmpty() ? ChatFormatting.AQUA : ChatFormatting.GRAY).getVisualOrderText()));
        }
        g.nextStratum();
        g.tooltip(this.font, text, this.leftPos - width / 2 + 116, this.topPos + y, (screenWidth, screenHeight, tx, ty, w, h) -> new Vector2i(tx + 12, ty - 12), null);
    }

    // ------------------------------------------------------------------ mouse

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean theory = this.table.data != null;
        boolean handled = super.mouseClicked(event, doubleClick);
        if (!theory) {
            this.forEachAid((key, aid, x, y) -> {
                if (this.isHovering(x, y, 16, 16, event.x(), event.y()) && !this.selectedAids.remove(key)
                        && this.selectedAids.size() + 1 < this.dummyInspirationStart) {
                    this.selectedAids.add(key);
                }
            });
        } else if (this.table.data != null) {
            if (this.cardChoices.isEmpty()) {
                if (this.overPile(event.x(), event.y())) {
                    this.drawFromPile(this.table.data);
                }
            } else {
                for (int a = 0; a < this.cardChoices.size(); a++) {
                    if (this.cardZoomOut[a] >= 0.95 && !this.cardSelected && this.overCard(a, event.x(), event.y())) {
                        if (this.hasInk()) {
                            this.send(ContainerResearchTable.FIRST_CARD + a);
                        }
                        break;
                    }
                }
            }
        }
        return handled;
    }

    private void drawFromPile(ResearchTableData data) {
        this.cardSelected = false;
        this.cardHover = new float[3];
        this.cardZoomOut = new float[3];
        this.cardZoomIn = new float[3];
        this.cardActive = new boolean[] {true, true, true};
        int draw = ContainerResearchTable.DRAW_TWO;
        if (data.bonusDraws > 0) {
            draw = ContainerResearchTable.DRAW_THREE;
            data.bonusDraws--;
        }
        this.send(draw);
        this.cardChoices.clear();
    }
}
