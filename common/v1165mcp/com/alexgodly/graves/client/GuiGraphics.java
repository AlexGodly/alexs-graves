package com.alexgodly.graves.client;

import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.matrix.MatrixStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.IReorderingProcessor;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

/** The drawing calls the screens use, on top of MatrixStack and AbstractGui (GuiGraphics arrived in 1.20). */
public final class GuiGraphics extends AbstractGui {
    private final MatrixStack ps;
    private final Minecraft mc = Minecraft.getInstance();

    public GuiGraphics(MatrixStack ps) {
        this.ps = ps;
    }

    public MatrixStack pose() {
        return ps;
    }

    public int guiWidth() {
        return mc.getWindow().getGuiScaledWidth();
    }

    public int guiHeight() {
        return mc.getWindow().getGuiScaledHeight();
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        AbstractGui.fill(ps, x1, y1, x2, y2, color);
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

    public int drawString(FontRenderer font, String s, int x, int y, int color) {
        return drawString(font, s, x, y, color, true);
    }

    public int drawString(FontRenderer font, String s, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(ps, s, x, y, color) : font.draw(ps, s, x, y, color);
    }

    public int drawString(FontRenderer font, ITextComponent s, int x, int y, int color) {
        return drawString(font, s, x, y, color, true);
    }

    public int drawString(FontRenderer font, ITextComponent s, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(ps, s, x, y, color) : font.draw(ps, s, x, y, color);
    }

    public int drawString(FontRenderer font, IReorderingProcessor s, int x, int y, int color, boolean shadow) {
        return shadow ? font.drawShadow(ps, s, x, y, color) : font.draw(ps, s, x, y, color);
    }

    public void drawCenteredString(FontRenderer font, ITextComponent s, int x, int y, int color) {
        AbstractGui.drawCenteredString(ps, font, s, x, y, color);
    }

    public void drawCenteredString(FontRenderer font, String s, int x, int y, int color) {
        AbstractGui.drawCenteredString(ps, font, s, x, y, color);
    }

    public void renderItem(ItemStack stack, int x, int y) {
        mc.getItemRenderer().renderAndDecorateItem(stack, x, y);
    }

    public void renderItemDecorations(FontRenderer font, ItemStack stack, int x, int y) {
        mc.getItemRenderer().renderGuiItemDecorations(font, stack, x, y);
    }


    public void renderTooltip(FontRenderer font, ITextComponent text, int x, int y) {
        if (mc.screen != null) mc.screen.renderTooltip(ps, text, x, y);
    }

    public void renderTooltip(FontRenderer font, ItemStack stack, int x, int y) {
        renderComponentTooltip(font, stack.getTooltipLines(mc.player, mc.options.advancedItemTooltips ? ITooltipFlag.TooltipFlags.ADVANCED : ITooltipFlag.TooltipFlags.NORMAL), x, y);
    }

    public void renderComponentTooltip(FontRenderer font, List<ITextComponent> lines, int x, int y) {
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
