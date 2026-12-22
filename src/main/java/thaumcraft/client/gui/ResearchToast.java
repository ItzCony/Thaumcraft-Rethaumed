package thaumcraft.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.Identifier;
import thaumcraft.api.research.ResearchEntry;

/** Port of 1.12.2 ResearchToast: "research completed" in the corner. */
public class ResearchToast implements Toast {
    private static final Identifier HUD = GuiUtil.texture("gui/hud");
    private static final long SHOWN_MS = 5000L;

    private final ResearchEntry entry;
    private Visibility wanted = Visibility.SHOW;

    public ResearchToast(ResearchEntry entry) {
        this.entry = entry;
    }

    @Override
    public Visibility getWantedVisibility() {
        return this.wanted;
    }

    @Override
    public void update(ToastManager manager, long visibleMs) {
        this.wanted = visibleMs < SHOWN_MS * manager.getNotificationDisplayTimeMultiplier() ? Visibility.SHOW : Visibility.HIDE;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, Font font, long visibleMs) {
        GuiUtil.rect(g, HUD, 0, 0, 0, 224, 160, 32);
        GuiUtil.researchIcon(g, this.entry, 6, 8, false);
        g.text(font, I18n.get("research.complete"), 30, 7, 0xFFA239E1, false);
        String name = this.entry.getLocalizedName().getString();
        GuiUtil.text(g, name, 30, 18, Math.min(1.0F, 124.0F / font.width(name)), 0xFFFFAB01, false, false);
    }
}
