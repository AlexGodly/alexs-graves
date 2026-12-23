package com.alexgodly.graves.client;

import com.alexgodly.graves.CoffinBlock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/** What you see while resting in a coffin: the darkness of a closed coffin, a slow heartbeat, and when you will rise. */
public final class CoffinRest {
    private CoffinRest() {}

    public static boolean resting() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && p.isSleeping() && p.getSleepingPos().map(pos -> p.level().getBlockState(pos).getBlock() instanceof CoffinBlock).orElse(false);
    }

    /** Drawn over the game while you rest. */
    public static void render(GuiGraphicsExtractor g, float partialTick) {
        if (!resting()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        int w = g.guiWidth(), h = g.guiHeight();
        boolean day = p.level().isBrightOutside();
        float t = (p.level().getGameTime() + partialTick) / 20f;
        float beat = (float) Math.pow(Math.max(0, Math.sin(t * 2.4)), 12) * 0.25f;      // a slow heartbeat
        float sink = Math.min(1f, p.getSleepTimer() / 60f);                              // the dark closes in
        int tint = day ? 0x3A0606 : 0x0A0608;
        int edge = (int) (150 + 80 * sink + 25 * beat) << 24 | tint;
        int mid = (int) (40 + 70 * sink) << 24 | tint;
        int band = Math.max(20, h / 3);
        g.fillGradient(0, 0, w, band, edge, mid & 0x00FFFFFF);
        g.fillGradient(0, h - band, w, h, mid & 0x00FFFFFF, edge);
        g.fill(0, 0, w, h, mid);
        for (int i = 0; i < 12; i++) {                                                   // dark sides, like coffin walls
            int a = (int) ((edge >>> 24) * (1 - i / 12f)) << 24 | tint;
            int sw = w / 7;
            g.fill(i * sw / 12, 0, (i + 1) * sw / 12, h, a);
            g.fill(w - (i + 1) * sw / 12, 0, w - i * sw / 12, h, a);
        }
        var font = mc.font;
        String title = "⚰ Resting in your coffin";
        String sub = day ? "You will rise at nightfall" : "You will wake at dawn";
        int alpha = (int) (255 * Math.min(1f, p.getSleepTimer() / 25f));
        if (alpha > 8) {
            g.pose().pushMatrix();
            g.pose().translate(w / 2f, h / 4f);
            g.pose().scale(1.6f, 1.6f);
            g.text(font, title, -font.width(title) / 2, 0, alpha << 24 | (day ? 0xD23B3B : 0xE6DCC6), true);
            g.pose().popMatrix();
            g.text(font, sub, (w - font.width(sub)) / 2, h / 4 + 20, alpha << 24 | 0x9A9086, true);
        }
    }

    /** The "Leave Bed" button says what you are leaving. */
    public static void afterInit(Screen s) {
        if (!(s instanceof InBedChatScreen) || !resting()) return;
        for (var c : s.children()) {
            if (c instanceof AbstractWidget b && b.getMessage().getContents() instanceof TranslatableContents tc
                    && tc.getKey().equals("multiplayer.stopSleeping")) {
                b.setMessage(Component.literal("Rise from the coffin"));
            }
        }
    }
}
