package com.alexgodly.graves.client;

import com.alexgodly.graves.net.Payloads;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Client side of the grave screens: opens them when the server sends data, and the menu key. */
public final class ClientNet {
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("alexs_graves", "graves"));
    public static final KeyMapping MENU_KEY = new KeyMapping("key.alexs_graves.menu", InputConstants.KEY_G, CATEGORY);

    private ClientNet() {}

    public static void onMenu(Payloads.Menu m) {
        Minecraft.getInstance().setScreenAndShow(new GravesMenuScreen(m));
    }

    public static void onView(Payloads.View v) {
        Minecraft.getInstance().setScreenAndShow(new GraveScreen(v));
    }

    /** Called every client tick. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        while (MENU_KEY.consumeClick()) {
            if (mc.player != null && mc.gui.screen() == null) {
                Payloads.toServer.accept(new Payloads.Action(Payloads.Action.OPEN_MENU, 0, 0));
            }
        }
    }

    public static void openTombstone(net.minecraft.core.BlockPos pos) {
        net.minecraft.client.Minecraft.getInstance().setScreenAndShow(new TombstoneScreen(pos));
    }
}
