package com.alexgodly.graves.client;

import java.util.ArrayList;
import java.util.List;

import com.alexgodly.graves.net.Payloads;

import com.alexgodly.graves.client.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Shows everything inside one grave, laid out like the owner's inventory. Click an item to take it. */
public class GraveScreen extends Screen {
    private static final int W = 232, S = 18;
    /** Inventory grid left edge and the armor column, relative to the panel. */
    private static final int GX = 40, AX = 12;
    private final Payloads.View v;
    private int left, top, h;
    /** Positions relative to the panel: x, y, entry index. Accessories use row numbers for y. */
    private final List<int[]> cells = new ArrayList<>();
    private final List<int[]> accCells = new ArrayList<>();
    private int accRows, accVisible, accScroll;
    private int gridY, accY;

    public GraveScreen(Payloads.View v) {
        super(new net.minecraft.network.chat.TextComponent("Grave of " + v.owner()));
        this.v = v;
    }

    @Override
    protected void init() {
        cells.clear();
        accCells.clear();
        gridY = Theme.HEADER + 48;
        int acc = 0;
        for (int i = 0; i < v.items().size(); i++) {
            String slot = v.slots().get(i);
            int[] c = null;
            if (slot.startsWith("inv:")) {
                int n = Integer.parseInt(slot.substring(4));
                if (n >= 0 && n <= 8) c = new int[] {GX + n * S, gridY + 3 * S + 4};
                else if (n >= 9 && n <= 35) c = new int[] {GX + ((n - 9) % 9) * S, gridY + ((n - 9) / 9) * S};
                else if (n >= 36 && n <= 39) c = new int[] {AX, gridY + (39 - n) * S};
                else if (n == 40) c = new int[] {AX, gridY + 4 * S + 4};
            }
            if (c != null) {
                cells.add(new int[] {c[0], c[1], i});
            } else {
                accCells.add(new int[] {acc % 9, acc / 9, i});
                acc++;
            }
        }
        accRows = (acc + 8) / 9;
        int base = gridY + 5 * S + 6; // under the hotbar and the offhand slot
        accY = base + 10;
        int buttons = 20 + 8;
        int room = Math.max(1, (height - 16 - accY - buttons) / S);
        accVisible = Math.min(accRows, room);
        accScroll = Math.max(0, Math.min(accScroll, accRows - accVisible));
        h = (accRows > 0 ? accY + accVisible * S + 4 : base) + buttons;
        left = (width - W) / 2;
        top = Math.max(4, (height - h) / 2);

        List<HButton> row = new ArrayList<>();
        if (v.canTake()) row.add(HButton.of(0, 0, 0, 20, "Take all", () -> send(Payloads.Action.TAKE_ALL, 0)).kind(HButton.Kind.PRIMARY));
        if (v.canTeleport()) row.add(HButton.of(0, 0, 0, 20, "Teleport", () -> {
            send(Payloads.Action.TELEPORT, 0);
            onClose();
        }));
        if ((v.isOwner() || v.admin()) && v.protectedMinutes() > 0) {
            row.add(HButton.of(0, 0, 0, 20, "Open to all", () -> send(Payloads.Action.OPEN_TO_ALL, 1)).tip("Let anyone collect it now"));
        }
        row.add(HButton.of(0, 0, 0, 20, "Back", () -> send(Payloads.Action.OPEN_MENU, 0)));
        int gap = 4, bw = (W - 16 - gap * (row.size() - 1)) / row.size();
        for (int i = 0; i < row.size(); i++) {
            HButton b = row.get(i);
            b.x = left + 8 + i * (bw + gap);
            b.y = top + h - 26;
            b.setWidth(bw);
            addRenderableWidget(b);
        }
    }

    private void send(int action, int index) {
        Payloads.toServer.accept(new Payloads.Action(action, v.id(), index));
    }

    @Override
    public void renderBackground(com.mojang.blaze3d.vertex.PoseStack ps) {
        GuiGraphics g = new GuiGraphics(ps);
        Theme.backdrop(g, width, height);
        Theme.panel(g, font, left, top, W, h, null);
    }

    private boolean over(int mx, int my, int x, int y) {
        return mx >= x && mx < x + S && my >= y && my < y + S;
    }

