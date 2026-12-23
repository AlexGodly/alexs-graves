package com.alexgodly.graves.client;

import java.util.Optional;

import com.mojang.authlib.properties.PropertyMap;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/** Shared look for the grave screens: near-black panels, dried blood edges, bone text. */
public final class Theme {
    private Theme() {}

    public static final int BONE = 0xFFE6DCC6, ASH = 0xFF9A9086, DIM = 0xFF5E5650, BLOOD = 0xFFD23B3B, DARK_BLOOD = 0xFF6E1414,
            CANDLE = 0xFFF0B050, MOSS = 0xFF84B96E, SOUL = 0xFF6FC8D8;
    public static final int HEADER = 20;

    /** Darkens the world behind a screen, heavier at the edges. */
    public static void backdrop(GuiGraphics g, int w, int h) {
        g.fillGradient(0, 0, w, h / 2, 0xD0050203, 0xA0080304);
        g.fillGradient(0, h / 2, w, h, 0xA0080304, 0xD0050203);
    }

    /** A panel with a blood-red title strip. Content starts at y + HEADER + 4. */
    public static void panel(GuiGraphics g, Font font, int x, int y, int w, int h, Component title) {
        g.fill(x - 3, y - 3, x + w + 3, y + h + 3, 0x70000000);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF050404);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, DARK_BLOOD);
        g.fillGradient(x, y, x + w, y + h, 0xF6130D0E, 0xF6070505);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x18E6DCC6);
        // title strip
        g.fillGradient(x, y, x + w, y + HEADER, 0xFF4E0B0C, 0xFF220506);
        g.fill(x, y + HEADER, x + w, y + HEADER + 1, 0xFF8E1B1B);
        drips(g, x, y + HEADER + 1, w);
        corners(g, x, y, w, h);
        if (title != null) g.drawString(font, title, x + 8, y + 6, BONE, true);
    }

    /** Short blood drips hanging under the title strip. Same pattern every frame. */
    private static void drips(GuiGraphics g, int x, int y, int w) {
        for (int i = 6; i < w - 6; i += 7) {
            int hsh = (i * 73856093) ^ (w * 19349663);
            int len = (hsh >>> 3) % 9;
            if (len < 3) continue;
            int dx = x + i + ((hsh >>> 9) % 4);
            g.fill(dx, y, dx + 1, y + len, 0xC07A1212);
            g.fill(dx, y + len, dx + 1, y + len + 1, 0x907A1212);
            if (len > 6) g.fill(dx - 1, y + len - 1, dx + 2, y + len + 1, 0xA07A1212);
        }
    }

    /** Bone-coloured rivets in the corners. */
    private static void corners(GuiGraphics g, int x, int y, int w, int h) {
        int c = 0xFFB9AE96;
        for (int[] p : new int[][] {{x - 2, y - 2}, {x + w - 1, y - 2}, {x - 2, y + h - 1}, {x + w - 1, y + h - 1}}) {
            g.fill(p[0], p[1], p[0] + 3, p[1] + 3, c);
            g.fill(p[0] + 1, p[1] + 1, p[0] + 2, p[1] + 2, 0xFF3A2E24);
        }
    }

    /** A recessed area inside a panel. */
    public static void well(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0x90050304);
        g.fill(x, y, x + w, y + 1, 0x60000000);
        g.fill(x, y + h - 1, x + w, y + h, 0x20E6DCC6);
    }

    public static void slot(GuiGraphics g, int x, int y) {
        slot(g, x, y, false);
    }

    public static void slot(GuiGraphics g, int x, int y, boolean hover) {
        g.fill(x, y, x + 18, y + 18, 0xFF040303);
        g.fill(x + 1, y + 1, x + 18, y + 18, 0xFF2B2224);
        g.fill(x + 1, y + 1, x + 17, y + 17, hover ? 0xFF3A1416 : 0xFF181214);
        if (hover) Theme.outline(g, x, y, 18, 18, 0xFFB02424);
    }

    public static void row(GuiGraphics g, int x, int y, int w, int h, boolean hover) {
        g.fill(x, y, x + w, y + h, hover ? 0x90301214 : 0x60160D0F);
        g.fill(x, y + h - 1, x + w, y + h, 0x30000000);
        if (hover) g.fill(x, y, x + 2, y + h, BLOOD);
    }

    /** A small section title with a thin line running to the right. */
    public static void label(GuiGraphics g, Font font, String text, int x, int y, int w) {
        label(g, font, text, x, y, w, ASH);
    }

    public static void label(GuiGraphics g, Font font, String text, int x, int y, int w, int color) {
        text = fit(font, text, w);
        g.drawString(font, text, x, y, color, false);
        int tx = x + font.width(text) + 4;
        if (tx < x + w) g.fill(tx, y + 4, x + w, y + 5, 0x40E6DCC6);
    }

    /** The frame behind an unbordered text field. */
    public static void field(GuiGraphics g, int x, int y, int w, int h, boolean focused) {
        g.fill(x, y, x + w, y + h, focused ? 0xFF8E1B1B : 0xFF3A2A2C);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF0A0708);
    }

    public static void scrollbar(GuiGraphics g, int x, int y, int h, int pos, int max, int visible) {
        if (max <= 0) return;
        g.fill(x, y, x + 3, y + h, 0x60000000);
        int total = max + visible;
        int bh = Math.max(10, h * visible / total);
        int by = y + (h - bh) * pos / max;
        g.fill(x, by, x + 3, by + bh, 0xFF8E1B1B);
    }

    /** Cuts text to fit a width, ending in "…". */
    public static String fit(Font font, String s, int w) {
        if (font.width(s) <= w) return s;
        String dots = "…";
        return font.plainSubstrByWidth(s, Math.max(0, w - font.width(dots))) + dots;
    }

    public static String dim(String d) {
        String s = d.startsWith("minecraft:") ? d.substring(10) : d;
        s = s.replace('_', ' ');
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static ItemStack head(String name) {
        ItemStack s = new ItemStack(Items.PLAYER_HEAD);
        s.set(DataComponents.PROFILE, new net.minecraft.world.item.component.ResolvableProfile(java.util.Optional.of(name), java.util.Optional.empty(), new com.mojang.authlib.properties.PropertyMap()));
        return s;
    }

    public static void outline(net.minecraft.client.gui.GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }
}
