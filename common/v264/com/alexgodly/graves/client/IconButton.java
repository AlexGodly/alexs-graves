package com.alexgodly.graves.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A small square button showing an item, used for the theme filters. */
public class IconButton extends AbstractButton {
    private final ItemStack icon;
    private final Runnable press;
    public boolean selected;

    public IconButton(int x, int y, ItemStack icon, Component name, Runnable press) {
        super(x, y, 20, 20, name);
        this.icon = icon;
        this.press = press;
        setTooltip(Tooltip.create(name));
    }

    @Override
    public void onPress(net.minecraft.client.input.InputWithModifiers input) {
        press.run();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g) {
        int mx = g.mouseX(), my = g.mouseY();
        int c = selected ? 0xFFFFC040 : isHighlighted() ? 0xFFAAAAAA : 0xFF555555;
        g.fill(getX(), getY(), getX() + width, getY() + height, c);
        g.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, selected ? 0xFF3A3020 : 0xFF1F2227);
        g.item(icon, getX() + 2, getY() + 2);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }
}
