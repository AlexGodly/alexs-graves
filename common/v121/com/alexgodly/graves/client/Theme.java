package com.alexgodly.graves.client;

import java.util.Optional;

import com.mojang.authlib.properties.PropertyMap;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/** Shared look for the grave screens: dark stone panels with gold edges. */
public final class Theme {
    private Theme() {}

    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF8A6A2C);
        g.fill(x, y, x + w, y + h, 0xF0181A1E);
        g.fill(x + 2, y + 2, x + w - 2, y + 3, 0x30FFFFFF);
    }

    public static void slot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF0C0D10);
        g.fill(x + 1, y + 1, x + 18, y + 18, 0xFF2A2D33);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF1F2227);
    }

    public static void row(GuiGraphics g, int x, int y, int w, int h, boolean hover) {
        g.fill(x, y, x + w, y + h, hover ? 0x60404650 : 0x40262A30);
    }

    public static String dim(String d) {
        return d.startsWith("minecraft:") ? d.substring(10).replace('_', ' ') : d;
    }

    public static ItemStack head(String name) {
        ItemStack s = new ItemStack(Items.PLAYER_HEAD);
        s.set(DataComponents.PROFILE, new ResolvableProfile(Optional.of(name), Optional.empty(), new PropertyMap()));
        return s;
    }
}
