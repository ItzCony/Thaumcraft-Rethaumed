package thaumcraft.client.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.capabilities.PlayerKnowledge.ResearchFlag;
import thaumcraft.api.capabilities.PlayerKnowledge;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;
import thaumcraft.api.research.ResearchEntry.Meta;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.common.lib.network.ResearchProgressPayload;
import thaumcraft.common.lib.network.ResearchSeenPayload;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 GuiResearchBrowser: the map of research, a tab per category. Drag to move, scroll to zoom.
 * The categories of addons have a column on the right, which scrolls when there are too many.
 */
public class GuiResearchBrowser extends Screen {
    private static final Identifier TEX = GuiUtil.texture("gui/gui_research_browser");
    private static final int BORDER = 16;
    private static final int CELL = 24;

    // kept while the player reads an entry, and until the next time the book is opened
    private static final Set<String> TC_CATEGORIES = Set.of("BASICS", "ALCHEMY", "AUROMANCY", "ARTIFICE", "INFUSION", "GOLEMANCY", "ELDRITCH");
    private static String category = "BASICS";
    /** How many tabs of addons are above the first one shown. */
    private static int tabScroll;
    private static double mapX = Double.NaN;
    private static double mapY;

    private float zoom = 1.0F;
    private int areaW;
    private int areaH;
    private int left;
    private int top;
    private int right;
    private int bottom;
    private final List<ResearchEntry> entries = new ArrayList<>();
    private final List<ResearchCategory> tabs = new ArrayList<>();
    private @Nullable ResearchEntry highlight;
    private @Nullable EditBox search;
    private final List<Found> found = new ArrayList<>();

    /** @param recipe set when it was found by what one of its recipes makes */
    private record Found(String name, ResearchEntry entry, @Nullable List<Identifier> recipe) {}

    public GuiResearchBrowser() {
        super(Component.translatable("item.thaumcraft.thaumonomicon"));
    }

    private Player player() {
        return this.minecraft.player;
    }

    @Override
    protected void init() {
        this.areaW = this.width - 2 * BORDER;
        this.areaH = this.height - 2 * BORDER;
        this.update();
        if (Double.isNaN(mapX)) {
            this.centre();
        }
        if (this.search != null) {
            this.openSearch(this.search.getValue());
        }
    }

    private void centre() {
        mapX = (this.left + this.right) / 2.0;
        mapY = (this.top + this.bottom) / 2.0;
    }

    /** What is visible changes with every research, so this runs again now and then. */
    private void update() {
        this.tabs.clear();
        for (ResearchCategory c : ResearchCategories.CATEGORIES.values()) {
            if (c.researchKey() == null || ThaumcraftCapabilities.knowsResearchStrict(this.player(), c.researchKey())) {
                this.tabs.add(c);
            }
        }
        this.entries.clear();
        this.left = this.top = Integer.MAX_VALUE;
        this.right = this.bottom = Integer.MIN_VALUE;
        for (ResearchEntry e : ResearchCategories.getResearch(this.player())) {
            if (!e.category().equals(category) || !this.isVisible(e)) {
                continue;
            }
            this.entries.add(e);
            this.left = Math.min(this.left, e.column() * CELL - this.areaW + 48);
            this.right = Math.max(this.right, e.column() * CELL - 24);
            this.top = Math.min(this.top, e.row() * CELL - this.areaH + 48);
            this.bottom = Math.max(this.bottom, e.row() * CELL - 24);
        }
        if (this.entries.isEmpty()) {
            this.left = this.top = this.right = this.bottom = 0;
        }
    }

    @Override
    public void tick() {
        if (this.player().tickCount % 10 == 0) {
            this.update();
        }
    }

    private boolean isVisible(ResearchEntry entry) {
        if (ThaumcraftCapabilities.getKnowledge(this.player()).isResearchKnown(entry.key())) {
            return true;
        }
        if (entry.hasMeta(Meta.HIDDEN) && (entry.parents().isEmpty() || !this.canUnlock(entry))) {
            return false;
        }
        for (String parent : entry.parents()) {
            ResearchEntry p = ResearchCategories.getResearch(this.player(), ResearchEntry.cleanKey(parent));
            if (p != null && !this.isVisible(p)) {
                return false;
            }
        }
        return true;
    }

