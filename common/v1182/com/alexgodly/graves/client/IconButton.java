package com.alexgodly.graves.client;

import com.alexgodly.graves.client.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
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
    }

    @Override
    public void onPress() {
        press.run();
    }

    @Override
    public void renderButton(com.mojang.blaze3d.vertex.PoseStack ps, int mx, int my, float pt) {
        GuiGraphics g = new GuiGraphics(ps);
        int c = selected ? 0xFFFFC040 : isHoveredOrFocused() ? 0xFFAAAAAA : 0xFF555555;
        g.fill(x, y, x + width, y + height, c);
        g.fill(x + 1, y + 1, x + width - 1, y + height - 1, selected ? 0xFF3A3020 : 0xFF1F2227);
        g.renderItem(icon, x + 2, y + 2);
    }

    @Override
    public void updateNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }
}
