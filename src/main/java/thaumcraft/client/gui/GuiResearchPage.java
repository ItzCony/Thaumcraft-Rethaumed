package thaumcraft.client.gui;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.function.IntConsumer;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.capabilities.PlayerKnowledge;
import thaumcraft.api.capabilities.PlayerKnowledge.KnowledgeType;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.crafting.ArcaneRecipe;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.api.research.ItemRef;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategory;
import thaumcraft.api.research.ResearchEntry;
import thaumcraft.common.items.resources.ItemCrystalEssence;
import thaumcraft.common.lib.crafting.DustTriggerMultiblock;
import thaumcraft.common.lib.crafting.RecipeMagicDust;
import thaumcraft.common.lib.network.ResearchProgressPayload;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.init.ModItems;
import thaumcraft.init.ModSounds;

/** Port of 1.12.2 GuiResearchPage: an open entry, its requirements, recipes, and the lists of aspects and knowledge. */
public class GuiResearchPage extends Screen {
    private static final Identifier BOOK = GuiUtil.texture("gui/gui_researchbook");
    private static final Identifier OVERLAY = GuiUtil.texture("gui/gui_researchbook_overlay");
    private static final Identifier PAPER = GuiUtil.texture("gui/paper");
    private static final Identifier ASPECT_BACK = GuiUtil.texture("aspects/_back");
    private static final Identifier UNKNOWN = GuiUtil.texture("aspects/_unknown");
    private static final int PANE_W = 256;
    private static final int PANE_H = 181;
    private static final int PAGE_W = 140;
    private static final int PAGE_H = 210;
    private static final int LINE = 9;
    private static final int INK = 0xFF505050;
    private static final Image LINE_IMAGE = new Image(BOOK, 24, 184, 95, 6, 1.0F);
    private static final Image DIVIDER = new Image(BOOK, 28, 192, 140, 6, 1.0F);

    /** What is on the sheet of paper over the book. */
    private enum Sheet { NONE, RECIPE, ASPECTS, KNOWLEDGE }

    private record Image(Identifier texture, int u, int v, int w, int h, float scale) {
        int shownH() {
            return (int) (this.h * this.scale);
        }

