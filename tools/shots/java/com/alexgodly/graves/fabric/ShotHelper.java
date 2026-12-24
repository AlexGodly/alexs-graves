package com.alexgodly.graves.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Screenshot;

/** Test runs only: saves a screenshot when the server says "[SHOT] name", opens a settings tab on "[SETTINGS] n". */
public class ShotHelper implements ClientModInitializer {
    private static String pending;
    private static int wait;
    private static int settings = -1;

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            String s = msg.getString();
            if (s.startsWith("[SHOT] ")) {
                pending = s.substring(7).trim();
                wait = 3;
            } else if (s.startsWith("[SETTINGS] ")) {
                settings = Integer.parseInt(s.substring(11).trim());
            } else if (s.startsWith("[CLOSE]")) {
                settings = -2;
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            mc.options.hideGui = mc.screen == null;
            if (settings == -2) {
                mc.setScreen(null);
                settings = -1;
            } else if (settings >= 0) {
                try {
                    com.alexgodly.graves.client.GravesSettingsScreen sc = com.alexgodly.graves.client.GravesSettingsScreen.local(null);
                    java.lang.reflect.Field f = sc.getClass().getDeclaredField("page");
                    f.setAccessible(true);
                    f.setInt(sc, settings);
                    mc.setScreen(sc);
                } catch (Exception e) {
                    e.printStackTrace();
                }
                settings = -1;
            }
            if (pending != null && --wait <= 0) {
                String name = pending;
                pending = null;
                Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), m -> System.out.println("SHOT saved " + name));
            }
        });
    }
}
