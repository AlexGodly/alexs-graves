package com.alexgodly.graves.client;

import com.alexgodly.graves.BigCoffinMenu;

import com.alexgodly.graves.client.GuiGraphics;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.PlayerInventory;

/** A dark lacquered wood panel with gold trim and crimson velvet slots, for the vintage coffins. */
public class BigCoffinScreen extends ContainerScreen<BigCoffinMenu> {
    private static final int WOOD = 0xFF2A1810, WOOD_LIGHT = 0xFF3C2418, GOLD = 0xFFC9A04A, GOLD_DARK = 0xFF7A5A22,
            VELVET = 0xFF3A0C10, VELVET_DARK = 0xFF22060A, VELVET_LIGHT = 0xFF5C1820, TEXT = 0xFFE8D8B0;

    public BigCoffinScreen(BigCoffinMenu menu, PlayerInventory inv, ITextComponent title) {
        super(menu, inv, title);
        imageWidth = BigCoffinMenu.GRID_X * 2 + BigCoffinMenu.COLS * 18;
        imageHeight = BigCoffinMenu.INV_Y + 58 + 18 + 8;
        titleLabelY = 8;
        inventoryLabelX = BigCoffinMenu.INV_X;
        inventoryLabelY = BigCoffinMenu.INV_Y - 11;
    }

    @Override
    protected void renderBg(com.mojang.blaze3d.matrix.MatrixStack ps, float pt, int mx, int my) {
        GuiGraphics g = new GuiGraphics(ps);
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        g.fill(x, y, x + w, y + h, GOLD_DARK);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, GOLD);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, WOOD);
        for (int i = y + 6; i < y + h - 6; i += 6) g.fill(x + 4, i, x + w - 4, i + 1, WOOD_LIGHT);
        // gold corner pieces
        for (int[] c : new int[][] {{x + 3, y + 3}, {x + w - 9, y + 3}, {x + 3, y + h - 9}, {x + w - 9, y + h - 9}}) {
            g.fill(c[0], c[1], c[0] + 6, c[1] + 6, GOLD);
            g.fill(c[0] + 2, c[1] + 2, c[0] + 4, c[1] + 4, GOLD_DARK);
        }
        grid(g, x + BigCoffinMenu.GRID_X, y + BigCoffinMenu.GRID_Y, BigCoffinMenu.COLS, BigCoffinMenu.ROWS);
        grid(g, x + BigCoffinMenu.INV_X, y + BigCoffinMenu.INV_Y, 9, 3);
        grid(g, x + BigCoffinMenu.INV_X, y + BigCoffinMenu.INV_Y + 58, 9, 1);
    }

    private static void grid(GuiGraphics g, int x, int y, int cols, int rows) {
        g.fill(x - 2, y - 2, x + cols * 18, y + rows * 18, GOLD_DARK);
        g.fill(x - 1, y - 1, x + cols * 18 - 1, y + rows * 18 - 1, VELVET_DARK);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int sx = x + c * 18 - 1, sy = y + r * 18 - 1;
                g.fill(sx, sy, sx + 18, sy + 18, VELVET_LIGHT);
                g.fill(sx + 1, sy + 1, sx + 18, sy + 18, VELVET_DARK);
                g.fill(sx + 1, sy + 1, sx + 17, sy + 17, VELVET);
            }
        }
    }

    @Override
    protected void renderLabels(com.mojang.blaze3d.matrix.MatrixStack ps, int mx, int my) {
        GuiGraphics g = new GuiGraphics(ps);
        g.drawString(font, title, titleLabelX, titleLabelY, TEXT, false);
        g.drawString(font, this.inventory.getDisplayName(), inventoryLabelX, inventoryLabelY, TEXT, false);
    }

    @Override
    public void render(com.mojang.blaze3d.matrix.MatrixStack ps, int mx, int my, float pt) {
        GuiGraphics g = new GuiGraphics(ps);
        renderBackground(ps);
        super.render(ps, mx, my, pt);
        renderTooltip(ps, mx, my);
    }
}