    private boolean canUnlock(ResearchEntry entry) {
        return ResearchManager.doesPlayerHaveRequisites(this.player(), entry.key());
    }

    // ------------------------------------------------------------------------- drawing

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
        g.fill(0, 0, this.width, this.height, 0xFF000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        this.highlight = null;
        if (this.search == null) {
            this.drawMap(g, mx, my);
        }
        this.drawFrame(g);
        this.drawTabs(g, mx, my);
        super.extractRenderState(g, mx, my, a); // the search box
        if (this.search != null) {
            this.drawFound(g, mx, my);
        } else if (this.highlight != null) {
            g.setComponentTooltipForNextFrame(this.font, this.describe(this.highlight), mx + 3, my - 3);
        }
    }

    private void drawMap(GuiGraphicsExtractor g, int mx, int my) {
        mapX = Mth.clamp(mapX, Math.min(this.left, this.right) * this.zoom, Math.max(this.left, this.right) * this.zoom);
        mapY = Mth.clamp(mapY, Math.min(this.top, this.bottom) * this.zoom, Math.max(this.top, this.bottom) * this.zoom);
        int locX = Mth.floor(mapX);
        int locY = Mth.floor(mapY);

        g.pose().pushMatrix();
        g.pose().scale(1.0F / this.zoom);
        ResearchCategory c = ResearchCategories.CATEGORIES.get(category);
        int w = (int) (this.width * this.zoom);
        int h = (int) (this.height * this.zoom);
        g.blit(RenderPipelines.GUI_TEXTURED, c.background(), 0, 0, locX / 2.0F, locY / 2.0F, w, h, 256, 256);
        g.blit(RenderPipelines.GUI_TEXTURED, c.background2(), 0, 0, locX / 1.5F, locY / 1.5F, w, h, 256, 256);

        // the lines the player knows cover the others, and those to parents cover those to siblings
        for (int pass = 0; pass < 4; pass++) {
            for (ResearchEntry e : this.entries) {
                this.drawLines(g, e, pass, locX, locY);
            }
        }
        for (ResearchEntry e : this.entries) {
            int x = BORDER + e.column() * CELL - locX;
            int y = BORDER + e.row() * CELL - locY;
            if (x >= -CELL && y >= -CELL && x <= BORDER + this.areaW * this.zoom && y <= BORDER + this.areaH * this.zoom) {
                this.drawEntry(g, e, x, y);
                if (GuiUtil.inside(BORDER, BORDER, this.areaW, this.areaH, mx, my)
                        && GuiUtil.inside(x - 2, y - 2, 20, 20, mx * this.zoom, my * this.zoom)) {
                    this.highlight = e;
                }
            }
        }
        g.pose().popMatrix();
        g.nextStratum();
    }

    private void drawLines(GuiGraphicsExtractor g, ResearchEntry e, int pass, int locX, int locY) {
        boolean flipped = e.hasMeta(Meta.REVERSE);
        List<String> links = pass < 2 ? e.siblings() : e.parents();
        for (String link : links) {
            ResearchEntry other = ResearchCategories.getResearch(this.player(), ResearchEntry.cleanKey(link));
            if (other == null || link.startsWith("~") || !other.category().equals(category) || pass >= 2 && other.siblings().contains(e.key())) {
                continue;
            }
            boolean knows = ThaumcraftCapabilities.knowsResearchStrict(this.player(), link);
            if (knows != (pass % 2 == 1) || !knows && !this.isVisible(other)) {
                continue;
            }
            switch (pass) {
                case 0 -> this.drawLine(g, other, e, 0xFF303040, locX, locY, false, flipped);
                case 1 -> this.drawLine(g, other, e, 0xFF4D4D66, locX, locY, false, flipped);
                case 2 -> this.drawLine(g, e, other, 0xFF333333, locX, locY, true, flipped);
                default -> this.drawLine(g, e, other, 0xFF999999, locX, locY, true, flipped);
            }
        }
    }

