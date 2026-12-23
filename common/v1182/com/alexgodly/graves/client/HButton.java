package com.alexgodly.graves.client;

import java.util.function.IntConsumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import com.alexgodly.graves.client.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The button used on every grave screen. The text always fits inside it. */
public class HButton extends AbstractButton {
    public enum Kind { NORMAL, PRIMARY, DANGER, TAB }

    private final Runnable press;
    private final Supplier<Component> text;
    private Kind kind = Kind.NORMAL;
    public boolean selected;

    public HButton(int x, int y, int w, int h, Supplier<Component> text, Runnable press) {
        super(x, y, w, h, text.get());
        this.text = text;
        this.press = press;
    }

    public static HButton of(int x, int y, int w, int h, String text, Runnable press) {
        Component c = new net.minecraft.network.chat.TextComponent(text);
        return new HButton(x, y, w, h, () -> c, press);
    }

    public HButton kind(Kind k) {
        this.kind = k;
        return this;
    }

    public HButton tip(String t) {
        return this;
    }

    public HButton enabled(boolean on) {
        this.active = on;
        return this;
    }

    @Override
    public void onPress() {
        press.run();
    }

    @Override
    public void renderButton(com.mojang.blaze3d.vertex.PoseStack ps, int mx, int my, float pt) {
        GuiGraphics g = new GuiGraphics(ps);
        int x = this.x, y = this.y, w = width, h = height;
        boolean hot = active && isHoveredOrFocused();
        if (kind == Kind.TAB) {
            g.fill(x, y, x + w, y + h, selected ? 0xFF2A0C0D : hot ? 0xFF1E1415 : 0xFF120C0D);
            g.fill(x, y + h - 2, x + w, y + h, selected ? Theme.BLOOD : hot ? 0xFF6E1414 : 0xFF2A1C1E);
        } else {
            int edge = !active ? 0xFF2A2224 : hot ? (kind == Kind.DANGER ? 0xFFE04040 : 0xFFB02424)
                    : kind == Kind.PRIMARY ? 0xFF8E1B1B : kind == Kind.DANGER ? 0xFF6E1414 : 0xFF3E2C2E;
            g.fill(x, y, x + w, y + h, edge);
            int top = hot ? 0xFF3A1416 : kind == Kind.PRIMARY ? 0xFF2E0E10 : 0xFF1C1416;
            int bottom = hot ? 0xFF220A0C : 0xFF0E0A0B;
            g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, top, bottom);
            g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x18FFFFFF);
        }
        Font font = Minecraft.getInstance().font;
        Component c = text.get();
        String s = Theme.fit(font, c.getString(), w - (kind == Kind.TAB ? 2 : 6));
        int color = !active ? Theme.DIM : kind == Kind.DANGER ? (hot ? 0xFFFF6A6A : 0xFFD06060)
                : selected || hot ? Theme.BONE : 0xFFC8BEAC;
        Component draw = s.equals(c.getString()) ? c : new net.minecraft.network.chat.TextComponent(s);
        int tw = font.width(draw);
        g.drawString(font, draw, x + (w - tw) / 2, y + (h - 8) / 2, color, false);
    }

    @Override
    public void updateNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }

    /** A button that steps through choices: "Label: Value". Shift-click goes back. */
    public static class Cycle extends HButton {
        public Cycle(int x, int y, int w, int h, String label, String[] names, int value, IntConsumer set) {
            this(x, y, w, h, label, names, new int[] {Math.max(0, Math.min(names.length - 1, value))}, set);
        }

        private Cycle(int x, int y, int w, int h, String label, String[] names, int[] cur, IntConsumer set) {
            super(x, y, w, h, () -> label.isEmpty() ? new net.minecraft.network.chat.TextComponent(names[cur[0]])
                    : new net.minecraft.network.chat.TextComponent(label + ": ").append(new net.minecraft.network.chat.TextComponent(names[cur[0]])), () -> {
                cur[0] = Screen.hasShiftDown() ? (cur[0] + names.length - 1) % names.length : (cur[0] + 1) % names.length;
                set.accept(cur[0]);
            });
        }
    }

    /** An on/off switch: "Label  ON". */
    public static class Toggle extends HButton {
        public Toggle(int x, int y, int w, int h, String label, boolean value, java.util.function.Consumer<Boolean> set) {
            this(x, y, w, h, label, new boolean[] {value}, set);
        }

        private Toggle(int x, int y, int w, int h, String label, boolean[] cur, java.util.function.Consumer<Boolean> set) {
            super(x, y, w, h, () -> new net.minecraft.network.chat.TextComponent(label), () -> {
                cur[0] = !cur[0];
                set.accept(cur[0]);
            });
            this.cur = cur;
            this.label = label;
        }

        private final boolean[] cur;
        private final String label;

        @Override
        public void renderButton(com.mojang.blaze3d.vertex.PoseStack ps, int mx, int my, float pt) {
            GuiGraphics g = new GuiGraphics(ps);
            int x = this.x, y = this.y, w = width, h = height;
            boolean hot = active && isHoveredOrFocused();
            g.fill(x, y, x + w, y + h, hot ? 0xFFB02424 : 0xFF3E2C2E);
            g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, hot ? 0xFF3A1416 : 0xFF1C1416, hot ? 0xFF220A0C : 0xFF0E0A0B);
            Font font = Minecraft.getInstance().font;
            // switch on the right
            int sw = 22, sx = x + w - sw - 4, sy = y + (h - 10) / 2;
            g.fill(sx, sy, sx + sw, sy + 10, cur[0] ? 0xFF2F5A25 : 0xFF3A1214);
            g.fill(sx + 1, sy + 1, sx + sw - 1, sy + 9, cur[0] ? 0xFF1C3A16 : 0xFF1E0A0B);
            int kx = cur[0] ? sx + sw - 10 : sx + 1;
            g.fill(kx, sy + 1, kx + 9, sy + 9, cur[0] ? Theme.MOSS : 0xFF8E3A3A);
            String s = Theme.fit(font, label, w - sw - 14);
            g.drawString(font, s, x + 5, y + (h - 8) / 2, hot ? Theme.BONE : 0xFFC8BEAC, false);
        }
    }
}
