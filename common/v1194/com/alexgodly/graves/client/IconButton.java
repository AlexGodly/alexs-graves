package com.alexgodly.graves.client;

import com.alexgodly.graves.client.GuiGraphics;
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
    public void onPress() {
        press.run();
    }

    @Override
    protected void renderWidget(com.mojang.blaze3d.vertex.PoseStack ps, int mx, int my, float pt) {
        GuiGraphics g = new GuiGraphics(ps);
        int c = selected ? 0xFFFFC040 : isHoveredOrFocused() ? 0xFFAAAAAA : 0xFF555555;
        g.fill(getX(), getY(), getX() + width, getY() + height, c);
        g.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, selected ? 0xFF3A3020 : 0xFF1F2227);
        g.renderItem(icon, getX() + 2, getY() + 2);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }
}