    /** From one entry to another: first up or down, then a corner (a large one where it fits), then sideways. */
    private void drawLine(GuiGraphicsExtractor g, ResearchEntry e, ResearchEntry e2, int color, int locX, int locY, boolean arrow, boolean flipped) {
        ResearchEntry from = flipped ? e2 : e;
        ResearchEntry to = flipped ? e : e2;
        int xd = Math.abs(from.column() - to.column());
        int yd = Math.abs(from.row() - to.row());
        int xm = Integer.signum(to.column() - from.column());
        int ym = Integer.signum(to.row() - from.row());
        boolean big = xd > 1 && yd > 1;
        int xx = from.column() * CELL - 4 - locX + BORDER;
        int yy = from.row() * CELL - 4 - locY + BORDER;

        if (arrow) {
            int ax = e.column() * CELL - 8 - locX + BORDER;
            int ay = e.row() * CELL - 8 - locY + BORDER;
            int u;
            if (flipped) { // the line arrives sideways
                u = xm < 0 ? 160 : xm > 0 ? 128 : ym > 0 ? 64 : 96;
            } else {
                u = ym < 0 ? 64 : ym > 0 ? 96 : xm > 0 ? 160 : 128;
            }
            GuiUtil.rect(g, TEX, ax, ay, u, 112, 32, 32, color);
        }

        int v = 1;
        for (; v < yd - (big ? 1 : 0); v++) {
            GuiUtil.rect(g, TEX, xx, yy + ym * CELL * v, 0, 228, 24, 24, color);
        }
        if (xm != 0 && ym != 0) {
            int corner = ym > 0 ? (xm < 0 ? 0 : 1) : (xm < 0 ? 2 : 3);
            if (big) {
                GuiUtil.rect(g, TEX, xx - (xm < 0 ? CELL : 0), yy + ym * CELL * v - (ym < 0 ? CELL : 0), 48 * corner, 180, 48, 48, color);
            } else {
                GuiUtil.rect(g, TEX, xx, yy + ym * CELL * v, 48 + 24 * corner, 228, 24, 24, color);
            }
        }
        v += big ? 1 : 0;
        for (int i = big ? 2 : 1; i < xd; i++) {
            GuiUtil.rect(g, TEX, xx + xm * CELL * i, yy + ym * CELL * (yd == 0 ? 0 : v), 24, 228, 24, 24, color);
        }
    }

    private void drawEntry(GuiGraphicsExtractor g, ResearchEntry e, int x, int y) {
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(this.player());
        if (e.stages().stream().anyMatch(s -> s.warp() > 0)) {
            GuiUtil.forbidden(g, x + 8, y + 8);
        }
        boolean open = this.canUnlock(e);
        float light = 0.3F;
        if (ThaumcraftCapabilities.isResearchComplete(this.player(), e.key())) {
            light = 1.0F;
        } else if (open) {
            light = Mth.sin((float) (Util.getMillis() % 600L / 600.0 * Math.PI * 2.0)) * 0.25F + 0.75F;
        }
        int color = ARGB.colorFromFloat(1.0F, light, light, light);
        int hidden = e.hasMeta(Meta.HIDDEN) ? 32 : 0;
        if (e.hasMeta(Meta.ROUND)) {
            GuiUtil.rect(g, TEX, x - 8, y - 8, 144, 48 + hidden, 32, 32, color);
        } else {
            GuiUtil.rect(g, TEX, x - 8, y - 8, e.hasMeta(Meta.HEX) ? 112 : 80, 48 + hidden, 32, 32, color);
        }
        if (e.hasMeta(Meta.SPIKY)) {
            GuiUtil.rect(g, TEX, x - 8, y - 8, 176, 48 + hidden, 32, 32, color);
        }
        GuiUtil.researchIcon(g, e, x, y, !open);
        if (knowledge.hasResearchFlag(e.key(), ResearchFlag.RESEARCH)) {
            mark(g, x - 9, y - 9, 176, 0.5F, 0xFFFFFFFF);
        }
        if (knowledge.hasResearchFlag(e.key(), ResearchFlag.PAGE)) {
            mark(g, x - 9, y + 9, 208, 0.5F, 0xFFFFFFFF);
        }
    }

