package com.alexgodly.graves.client;

import java.util.ArrayList;
import java.util.List;

import com.alexgodly.graves.net.Payloads;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Shows everything inside one grave, laid out like the owner's inventory. Click an item to take it. */
public class GraveScreen extends Screen {
    private static final int W = 236, H = 224, S = 18;
    private final Payloads.View v;
    private int left, top;
    private final List<int[]> cells = new ArrayList<>(); // x, y, entry index
    private int extraRows;

    public GraveScreen(Payloads.View v) {
        super(Component.literal("Grave of " + v.owner()));
        this.v = v;
    }

    private int[] cellFor(String slot, int[] accCounter) {
        if (slot.startsWith("inv:")) {
            int i = Integer.parseInt(slot.substring(4));
            if (i >= 0 && i <= 8) return new int[] {48 + i * S, 136};
            if (i >= 9 && i <= 35) return new int[] {48 + ((i - 9) % 9) * S, 76 + ((i - 9) / 9) * S};
            if (i >= 36 && i <= 39) return new int[] {14, 76 + (39 - i) * S};
            if (i == 40) return new int[] {14, 154};
        }
        int n = accCounter[0]++;
        return new int[] {48 + (n % 9) * S, 162 + (n / 9) * S};
    }

    @Override
    protected void init() {
        cells.clear();
        int[] acc = {0};
        for (int i = 0; i < v.items().size(); i++) {
            int[] c = cellFor(v.slots().get(i), acc);
            cells.add(new int[] {c[0], c[1], i});
        }
        extraRows = (acc[0] + 8) / 9;
        int h = H + Math.max(0, extraRows - 1) * S;
        left = (width - W) / 2;
        top = (height - h) / 2;
        int by = top + h - 26;
        int x = left + 8;
        if (v.canTake()) {
            addRenderableWidget(Button.builder(Component.literal("Take all"), b -> send(Payloads.Action.TAKE_ALL, 0))
                    .bounds(x, by, 70, 20).build());
            x += 74;
        }
        if (v.canTeleport()) {
            addRenderableWidget(Button.builder(Component.literal("Teleport"), b -> {
                send(Payloads.Action.TELEPORT, 0);
                onClose();
            }).bounds(x, by, 60, 20).build());
            x += 64;
        }
        if ((v.isOwner() || v.admin()) && v.protectedMinutes() > 0) {
            addRenderableWidget(Button.builder(Component.literal("Open to all"), b -> send(Payloads.Action.OPEN_TO_ALL, 1))
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Let anyone collect it now")))
                    .bounds(x, by, 70, 20).build());
            x += 74;
        }
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> send(Payloads.Action.OPEN_MENU, 0))
                .bounds(left + W - 58, by, 50, 20).build());
    }

    private void send(int action, int index) {
        Payloads.toServer.accept(new Payloads.Action(action, v.id(), index));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        int h = H + Math.max(0, extraRows - 1) * S;
        Theme.panel(g, left, top, W, h);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = left + 10, y = top + 9;
        g.drawString(font, Component.literal("☠ Grave of " + v.owner()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), x, y, 0xFFFFFF);
        g.drawString(font, Component.literal("#" + v.id() + "  " + v.pos().getX() + " " + v.pos().getY() + " " + v.pos().getZ()
                + "  " + Theme.dim(v.dimension())).withStyle(ChatFormatting.GRAY), x, y + 13, 0xFFFFFF);
        g.drawString(font, Component.literal(v.ageMinutes() + " min ago • " + v.xpLevels() + " levels • " + v.items().size() + " stacks")
                .withStyle(ChatFormatting.GRAY), x, y + 25, 0xFFFFFF);
        Component status = v.protectedMinutes() > 0
                ? Component.literal("Protected for " + v.protectedMinutes() + " more min").withStyle(ChatFormatting.YELLOW)
                : Component.literal("Open to everyone").withStyle(ChatFormatting.GREEN);
        g.drawString(font, status, x, y + 37, 0xFFFFFF);
        if (!v.death().isEmpty()) {
            String d = font.plainSubstrByWidth(v.death(), W - 20);
            g.drawString(font, Component.literal(d).withStyle(ChatFormatting.DARK_GRAY), x, y + 49, 0xFFFFFF);
        }
        g.drawString(font, Component.literal("Armor").withStyle(ChatFormatting.DARK_GRAY), left + 8, top + 66, 0xFFFFFF);
        g.drawString(font, Component.literal(v.canTake() ? "Click an item to take it" : "Stand at the grave to take items")
                .withStyle(ChatFormatting.DARK_GRAY), left + 48, top + 66, 0xFFFFFF);
        // empty slot backgrounds
        for (int i = 0; i < 9; i++) Theme.slot(g, left + 48 + i * S, top + 136);
        for (int i = 0; i < 27; i++) Theme.slot(g, left + 48 + (i % 9) * S, top + 76 + (i / 9) * S);
        for (int i = 0; i < 4; i++) Theme.slot(g, left + 14, top + 76 + i * S);
        Theme.slot(g, left + 14, top + 154);
        if (extraRows > 0) {
            g.drawString(font, Component.literal("Accessories").withStyle(ChatFormatting.DARK_GRAY), left + 48, top + 154, 0xFFFFFF);
            for (int i = 0; i < extraRows * 9; i++) Theme.slot(g, left + 48 + (i % 9) * S, top + 162 + (i / 9) * S);
        }
        ItemStack hovered = ItemStack.EMPTY;
        for (int[] c : cells) {
            ItemStack s = v.items().get(c[2]);
            int sx = left + c[0], sy = top + c[1];
            g.renderItem(s, sx + 1, sy + 1);
            g.renderItemDecorations(font, s, sx + 1, sy + 1);
            if (mx >= sx && mx < sx + S && my >= sy && my < sy + S) {
                g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0x80FFFFFF);
                hovered = s;
            }
        }
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (v.canTake()) {
            for (int[] c : cells) {
                int sx = left + c[0], sy = top + c[1];
                if (mx >= sx && mx < sx + S && my >= sy && my < sy + S) {
                    send(Payloads.Action.TAKE, c[2]);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
