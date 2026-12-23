package com.alexgodly.graves.client;

import com.alexgodly.graves.net.Payloads;
import net.minecraft.client.util.InputMappings;

import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.Minecraft;

/** Client side of the grave screens: opens them when the server sends data, and the menu key. */
public final class ClientNet {
    public static final KeyBinding MENU_KEY = new KeyBinding("key.alexs_graves.menu", org.lwjgl.glfw.GLFW.GLFW_KEY_G, "key.categories.alexs_graves");

    private ClientNet() {}

    public static void onMenu(Payloads.Menu m) {
        Minecraft.getInstance().setScreen(new GravesMenuScreen(m));
    }

    public static void onView(Payloads.View v) {
        Minecraft.getInstance().setScreen(new GraveScreen(v));
    }

    /** Called every client tick. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        while (MENU_KEY.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                Payloads.toServer.accept(new Payloads.Action(Payloads.Action.OPEN_MENU, 0, 0));
            }
        }
    }

    public static void openTombstone(net.minecraft.util.math.BlockPos pos) {
        net.minecraft.client.Minecraft.getInstance().setScreen(new TombstoneScreen(pos));
    }
}