    /** The "new" stars. */
    private static void mark(GuiGraphicsExtractor g, int x, int y, int u, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale);
        GuiUtil.rect(g, TEX, 0, 0, u, 16, 32, 32, color);
        g.pose().popMatrix();
    }

    private void drawFrame(GuiGraphicsExtractor g) {
        for (int x = 16; x < this.width - 16; x += 64) {
            int w = Math.min(64, this.width - 16 - x);
            GuiUtil.rect(g, TEX, x, -2, 48, 13, w, 22);
            GuiUtil.rect(g, TEX, x, this.height - 20, 48, 13, w, 22);
        }
        for (int y = 16; y < this.height - 16; y += 64) {
            int h = Math.min(64, this.height - 16 - y);
            GuiUtil.rect(g, TEX, -2, y, 13, 48, 22, h);
            GuiUtil.rect(g, TEX, this.width - 20, y, 13, 48, 22, h);
        }
        GuiUtil.rect(g, TEX, -2, -2, 13, 13, 22, 22);
        GuiUtil.rect(g, TEX, -2, this.height - 20, 13, 13, 22, 22);
        GuiUtil.rect(g, TEX, this.width - 20, -2, 13, 13, 22, 22);
        GuiUtil.rect(g, TEX, this.width - 20, this.height - 20, 13, 13, 22, 22);
    }

    private static boolean isAddon(ResearchCategory c) {
        return !TC_CATEGORIES.contains(c.key());
    }

    /** Where the tab is, null when it is scrolled away. */
    private @Nullable ScreenPosition tabAt(ResearchCategory c) {
        int index = this.tabs.stream().filter(t -> isAddon(t) == isAddon(c)).toList().indexOf(c);
        if (!isAddon(c)) {
            return new ScreenPosition(1, 10 + (index + 1) * CELL);
        }
        int row = index - tabScroll;
        return row < 0 || row >= this.addonRows() ? null
                : new ScreenPosition(this.width - 17, 10 + (row + 1) * CELL + (this.maxTabScroll() > 0 ? this.areaH % CELL / 2 : 0));
    }

    private int addonRows() {
        return Math.max(1, (this.areaH - 28) / CELL);
    }

    private int maxTabScroll() {
        return Math.max(0, (int) this.tabs.stream().filter(GuiResearchBrowser::isAddon).count() - this.addonRows());
    }

    private void drawTabs(GuiGraphicsExtractor g, int mx, int my) {
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(this.player());
        for (ResearchCategory c : this.tabs) {
            ScreenPosition at = this.tabAt(c);
            if (at == null) {
                continue;
            }
            int x = at.x();
            int y = at.y();
            boolean hovered = GuiUtil.inside(x, y, 16, 16, mx, my);
            boolean selected = c.key().equals(category);
            GuiUtil.rect(g, TEX, x - 3, y - 3, 13, 13, 22, 22, selected ? 0xFF99FFFF : 0xFFFFFFFF);
            GuiUtil.full(g, c.icon(), x, y, 16, selected || hovered ? 0xFFFFFFFF : 0xCCA8A8A8);

            int total = 0;
            int known = 0;
            boolean newResearch = false;
            boolean newPage = false;
            for (ResearchEntry e : ResearchCategories.getResearch(this.player())) {
                if (!e.category().equals(c.key()) || e.hasMeta(Meta.AUTOUNLOCK)) {
                    continue;
                }
                total++;
                if (knowledge.isResearchKnown(e.key())) {
                    known++;
                    newResearch |= knowledge.hasResearchFlag(e.key(), ResearchFlag.RESEARCH);
                    newPage |= knowledge.hasResearchFlag(e.key(), ResearchFlag.PAGE);
                }
            }
            if (newResearch) mark(g, x - 2, y - 2, 176, 0.25F, 0xB3FFFFFF);
            if (newPage) mark(g, x - 2, y + 9, 208, 0.25F, 0xB3FFFFFF);
            if (hovered) {
                List<Component> tip = new ArrayList<>();
                tip.add(Component.translatable("tc.research_category." + c.key()).append(" (" + (total == 0 ? 0 : known * 100 / total) + "%)"));
                if (newResearch) tip.add(Component.translatable("tc.research.newresearch"));
                if (newPage) tip.add(Component.translatable("tc.research.newpage"));
                g.setComponentTooltipForNextFrame(this.font, tip, isAddon(c) ? x : 10, y + 12);
            }
        }
        if (this.maxTabScroll() > 0) {
            this.drawScroll(g, 20, 51, mx, my);
            this.drawScroll(g, this.areaH + 1, 71, mx, my);
        }
        boolean hovered = GuiUtil.inside(1, this.height - 17, 16, 16, mx, my);
        GuiUtil.rect(g, TEX, 1, this.height - 17, 160, 16, 16, 16, hovered ? 0xFFFFFFFF : 0xFFCCCCCC);
        if (hovered) {
            g.text(this.font, Component.translatable("tc.search"), 20, this.height - 13, 0xFFFFFFFF);
        }
    }

    private List<Component> describe(ResearchEntry e) {
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(this.player());
        List<Component> tip = new ArrayList<>();
        tip.add(e.getLocalizedName().copy().withStyle(ChatFormatting.GOLD));
        if (!this.canUnlock(e)) {
            tip.add(Component.translatable("tc.researchmissing").withStyle(ChatFormatting.RED));
            for (String parent : e.parentsStripped()) {
                if (!ThaumcraftCapabilities.knowsResearchStrict(this.player(), parent)) {
                    ResearchEntry p = ResearchCategories.getResearch(this.player(), ResearchEntry.cleanKey(parent));
                    tip.add(Component.literal(" - ").append(p == null ? Component.literal("?") : p.getLocalizedName()).withStyle(ChatFormatting.YELLOW));
                }
            }
        } else if (!ThaumcraftCapabilities.isResearchComplete(this.player(), e.key())) {
            int stage = knowledge.getResearchStage(e.key());
            tip.add(stage > 0
                    ? Component.translatable("tc.research.stage").append(" " + stage + "/" + e.stages().size()).withStyle(ChatFormatting.AQUA)
                    : Component.translatable("tc.research.begin").withStyle(ChatFormatting.GREEN));
        }
        if (knowledge.hasResearchFlag(e.key(), ResearchFlag.RESEARCH)) tip.add(Component.translatable("tc.research.newresearch"));
        if (knowledge.hasResearchFlag(e.key(), ResearchFlag.PAGE)) tip.add(Component.translatable("tc.research.newpage"));
        return tip;
    }

    // ------------------------------------------------------------------------- search

    private void openSearch(String text) {
        this.search = new EditBox(this.font, 20, 20, 89, 12, Component.translatable("tc.search"));
        this.search.setMaxLength(15);
        this.search.setResponder(this::find);
        this.clearWidgets();
        this.addRenderableWidget(this.search);
        this.setFocused(this.search);
        this.search.setValue(text);
        this.find(text);
    }

    private void closeSearch() {
        this.search = null;
        this.clearWidgets();
    }

    /** Every entry the player knows, by its name or by what its recipes make. */
    private void find(String text) {
        String s = text.toLowerCase(Locale.ROOT);
        this.found.clear();
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(this.player());
        for (ResearchEntry e : ResearchCategories.getResearch(this.player())) {
            if (!knowledge.isResearchKnown(e.key())) {
                continue;
            }
            String name = I18n.get(e.name());
            if (name.toLowerCase(Locale.ROOT).contains(s)) {
                this.found.add(new Found(name, e, null));
            }
            for (List<Identifier> group : BookRecipes.of(this.player(), e)) {
                for (Identifier id : group) {
                    String made = BookRecipes.output(id).getHoverName().getString();
                    if (made.toLowerCase(Locale.ROOT).contains(s) && this.found.stream().noneMatch(f -> f.name.equals(made) && f.recipe != null)) {
                        this.found.add(new Found(made, e, List.of(id)));
                    }
                }
            }
        }
        this.found.sort(Comparator.comparing(Found::name));
    }

    private void drawFound(GuiGraphicsExtractor g, int mx, int my) {
        for (int i = 0; i < this.found.size(); i++) {
            Found f = this.found.get(i);
            int y = 32 + i * 10;
            if (y + 20 > this.areaH) {
                g.text(this.font, Component.translatable("tc.search.more"), 22, y + 2, 0xFFAAAAAA);
                return;
            }
            boolean hovered = GuiUtil.inside(22, y, this.areaW - 4, 10, mx, my);
            if (f.recipe != null) {
                mark(g, 22, y + 1, 224, 0.5F, 0xFFFFFFFF);
            }
            g.text(this.font, f.name, 32, y + 2, hovered ? 0xFFFFFFFF : f.recipe == null ? 0xFFDDDDDD : 0xFFAAAADD);
        }
    }

    private void drawScroll(GuiGraphicsExtractor g, int y, int u, int mx, int my) {
        GuiUtil.rect(g, TEX, this.width - 14, y, u, 55, 10, 11, GuiUtil.inside(this.width - 14, y, 10, 11, mx, my) ? 0xFFFFFFFF : 0xFFB3B3B3);
    }

    // ------------------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        for (ResearchCategory c : this.tabs) {
            ScreenPosition at = this.tabAt(c);
            if (at != null && GuiUtil.inside(at.x(), at.y(), 16, 16, mx, my)) {
                this.select(c.key());
                return true;
            }
        }
        for (int way : new int[] {-1, 1}) {
            if (this.maxTabScroll() > 0 && GuiUtil.inside(this.width - 14, way < 0 ? 20 : this.areaH + 1, 10, 11, mx, my)) {
                tabScroll = Mth.clamp(tabScroll + way, 0, this.maxTabScroll());
                return true;
            }
        }
        if (GuiUtil.inside(1, this.height - 17, 16, 16, mx, my)) {
            GuiUtil.play(ModSounds.CLACK.get(), 0.4F, 1.0F);
            if (this.search == null) {
                this.openSearch("");
            } else {
                this.closeSearch();
            }
            return true;
        }
        if (this.search != null) {
            int row = (int) Math.floor((my - 32) / 10);
            if (mx > 22 && row >= 0 && row < this.found.size() && 32 + row * 10 + 20 <= this.areaH) {
                Found f = this.found.get(row);
                this.minecraft.setScreen(new GuiResearchPage(f.entry, f.recipe));
                return true;
            }
        } else if (this.highlight != null) {
            this.open(this.highlight);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void select(String key) {
        GuiUtil.play(ModSounds.CLACK.get(), 0.4F, 1.0F);
        this.closeSearch();
        category = key;
        this.update();
        this.centre();
    }

    private void open(ResearchEntry e) {
        PlayerKnowledge knowledge = ThaumcraftCapabilities.getKnowledge(this.player());
        if (!knowledge.isResearchKnown(e.key())) {
            if (!this.canUnlock(e)) {
                return;
            }
            ClientPacketDistributor.sendToServer(new ResearchProgressPayload(e.key()));
        } else {
            for (ResearchFlag flag : ResearchFlag.values()) {
                knowledge.clearResearchFlag(e.key(), flag);
            }
            ClientPacketDistributor.sendToServer(new ResearchSeenPayload(e.key()));
        }
        this.minecraft.setScreen(new GuiResearchPage(e, null));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.search == null) {
            mapX -= dx * this.zoom;
            mapY -= dy * this.zoom;
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        this.zoom = Mth.clamp(this.zoom - (float) Math.signum(scrollY) * 0.25F, 1.0F, 2.0F);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.search == null && this.minecraft.options.keyInventory.matches(event)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