    @Override
    public void render(com.mojang.blaze3d.vertex.PoseStack ps, int mx, int my, float pt) {
        GuiGraphics g = new GuiGraphics(ps);
        renderBackground(ps);
        super.render(ps, mx, my, pt);
        // title: owner's head and name
        g.renderItem(Theme.head(v.owner()), left + 4, top + 2);
        g.drawString(font, Theme.fit(font, "Grave of " + v.owner(), W - 70), left + 24, top + 6, Theme.BONE, true);
        String id = "#" + v.id();
        g.drawString(font, id, left + W - 8 - font.width(id), top + 6, Theme.ASH, false);

        int x = left + 8, y = top + Theme.HEADER + 7;
        String where = v.pos().getX() + ", " + v.pos().getY() + ", " + v.pos().getZ() + "  ·  " + Theme.dim(v.dimension())
                + "  ·  " + v.ageMinutes() + " min ago";
        g.drawString(font, Theme.fit(font, where, W - 16), x, y, Theme.ASH, false);
        String status = v.protectedMinutes() > 0 ? "Protected for " + v.protectedMinutes() + " more min" : "Open to everyone";
        g.drawString(font, status, x, y + 10, v.protectedMinutes() > 0 ? Theme.CANDLE : Theme.MOSS, false);
        String stats = v.xpLevels() + " levels  ·  " + v.items().size() + " stacks";
        g.drawString(font, stats, left + W - 8 - font.width(stats), y + 10, Theme.ASH, false);
        if (!v.death().isEmpty()) {
            String d = Theme.fit(font, v.death(), W - 16);
            g.drawString(font, d, x, y + 20, Theme.BLOOD, false);
            if (!d.equals(v.death()) && my >= y + 19 && my < y + 29 && mx >= x && mx < left + W - 8) {
                g.renderTooltip(font, new net.minecraft.network.chat.TextComponent(v.death()), mx, my);
            }
        }

        // section titles
        int ly = top + gridY - 10;
        Theme.label(g, font, "Armor", left + AX - 2, ly, GX - AX - 2);
        Theme.label(g, font, v.canTake() ? "Inventory · click to take" : "Inventory · go to the grave to take", left + GX, ly, 9 * S);

        // empty slots
        for (int i = 0; i < 27; i++) Theme.slot(g, left + GX + (i % 9) * S, top + gridY + (i / 9) * S);
        for (int i = 0; i < 9; i++) Theme.slot(g, left + GX + i * S, top + gridY + 3 * S + 4);
        for (int i = 0; i < 4; i++) Theme.slot(g, left + AX, top + gridY + i * S);
        Theme.slot(g, left + AX, top + gridY + 4 * S + 4);
        if (accRows > 0) {
            Theme.label(g, font, "Accessories", left + GX, top + accY - 10, 9 * S);
            for (int i = 0; i < accVisible * 9; i++) Theme.slot(g, left + GX + (i % 9) * S, top + accY + (i / 9) * S);
            Theme.scrollbar(g, left + GX + 9 * S + 3, top + accY, accVisible * S, accScroll, accRows - accVisible, accVisible);
        }

        ItemStack hovered = ItemStack.EMPTY;
        for (int[] c : cells) {
            int sx = left + c[0], sy = top + c[1];
            boolean hot = over(mx, my, sx, sy);
            if (hot) Theme.slot(g, sx, sy, true);
            ItemStack s = v.items().get(c[2]);
            g.renderItem(s, sx + 1, sy + 1);
            g.renderItemDecorations(font, s, sx + 1, sy + 1);
            if (hot) hovered = s;
        }
        for (int[] c : accCells) {
            int r = c[1] - accScroll;
            if (r < 0 || r >= accVisible) continue;
            int sx = left + GX + c[0] * S, sy = top + accY + r * S;
            boolean hot = over(mx, my, sx, sy);
            if (hot) Theme.slot(g, sx, sy, true);
            ItemStack s = v.items().get(c[2]);
            g.renderItem(s, sx + 1, sy + 1);
            g.renderItemDecorations(font, s, sx + 1, sy + 1);
            if (hot) hovered = s;
        }
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (v.canTake()) {
            for (int[] c : cells) {
                if (over((int) mx, (int) my, left + c[0], top + c[1])) {
                    send(Payloads.Action.TAKE, c[2]);
                    return true;
                }
            }
            for (int[] c : accCells) {
                int r = c[1] - accScroll;
                if (r >= 0 && r < accVisible && over((int) mx, (int) my, left + GX + c[0] * S, top + accY + r * S)) {
                    send(Payloads.Action.TAKE, c[2]);
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dy) {
        int max = accRows - accVisible;
        if (max > 0) {
            accScroll = Math.max(0, Math.min(max, accScroll - (int) Math.signum(dy)));
            return true;
        }
        return super.mouseScrolled(mx, my, dy);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
