package thaumcraft.client.lib;

import com.mojang.datafixers.util.Either;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectHelper;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.client.gui.GuiUtil;
import thaumcraft.init.ModConfig;

/** Port of 1.12.2 RenderEventHandler.tooltipEvent: shift shows the aspects of an item under its tooltip. */
@EventBusSubscriber(modid = Thaumcraft.MODID, value = Dist.CLIENT)
public final class AspectTooltip {
    private static final int CELL = 18;

    private record Tags(AspectList aspects) implements TooltipComponent, ClientTooltipComponent {
        @Override
        public int getHeight(Font font) {
            return CELL + 2;
        }

        @Override
        public int getWidth(Font font) {
            return this.aspects.size() * CELL;
        }

        @Override
        public void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor graphics) {
            for (Aspect aspect : this.aspects.getAspectsSortedByAmount()) {
                GuiUtil.aspect(graphics, aspect, x, y + 1, this.aspects.getAmount(aspect));
                x += CELL;
            }
        }
    }

    @SubscribeEvent
    static void register(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(Tags.class, tags -> tags);
    }

    @SubscribeEvent
    static void onTooltip(RenderTooltipEvent.GatherComponents event) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof AbstractContainerScreen<?>) || mc.hasShiftDown() == ModConfig.SHOW_TAGS.get() || event.getItemStack().isEmpty()) {
            return;
        }
        AspectList aspects = AspectHelper.getObjectAspects(event.getItemStack());
        if (aspects != null && aspects.size() > 0) {
            event.getTooltipElements().add(Either.right(new Tags(aspects)));
        }
    }

    private AspectTooltip() {}
}
