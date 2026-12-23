package com.alexgodly.graves.client;

import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** The drawing calls the screens use, on top of PoseStack and GuiComponent (GuiGraphics arrived in 1.20). */
public final class GuiGraphics extends GuiComponent {
    private final PoseStack ps;
    private final Minecraft mc = Minecraft.getInstance();

    public GuiGraphics(PoseStack ps) {
        this.ps = ps;
    }

    public PoseStack pose() {
        return ps;
    }

    public int guiWidth() {
        return mc.getWindow().getGuiScaledWidth();
    }

    public int guiHeight() {
        return mc.getWindow().getGuiScaledHeight();
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        GuiComponent.fill(ps, x1, y1, x2, y2, color);
    }

    public void fillGradient(int x1, int y1, int x2, int y2, int top, int bottom) {
        fillGradient(ps, x1, y1, x2, y2, top, bottom);
    }

    public void renderOutline(int x, int y, int w, int h, int color) {
        fill(x, y, x + w, y + 1, color);
        fill(x, y + h - 1, x + w, y + h, color);
        fill(x, y + 1, x + 1, y + h - 1, color);
        fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public int drawString(Font font, String s, int x, int y, int color) {
        return drawString(font, s, x, y, color, true);
    }

    public int drawString(Font font, String s, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(ps, s, x, y, color) : font.draw(ps, s, x, y, color);
    }

    public int drawString(Font font, Component s, int x, int y, int color) {
        return drawString(font, s, x, y, color, true);
    }

    public int drawString(Font font, Component s, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(ps, s, x, y, color) : font.draw(ps, s, x, y, color);
    }

    public int drawString(Font font, FormattedCharSequence s, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(ps, s, x, y, color) : font.draw(ps, s, x, y, color);
    }

    public void drawCenteredString(Font font, Component s, int x, int y, int color) {
        GuiComponent.drawCenteredString(ps, font, s, x, y, color);
    }

    public void drawCenteredString(Font font, String s, int x, int y, int color) {
        GuiComponent.drawCenteredString(ps, font, s, x, y, color);
    }

    public void renderItem(ItemStack stack, int x, int y) {
        mc.getItemRenderer().renderAndDecorateItem(stack, x, y);
    }

    public void renderItemDecorations(Font font, ItemStack stack, int x, int y) {
        mc.getItemRenderer().renderGuiItemDecorations(font, stack, x, y);
    }


    public void renderTooltip(Font font, Component text, int x, int y) {
        if (mc.screen != null) mc.screen.renderTooltip(ps, text, x, y);
    }

    public void renderTooltip(Font font, ItemStack stack, int x, int y) {
        renderComponentTooltip(font, stack.getTooltipLines(mc.player, mc.options.advancedItemTooltips ? TooltipFlag.Default.ADVANCED : TooltipFlag.Default.NORMAL), x, y);
    }

    public void renderComponentTooltip(Font font, List<Component> lines, int x, int y) {
        if (mc.screen != null) mc.screen.renderComponentTooltip(ps, lines, x, y);
    }

    public void enableScissor(int x1, int y1, int x2, int y2) {
        var w = mc.getWindow();
        double s = w.getGuiScale();
        RenderSystem.enableScissor((int) (x1 * s), (int) (w.getHeight() - y2 * s),
                (int) Math.max(0, (x2 - x1) * s), (int) Math.max(0, (y2 - y1) * s));
    }

    public void disableScissor() {
        RenderSystem.disableScissor();
    }
}