        /** {@code ns:path:u:v:w:h:scale} */
        static @Nullable Image parse(String s) {
            String[] p = s.split(":");
            if (p.length != 7) {
                return null;
            }
            Image image = new Image(Identifier.fromNamespaceAndPath(p[0], p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]),
                    Integer.parseInt(p[4]), Integer.parseInt(p[5]), Float.parseFloat(p[6]));
            return image.shownH() <= 208 && image.w * image.scale <= PAGE_W ? image : null;
        }
    }

    /** A clickable part of the last frame. */
    private record Spot(int x, int y, int w, int h, Runnable action) {}

    private final ResearchEntry entry;
    private int stage;
    private boolean complete;
    /** "Complete" was pressed and the server has not answered yet. */
    private boolean hold;
    private final List<List<Object>> pages = new ArrayList<>();
    private List<List<Identifier>> bookmarks = List.of();
    private int page;
    private Sheet sheet = Sheet.NONE;
    private @Nullable List<Identifier> shown;
    private int recipePage;
    private int aspectsPage;
    private boolean slices;
    private final Deque<List<Identifier>> history = new ArrayDeque<>();
    private final List<Spot> spots = new ArrayList<>();
    private List<Component> tip = List.of();

    public GuiResearchPage(ResearchEntry entry, @Nullable List<Identifier> recipe) {
        super(entry.getLocalizedName());
        this.entry = entry;
        if (recipe != null) {
            this.shown = recipe;
            this.sheet = Sheet.RECIPE;
        }
    }

    private Player player() {
        return this.minecraft.player;
    }

    private PlayerKnowledge knowledge() {
        return ThaumcraftCapabilities.getKnowledge(this.player());
    }

    private boolean isKnowledgeEntry() {
        return this.entry.key().equals("KNOWLEDGETYPES");
    }

    @Override
    protected void init() {
        this.parse();
    }

    @Override
    public void tick() {
        // the server moves the research on
        if (BookRecipes.stage(this.player(), this.entry) != this.stage
                || ThaumcraftCapabilities.isResearchComplete(this.player(), this.entry.key()) != this.complete) {
            this.hold = false;
            this.page = 0;
            this.parse();
        }
    }

    // ------------------------------------------------------------------------- text to pages

    private ResearchEntry.@Nullable Stage current() {
        return this.entry.stages().isEmpty() ? null : this.entry.stages().get(this.stage);
    }

    private void parse() {
        this.complete = ThaumcraftCapabilities.isResearchComplete(this.player(), this.entry.key());
        this.stage = BookRecipes.stage(this.player(), this.entry);
        this.bookmarks = BookRecipes.of(this.player(), this.entry);
        this.pages.clear();
        ResearchEntry.Stage current = this.current();
        if (current == null) {
            return;
        }

        StringBuilder text = new StringBuilder(I18n.get(current.text()));
        if (this.complete) {
            int n = 0;
            for (ResearchEntry.Addendum a : this.entry.addenda()) {
                if (a.requiredResearch().stream().allMatch(r -> ThaumcraftCapabilities.knowsResearchStrict(this.player(), r))) {
                    text.append("<PAGE>").append(I18n.get("tc.addendumtext", ++n)).append("<BR>").append(I18n.get(a.text()));
                }
            }
        }

        float room = 182; // the title takes the rest
        if (this.isKnowledgeEntry()) {
            room -= 2 + 12;
            for (KnowledgeType type : KnowledgeType.values()) {
                if (ResearchCategories.CATEGORIES.keySet().stream().anyMatch(c -> this.knowledge().getKnowledgeRaw(type, c) > 0)) {
                    room -= 20;
                }
            }
        }
        if (!this.complete) {
            int rows = (current.requiredCraft().isEmpty() ? 0 : 1) + (current.requiredItems().isEmpty() ? 0 : 1)
                    + (current.requiredKnowledge().isEmpty() ? 0 : 1) + (current.requiredResearch().isEmpty() ? 0 : 1);
            room -= rows * 18 + 15;
        }

        List<Object> out = new ArrayList<>();
        for (String token : text.toString().split("(?=<[A-Z/])|(?<=>)")) {
            switch (token) {
                case "<BR>", "<BR/>" -> {
                    out.add(0.66F * LINE);
                    room -= 0.66F * LINE;
                }
                case "<PAGE>", "<PAGE/>" -> {
                    this.pages.add(out);
                    out = new ArrayList<>();
                    room = PAGE_H;
                }
                case "</IMG>" -> {}
                default -> {
                    List<Object> parts = new ArrayList<>();
                    if (token.startsWith("<LINE")) {
                        parts.add(LINE_IMAGE);
                    } else if (token.startsWith("<DIV")) {
                        parts.add(DIVIDER);
                    } else if (token.matches("\\S+:\\S+\\.png(:[\\d.]+){5}")) {
                        Image image = Image.parse(token);
                        if (image != null) parts.add(image);
                    } else if (!token.equals("<IMG>") && !token.isBlank()) {
                        parts.addAll(this.font.split(Component.literal(token.strip()), PAGE_W));
                    }
                    for (Object part : parts) {
                        float h = part instanceof Image image ? image.shownH() + 2 : LINE;
                        if (room < h && !out.isEmpty()) {
                            this.pages.add(out);
                            out = new ArrayList<>();
                            room = PAGE_H;
                        }
                        out.add(part);
                        room -= h;
                    }
                }
            }
        }
        if (!out.isEmpty()) {
            this.pages.add(out);
        }
    }

    // ------------------------------------------------------------------------- drawing

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        this.spots.clear();
        this.tip = List.of();
        int x = (this.width - PANE_W) / 2;
        int top = (this.height - PANE_H) / 2;

        g.pose().pushMatrix();
        g.pose().translate((this.width - PANE_W * 1.3F) / 2.0F, (this.height - PANE_H * 1.3F) / 2.0F);
        g.pose().scale(1.3F);
        GuiUtil.rect(g, BOOK, 0, 0, 0, 0, PANE_W, PANE_H);
        g.pose().popMatrix();

        for (int side = 0; side < 2 && this.page + side < this.pages.size(); side++) {
            this.drawPage(g, this.pages.get(this.page + side), side, x, top - 10, this.page + side == 0);
        }

        if (ThaumcraftCapabilities.isResearchComplete(this.player(), "FIRSTSTEPS")) {
            this.drawTab(g, x, top + 9, 76, "tc.aspect.name", Sheet.ASPECTS, mx, my);
        }
        if (ThaumcraftCapabilities.isResearchComplete(this.player(), "KNOWLEDGETYPES")) {
            if (this.isKnowledgeEntry()) {
                if (this.page == 0) {
                    this.drawKnowledge(g, x, top - 16 + PAGE_H, true, mx, my);
                }
            } else {
                this.drawTab(g, x, top + 32, 44, "tc.knowledge.name", Sheet.KNOWLEDGE, mx, my);
            }
        }
        this.drawBookmarks(g, x, top - 8, mx, my);
        ResearchEntry.Stage current = this.current();
        if (current != null && !this.complete) {
            if (this.page == 0) {
                this.drawRequirements(g, x, top - 16 + PAGE_H, current, mx, my);
            }
            if (current.warp() > 0) {
                String level = I18n.get("tc.forbidden.level." + Math.min(5, current.warp()));
                GuiUtil.forbidden(g, x - 57, top - 8);
                GuiUtil.text(g, level, x - 56, top - 11, 1.0F, 0xFFAA99FF, true, false);
                this.popup(x - 67, top - 18, 20, 20, mx, my, Component.literal(I18n.get("tc.warp.warn").replace("%n", level)));
            }
        }

        if (this.sheet == Sheet.NONE) {
            if (this.page > 0) {
                GuiUtil.bobbing(g, BOOK, x - 16, top + 190, 0, 184, 12, 8);
                this.spot(x - 17, top + 189, 14, 10, () -> this.turn(-2));
            }
            if (this.page + 2 < this.pages.size()) {
                GuiUtil.bobbing(g, BOOK, x + 262, top + 190, 12, 184, 12, 8);
                this.spot(x + 261, top + 189, 14, 10, () -> this.turn(2));
            }
        } else {
            g.nextStratum();
            this.drawSheet(g, mx, my);
        }
        if (!this.history.isEmpty()) {
            GuiUtil.bobbing(g, BOOK, x + 118, top + 190, 38, 202, 20, 12);
            this.popup(x + 118, top + 190, 20, 12, mx, my, Component.translatable("recipe.return"));
            this.spot(x + 118, top + 190, 20, 12, this::back);
        }
        if (!this.tip.isEmpty()) {
            g.setComponentTooltipForNextFrame(this.font, this.tip, mx, my);
        }
    }

    private void drawPage(GuiGraphicsExtractor g, List<Object> page, int side, int x, int top, boolean title) {
        float y = top;
        if (title) {
            GuiUtil.rect(g, BOOK, x + 4, top - 7, 24, 184, 96, 4);
            GuiUtil.rect(g, BOOK, x + 4, top + 10, 24, 184, 96, 4);
            String name = this.title.getString();
            float scale = Math.min(1.0F, (float) PAGE_W / this.font.width(name));
            GuiUtil.text(g, name, x - 15 + PAGE_W / 2.0F, top + (1.0F - scale) * 4.0F, scale, 0xFF202020, true, false);
            y += 28;
        }
        int left = x - 15 + side * 152;
        for (Object part : page) {
            switch (part) {
                case Float gap -> y += gap;
                case FormattedCharSequence line -> {
                    g.text(this.font, line, left, (int) y - 6, 0xFF000000, false);
                    y += LINE;
                }
                case Image image -> {
                    g.pose().pushMatrix();
                    g.pose().translate(left + (PAGE_W - (int) (image.w * image.scale)) / 2.0F, (int) y - 5);
                    g.pose().scale(image.scale);
                    GuiUtil.rect(g, image.texture, 0, 0, image.u, image.v, image.w, image.h);
                    g.pose().popMatrix();
                    y += image.shownH() + 2;
                }
                default -> throw new IllegalStateException();
            }
        }
    }

    private void drawTab(GuiGraphicsExtractor g, int x, int y, int u, String name, Sheet opens, int mx, int my) {
        int in = GuiUtil.inside(x - 48, y, 25, 16, mx, my) ? 0 : 3;
        GuiUtil.rect(g, BOOK, x - 48 + in, y, u, 232, 24 - in, 16);
        GuiUtil.rect(g, BOOK, x - 28, y, 100, 232, 4, 16);
        this.popup(x - 48, y, 25, 16, mx, my, Component.translatable(name));
        this.spot(x - 48, y, 25, 16, () -> this.show(this.sheet == opens ? Sheet.NONE : opens, null));
    }

    private void drawBookmarks(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        if (this.bookmarks.isEmpty()) {
            return;
        }
        int space = Math.min(25, 200 / this.bookmarks.size());
        Random rand = new Random(this.entry.key().hashCode() + this.stage * 50L); // each stands out a little differently
        for (List<Identifier> group : this.bookmarks) {
            int sh = rand.nextInt(3);
            int le = rand.nextInt(3) + (GuiUtil.inside(x + 280, y - 1, 30, 16, mx, my) ? 0 : 3);
            int color = group.equals(this.shown) ? 0xFFFF8080 : GuiUtil.WHITE;
            GuiUtil.rect(g, BOOK, x + 280 + sh, y - 1, 120 + le, 232, 28, 16, color);
            GuiUtil.rect(g, BOOK, x + 280 + sh, y - 1, 116, 232, 4, 16, color);
            Identifier id = group.get(GuiUtil.cycle(group.size(), 0));
            if (BookRecipes.get(id) instanceof DustTriggerMultiblock structure) {
                this.drawStructure(g, structure, x + 295 + sh - le, y + 7, 0.35F, Integer.MAX_VALUE);
            } else {
                g.fakeItem(BookRecipes.output(id), x + 287 + sh - le, y - 1);
                this.itemTip(BookRecipes.output(id), x + 287 + sh - le, y - 1, mx, my);
            }
            this.spot(x + 280, y - 1, 30, 16, () -> {
                boolean close = group.equals(this.shown);
                this.show(close ? Sheet.NONE : Sheet.RECIPE, close ? null : group);
            });
            y += space;
        }
    }

    // ---- what the stage asks for, from the bottom of the left page up

    private void drawRequirements(GuiGraphicsExtractor g, int x, int y, ResearchEntry.Stage need, int mx, int my) {
        if (!need.requiredResearch().isEmpty()) {
            y -= 18;
            this.needRow(g, x, y, 232, "tc.need.research", mx, my);
            int step = step(need.requiredResearch().size());
            for (int i = 0; i < need.requiredResearch().size(); i++) {
                this.drawNeededResearch(g, need.requiredResearch().get(i), x + 9 + i * step, y, mx, my);
            }
        }
        if (!need.requiredItems().isEmpty()) {
            y -= 18;
            this.needRow(g, x, y, 216, "tc.need.obtain", mx, my);
            int step = step(need.requiredItems().size());
            for (int i = 0; i < need.requiredItems().size(); i++) {
                SizedIngredient item = need.requiredItems().get(i);
                this.stack(g, BookRecipes.stacks(item.ingredient()), item.count(), i, x + 9 + i * step, y, mx, my, true);
                this.tick(g, x + 9 + i * step, y, ResearchManager.hasItem(this.player(), item));
            }
        }
        if (!need.requiredCraft().isEmpty()) {
            y -= 18;
            this.needRow(g, x, y, 200, "tc.need.craft", mx, my);
            int step = step(need.requiredCraft().size());
            for (int i = 0; i < need.requiredCraft().size(); i++) {
                String ref = need.requiredCraft().get(i);
                this.stack(g, ItemRef.stacks(ref), 1, i, x + 9 + i * step, y, mx, my, true);
                this.tick(g, x + 9 + i * step, y, ResearchManager.hasCrafted(this.player(), ref));
            }
        }
        if (!need.requiredKnowledge().isEmpty()) {
            y -= 18;
            this.needRow(g, x, y, 184, "tc.need.know", mx, my);
            int step = step(need.requiredKnowledge().size());
            for (int i = 0; i < need.requiredKnowledge().size(); i++) {
                ResearchEntry.Knowledge k = need.requiredKnowledge().get(i);
                boolean has = ResearchManager.hasKnowledge(this.player(), k);
                int kx = x + 9 + i * step;
                drawKnowledgeIcon(g, k.type(), k.category(), kx, y);
                String amount = Integer.toString(k.amount());
                GuiUtil.text(g, amount, kx + 16 - this.font.width(amount) / 2.0F, y + 12, 0.5F, has ? GuiUtil.WHITE : 0xFFFF5555, false, true);
                this.tick(g, kx, y, has);
                this.popup(kx, y, 16, 16, mx, my, knowledgeName(k.type(), k.category()));
            }
        }
        y -= 12;
        GuiUtil.rect(g, BOOK, x + 4, y - 2, 24, 184, 96, 8);
        if (this.hold) {
            GuiUtil.text(g, I18n.get("tc.stage.hold"), x + 52, y - 4, 1.0F, GuiUtil.WHITE, true, true);
        } else if (ResearchManager.hasRequirements(this.player(), need)) {
            boolean hovered = GuiUtil.inside(x + 20, y - 6, 64, 12, mx, my);
            GuiUtil.rect(g, BOOK, x + 20, y - 6, 84, 216, 64, 12, hovered ? GuiUtil.WHITE : 0xFFCCCCE6);
            GuiUtil.text(g, I18n.get("tc.stage.complete"), x + 52, y - 4, 1.0F, GuiUtil.WHITE, true, true);
            this.spot(x + 20, y - 6, 64, 12, () -> {
                this.hold = true;
                ClientPacketDistributor.sendToServer(new ResearchProgressPayload(this.entry.key()));
                GuiUtil.play(ModSounds.WRITE.get(), 0.66F, 1.0F);
            });
        }
    }

    private static int step(int size) {
        return size > 6 ? 110 / size : 18;
    }

    private void needRow(GuiGraphicsExtractor g, int x, int y, int v, String name, int mx, int my) {
        GuiUtil.rect(g, BOOK, x - 12, y - 1, 200, v, 56, 16, 0x40FFFFFF);
        this.popup(x - 15, y, 16, 16, mx, my, Component.translatable(name));
    }

    private void tick(GuiGraphicsExtractor g, int x, int y, boolean done) {
        if (done) {
            g.nextStratum();
            GuiUtil.rect(g, BOOK, x + 8, y, 159, 207, 10, 10);
        }
    }

    private void drawNeededResearch(GuiGraphicsExtractor g, String key, int x, int y, int mx, int my) {
        Aspect aspect = key.startsWith("!") ? Aspect.getAspect(key.substring(1)) : null;
        ResearchEntry other = ResearchCategories.getResearch(this.player(), ResearchEntry.cleanKey(key));
        Component name = Component.translatable("research." + key + ".text");
        if (aspect != null) {
            GuiUtil.aspect(g, aspect, x, y, 0);
            name = Component.literal(aspect.getName());
        } else if (other != null) {
            GuiUtil.researchIcon(g, other, x, y, false);
            name = other.getLocalizedName();
        } else {
            String icon = key.startsWith("m_") ? "research/rd_map" : key.startsWith("c_") ? "research/rd_chest"
                    : key.startsWith("f_") ? "research/rd_flask" : "aspects/_unknown";
            GuiUtil.full(g, GuiUtil.texture(icon), x, y, 16, icon.startsWith("aspects") ? 0xFF80BFFF : GuiUtil.WHITE);
        }
        this.tick(g, x, y, ThaumcraftCapabilities.knowsResearchStrict(this.player(), key));
        this.popup(x, y, 16, 16, mx, my, name);
    }

    // ---- knowledge

    static Component knowledgeName(KnowledgeType type, String category) {
        return Component.translatable("tc.type." + type.name().toLowerCase(Locale.ROOT)).append(": ")
                .append(Component.translatable("tc.research_category." + category));
    }

    static void drawKnowledgeIcon(GuiGraphicsExtractor g, KnowledgeType type, String category, int x, int y) {
        GuiUtil.full(g, GuiUtil.texture("research/knowledge_" + type.name().toLowerCase(Locale.ROOT)), x, y, 16, GuiUtil.WHITE);
        ResearchCategory c = ResearchCategories.CATEGORIES.get(category);
        if (c != null) {
            GuiUtil.full(g, c.icon(), x + 3, y + 3, 10, 0xBFFFFFFF);
        }
    }

    private void drawKnowledge(GuiGraphicsExtractor g, int x, int y, boolean inPage, int mx, int my) {
        y -= 18;
        int across = inPage ? 18 : 164 / ResearchCategories.CATEGORIES.size();
        int down = inPage ? 20 : 28;
        int rows = 0;
        for (KnowledgeType type : KnowledgeType.values()) {
            int column = 0;
            for (String category : ResearchCategories.CATEGORIES.keySet()) {
                int raw = this.knowledge().getKnowledgeRaw(type, category);
                if (raw == 0) {
                    continue;
                }
                int kx = x - 10 + across * column++;
                int ky = y - rows * down;
                drawKnowledgeIcon(g, type, category, kx, ky);
                String amount = Integer.toString(raw / type.progression);
                g.text(this.font, amount, kx + 16 - this.font.width(amount), ky + 8, GuiUtil.WHITE, true);
                int part = raw % type.progression;
                if (part > 0) {
                    int filled = part * 16 / type.progression;
                    GuiUtil.rect(g, BOOK, kx, ky + 17, 0, 232, filled, 2, 0xBFFFFFFF);
                    GuiUtil.rect(g, BOOK, kx + filled, ky + 17, filled, 234, 16 - filled, 2, 0xBFFFFFFF);
                }
                this.popup(kx, ky, 16, 16, mx, my, knowledgeName(type, category));
            }
            if (column > 0) {
                rows++;
            }
        }
        if (inPage && rows > 0) {
            GuiUtil.rect(g, BOOK, x + 4, y - rows * down + 12, 24, 184, 96, 8);
        }
    }

    // ---- the sheet of paper

    private void drawSheet(GuiGraphicsExtractor g, int mx, int my) {
        int x = (this.width - 256) / 2;
        int y = (this.height - 256) / 2;
        if (GuiUtil.inside(x, y, 255, 255, mx, my)) {
            this.tip = List.of(); // what lies under the sheet
            this.spots.removeIf(s -> s.x >= x && s.x + s.w <= x + 255);
        }
        GuiUtil.rect(g, PAPER, x, y, 0, 0, 255, 255);
        g.nextStratum();
        switch (this.sheet) {
            case ASPECTS -> this.drawAspects(g, x + 60, y + 24, mx, my);
            case KNOWLEDGE -> this.drawKnowledge(g, x + 60, (this.height - PANE_H) / 2 + 75, false, mx, my);
            case RECIPE -> {
                List<Identifier> group = this.shown;
                if (group == null || group.isEmpty()) {
                    return;
                }
                this.recipePage = Math.clamp(this.recipePage, 0, group.size() - 1);
                this.drawRecipe(g, BookRecipes.get(group.get(this.recipePage)), BookRecipes.output(group.get(this.recipePage)), x + 128, y + 128, mx, my);
                this.arrows(g, x + 40, x + 204, y + 232, this.recipePage, group.size(), d -> this.recipePage += d);
            }
            case NONE -> {}
        }
    }

    private void arrows(GuiGraphicsExtractor g, int left, int right, int y, int now, int size, IntConsumer turn) {
        if (now > 0) {
            GuiUtil.bobbing(g, BOOK, left, y, 0, 184, 12, 8);
            this.spot(left - 1, y - 3, 14, 14, () -> this.page(turn, -1));
        }
        if (now < size - 1) {
            GuiUtil.bobbing(g, BOOK, right, y, 12, 184, 12, 8);
            this.spot(right - 1, y - 3, 14, 14, () -> this.page(turn, 1));
        }
    }

    private void page(IntConsumer turn, int by) {
        turn.accept(by);
        GuiUtil.play(ModSounds.PAGE.get(), 0.7F, 0.9F);
    }

    private void drawAspects(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        AspectList known = new AspectList();
        for (Aspect a : Aspect.aspects.values()) {
            if (this.knows(a)) {
                known.add(a, 1);
            }
        }
        Aspect[] sorted = known.getAspectsSortedByName();
        int size = Mth.positiveCeilDiv(sorted.length, 5);
        this.aspectsPage = Math.clamp(this.aspectsPage, 0, Math.max(0, size - 1));
        for (int i = 0; i < 5 && this.aspectsPage * 5 + i < sorted.length; i++) {
            Aspect a = sorted[this.aspectsPage * 5 + i];
            int ay = y + i * 40;
            if (GuiUtil.inside(x, ay, 40, 40, mx, my)) {
                GuiUtil.full(g, ASPECT_BACK, x - 2, ay - 2, 32, 0x80FFFFFF);
                this.tip = GuiUtil.aspectTip(a);
            }
            this.drawAspect(g, a, x + 2, ay + 2, 1.5F, x + 16, ay + 29);
            Aspect[] parts = a.getComponents();
            if (parts == null) {
                g.text(this.font, Component.translatable("tc.aspect.primal"), x + 54, ay + 12, 0xFF777777, false);
                continue;
            }
            this.drawAspect(g, parts[0], x + 60, ay + 4, 1.25F, x + 72, ay + 29);
            this.drawAspect(g, parts[1], x + 102, ay + 4, 1.25F, x + 114, ay + 29);
            g.text(this.font, "=", x + 41, ay + 12, 0xFF999999, false);
            g.text(this.font, "+", x + 89, ay + 12, 0xFF999999, false);
        }
        this.arrows(g, x - 20, x + 144, y + 208, this.aspectsPage, size, d -> this.aspectsPage += d);
    }

    private boolean knows(Aspect a) {
        return this.knowledge().isResearchKnown("!" + a.getTag());
    }

    private void drawAspect(GuiGraphicsExtractor g, Aspect a, int x, int y, float scale, int textX, int textY) {
        boolean known = this.knows(a);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale);
        if (known) {
            GuiUtil.aspect(g, a, 0, 0, 0);
        } else {
            GuiUtil.full(g, UNKNOWN, 0, 0, 16, 0xFFCCCCCC);
        }
        g.pose().popMatrix();
        if (known) {
            GuiUtil.text(g, a.getName(), textX, textY, 0.5F, INK, true, false);
        }
    }

    // ------------------------------------------------------------------------- recipes, around the middle of the sheet

    private void drawRecipe(GuiGraphicsExtractor g, @Nullable Object recipe, ItemStack output, int x, int y, int mx, int my) {
        switch (recipe) {
            case ArcaneRecipe r -> this.drawArcane(g, r, output, x, y, mx, my);
            case CrucibleRecipe r -> this.drawCrucible(g, r, output, x, y, mx, my);
            case InfusionRecipe r -> this.drawInfusion(g, r, output, x, y, mx, my);
            case CraftingRecipe r -> {
                this.overlay(g, x - 52, y - 52, 60, 15, 51, 52, GuiUtil.WHITE);
                this.overlay(g, x - 16, y - 92, 20, 3, 16, 16, GuiUtil.WHITE);
                this.drawGrid(g, r, x, y, "recipe.type.workbench", "recipe.type.workbenchshapeless", mx, my);
                this.stack(g, List.of(output), output.getCount(), 0, x - 8, y - 84, mx, my, false);
            }
            case DustTriggerMultiblock r -> {
                this.heading(g, "recipe.type.construct", x, y);
                int layers = r.blueprint().length;
                this.drawStructure(g, r, x, y, 2.0F, this.slices ? GuiUtil.cycle(layers, 0) + 1 : layers);
                this.drawParts(g, r, x, y, mx, my);
                boolean hovered = GuiUtil.inside(x + 80, y + 100, 8, 8, mx, my);
                GuiUtil.rect(g, BOOK, x + 80, y + 100, this.slices ? 168 : 160, 224, 8, 8, hovered ? GuiUtil.WHITE : 0xBFFFFFFF);
                this.spot(x + 80, y + 100, 8, 8, () -> {
                    this.slices = !this.slices;
                    GuiUtil.play(ModSounds.CLACK.get(), 0.66F, 1.0F);
                });
            }
            case null, default -> {}
        }
    }

    private void heading(GuiGraphicsExtractor g, String key, int x, int y) {
        GuiUtil.text(g, I18n.get(key), x, y - 104, 1.0F, INK, true, false);
    }

    /** A piece of the overlay at double size. */
    private void overlay(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(2.0F);
        GuiUtil.rect(g, OVERLAY, 0, 0, u, v, w, h, color);
        g.pose().popMatrix();
    }

    private void drawGrid(GuiGraphicsExtractor g, CraftingRecipe r, int x, int y, String shaped, String shapeless, int mx, int my) {
        this.heading(g, r instanceof ShapedRecipe ? shaped : shapeless, x, y);
        if (r instanceof ShapedRecipe s) {
            for (int i = 0; i < s.getIngredients().size(); i++) {
                Optional<Ingredient> in = s.getIngredients().get(i);
                if (in.isPresent()) {
                    this.stack(g, BookRecipes.stacks(in.get()), 1, i, x - 40 + i % s.getWidth() * 32, y - 40 + i / s.getWidth() * 32, mx, my, true);
                }
            }
            return;
        }
        List<List<ItemStack>> in = r instanceof RecipeMagicDust ? RecipeMagicDust.shownIngredients()
                : r.placementInfo().ingredients().stream().map(BookRecipes::stacks).toList();
        for (int i = 0; i < in.size(); i++) {
            this.stack(g, in.get(i), 1, i, x - 40 + i % 3 * 32, y - 40 + i / 3 * 32, mx, my, true);
        }
    }

    private void drawArcane(GuiGraphicsExtractor g, ArcaneRecipe r, ItemStack output, int x, int y, int mx, int my) {
        this.overlay(g, x - 52, y - 52, 112, 15, 52, 52, GuiUtil.WHITE);
        this.overlay(g, x - 16, y - 92, 20, 3, 16, 16, GuiUtil.WHITE);
        this.overlay(g, x - 12, y + 80, 68, 76, 12, 12, 0x66FFFFFF);
        GuiUtil.text(g, Integer.toString(r.vis()), x, y + 90, 1.0F, INK, true, false);
        this.popup(x - 15, y + 75, 30, 30, mx, my, Component.translatable("wandtable.text1"));
        this.drawGrid(g, r.recipe(), x, y, "recipe.type.arcane", "recipe.type.arcane.shapeless", mx, my);
        this.stack(g, List.of(output), output.getCount(), 0, x - 8, y - 84, mx, my, false);
        Aspect[] crystals = r.crystals().getAspects();
        for (int i = 0; i < crystals.length; i++) {
            ItemStack crystal = ((ItemCrystalEssence) ModItems.CRYSTAL_ESSENCE.get()).makeStack(crystals[i]);
            this.stack(g, List.of(crystal), r.crystals().getAmount(crystals[i]), i, x + 4 - crystals.length * 10 + i * 20, y + 59, mx, my, true);
        }
    }

    private void drawCrucible(GuiGraphicsExtractor g, CrucibleRecipe r, ItemStack output, int x, int y, int mx, int my) {
        this.heading(g, "recipe.type.crucible", x, y);
        this.overlay(g, x - 56, y - 58, 0, 3, 56, 17, GuiUtil.WHITE);
        this.overlay(g, x - 56, y - 24, 0, 20, 56, 48, GuiUtil.WHITE);
        this.overlay(g, x - 50, y - 52, 100, 84, 11, 13, GuiUtil.WHITE);
        this.drawAspectRows(g, r.aspects(), 3, x - 28, y + 8, mx, my);
        this.stack(g, List.of(output), output.getCount(), 0, x - 8, y - 50, mx, my, false);
        this.stack(g, BookRecipes.stacks(r.catalyst()), 1, 0, x - 64, y - 56, mx, my, true);
    }

    private void drawInfusion(GuiGraphicsExtractor g, InfusionRecipe r, ItemStack output, int x, int y, int mx, int my) {
        this.heading(g, "recipe.type.infusion", x, y);
        this.overlay(g, x - 56, y + 20 - 112, 0, 3, 56, 17, GuiUtil.WHITE);
        this.overlay(g, x - 56, y + 20 + 38 - 110, 200, 77, 60, 44, GuiUtil.WHITE);
        this.drawAspectRows(g, r.aspects(), 5, x - 48, y + 50, mx, my);
        this.stack(g, List.of(output), output.getCount(), 0, x - 8, y - 85, mx, my, false);
        this.stack(g, BookRecipes.stacks(r.central()), 1, 0, x - 8, y - 16, mx, my, true);
        int size = r.components().size();
        for (int i = 0; i < size; i++) {
            float angle = (-90.0F + i * 360.0F / size) * Mth.DEG_TO_RAD;
            this.stack(g, BookRecipes.stacks(r.components().get(i)), 1, i,
                    x + (int) (Mth.cos(angle) * 40.0F) - 8, y - 8 + (int) (Mth.sin(angle) * 40.0F) - 8, mx, my, true);
        }
        GuiUtil.text(g, I18n.get("tc.inst") + " " + I18n.get("tc.inst." + Math.min(5, r.instability() / 2)), x, y + 94, 1.0F, INK, true, false);
    }

    /** Rows of aspects growing upwards, an unfinished last row centred. */
    private void drawAspectRows(GuiGraphicsExtractor g, AspectList aspects, int perRow, int x, int y, int mx, int my) {
        int rows = (aspects.size() - 1) / perRow;
        int shift = (perRow - aspects.size() % perRow) % perRow * 10;
        int i = 0;
        for (Aspect a : aspects.getAspectsSortedByName()) {
            int ax = x + i % perRow * 20 + (i / perRow >= rows ? shift : 0);
            int ay = y - 10 * rows + i / perRow * 20;
            GuiUtil.aspect(g, a, ax, ay, aspects.getAmount(a));
            if (GuiUtil.inside(ax, ay, 16, 16, mx, my)) {
                this.tip = GuiUtil.aspectTip(a);
            }
            i++;
        }
    }

    // ---- structures: block items are drawn isometrically already, so they only have to be put in the right places

    private void drawStructure(GuiGraphicsExtractor g, DustTriggerMultiblock structure, int x, int y, float scale, int layers) {
        DustTriggerMultiblock.Part[][][] parts = structure.blueprint();
        int height = parts.length;
        int size = parts[0].length;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale);
        for (int up = 0; up < Math.min(height, layers); up++) {
            DustTriggerMultiblock.Part[][] layer = parts[height - 1 - up];
            for (int near = 0; near < 2 * size - 1; near++) {
                for (int px = Math.max(0, near - size + 1); px <= Math.min(near, size - 1); px++) {
                    int pz = near - px;
                    if (pz >= layer[px].length || layer[px][pz] == null) {
                        continue;
                    }
                    g.pose().pushMatrix();
                    // a block item is 10 pixels to a side, seen from 30 degrees above
                    g.pose().translate((px - pz) * 7.07F - 8.0F, (near - size + 1) * 3.54F - (up - (height - 1) / 2.0F) * 8.66F - 8.0F);
                    g.fakeItem(new ItemStack(layer[px][pz].source().get()), 0, 0);
                    g.pose().popMatrix();
                }
            }
        }
        g.pose().popMatrix();
    }

    private void drawParts(GuiGraphicsExtractor g, DustTriggerMultiblock structure, int x, int y, int mx, int my) {
        Map<Block, Integer> count = new LinkedHashMap<>();
        for (DustTriggerMultiblock.Part[][] layer : structure.blueprint()) {
            for (DustTriggerMultiblock.Part[] row : layer) {
                for (DustTriggerMultiblock.Part part : row) {
                    if (part != null) {
                        count.merge(part.source().get(), 1, Integer::sum);
                    }
                }
            }
        }
        int i = 0;
        for (Map.Entry<Block, Integer> e : count.entrySet()) {
            this.stack(g, List.of(new ItemStack(e.getKey())), e.getValue(), 0, x - 85 + i++ * 17, y + 90, mx, my, true);
        }
    }

    // ------------------------------------------------------------------------- items, tips, clicks

    /** 1.12 drawStackAt. A click on an item that has a page of its own opens it. */
    private void stack(GuiGraphicsExtractor g, List<ItemStack> choice, int count, int offset, int x, int y, int mx, int my, boolean link) {
        if (choice.isEmpty()) {
            return;
        }
        ItemStack stack = choice.get(GuiUtil.cycle(choice.size(), offset)).copyWithCount(count);
        g.fakeItem(stack, x, y);
        g.itemDecorations(this.font, stack, x, y);
        this.itemTip(stack, x, y, mx, my);
        List<Identifier> page = link ? BookRecipes.find(this.player(), stack) : null;
        if (page == null) {
            return;
        }
        if (GuiUtil.inside(x, y, 16, 16, mx, my)) {
            this.tip = new ArrayList<>(this.tip);
            this.tip.add(page.isEmpty()
                    ? Component.translatable("recipe.unknown").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC)
                    : Component.translatable("recipe.clickthrough").withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC));
        }
        if (!page.isEmpty()) {
            this.spot(x, y, 16, 16, () -> {
                if (this.sheet == Sheet.RECIPE && this.shown != null) {
                    this.history.push(this.shown);
                }
                this.sheet = Sheet.RECIPE;
                this.shown = page;
                this.recipePage = 0;
                GuiUtil.play(ModSounds.PAGE.get(), 0.66F, 1.0F);
            });
        }
    }

    private void itemTip(ItemStack stack, int x, int y, int mx, int my) {
        if (GuiUtil.inside(x, y, 16, 16, mx, my)) {
            this.tip = getTooltipFromItem(this.minecraft, stack);
        }
    }

    private void popup(int x, int y, int w, int h, int mx, int my, Component text) {
        if (GuiUtil.inside(x, y, w, h, mx, my)) {
            this.tip = List.of(text);
        }
    }

    private void spot(int x, int y, int w, int h, Runnable action) {
        this.spots.add(new Spot(x, y, w, h, action));
    }

    private void show(Sheet sheet, @Nullable List<Identifier> recipe) {
        this.sheet = sheet;
        this.shown = recipe;
        this.recipePage = 0;
        this.history.clear();
        GuiUtil.play(ModSounds.PAGE.get(), 0.7F, 0.9F);
    }

    private void turn(int by) {
        if (this.page + by >= 0 && this.page + by < this.pages.size()) {
            this.page += by;
            GuiUtil.play(ModSounds.PAGE.get(), 0.66F, 1.0F);
        }
    }

    private void back() {
        if (!this.history.isEmpty()) {
            this.shown = this.history.pop();
            this.recipePage = 0;
            this.sheet = Sheet.RECIPE;
            GuiUtil.play(ModSounds.PAGE.get(), 0.66F, 1.0F);
        } else {
            this.show(Sheet.NONE, null);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Spot spot : List.copyOf(this.spots).reversed()) { // what was drawn last is on top
            if (GuiUtil.inside(spot.x, spot.y, spot.w, spot.h, event.x(), event.y())) {
                spot.action.run();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape() || this.minecraft.options.keyInventory.matches(event)) {
            if (this.sheet != Sheet.NONE) {
                this.show(Sheet.NONE, null);
            } else {
                this.minecraft.setScreen(new GuiResearchBrowser());
            }
            return true;
        }
        switch (event.key()) {
            case InputConstants.KEY_LEFT, InputConstants.KEY_UP, InputConstants.KEY_PAGEUP -> this.turn(-2);
            case InputConstants.KEY_RIGHT, InputConstants.KEY_DOWN, InputConstants.KEY_PAGEDOWN -> this.turn(2);
            case InputConstants.KEY_BACKSPACE -> this.back();
            default -> {
                return super.keyPressed(event);
            }
        }
        return true;
    }
}
