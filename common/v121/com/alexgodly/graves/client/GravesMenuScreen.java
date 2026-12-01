package com.alexgodly.graves.client;

import java.util.List;

import com.alexgodly.graves.GraveStyles;
import com.alexgodly.graves.net.Payloads;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The graves menu: your graves, history, grave style and (admins) every grave and the settings. */
public class GravesMenuScreen extends Screen {
    public static final int MINE = 0, HISTORY = 1, STYLE = 2, ALL = 3, SETTINGS = 4;
    static int lastTab = MINE;

    private static final int W = 320, ROW = 26;
    private final Payloads.Menu m;
    private int tab;
    private int scroll;
    private int left, top, listTop, listRows, h;

    public GravesMenuScreen(Payloads.Menu m) {
        super(Component.literal("Graves"));
        this.m = m;
        this.tab = (lastTab >= ALL && !m.admin()) ? MINE : lastTab;
    }

    private List<Payloads.Row> rows() {
        return switch (tab) {
            case HISTORY -> m.history();
            case ALL -> m.all();
            default -> m.mine();
        };
    }

    @Override
    protected void init() {
        h = Math.min(height - 20, 250);
        left = (width - W) / 2;
        top = (height - h) / 2;
        listTop = top + 52;
        listRows = Math.max(1, (h - 62) / ROW);
        String[] names = m.admin() ? new String[] {"My graves", "History", "Grave style", "All graves", "Settings"}
                : new String[] {"My graves", "History", "Grave style"};
        int tw = (W - 12) / names.length;
        for (int i = 0; i < names.length; i++) {
            final int t = i;
            Button b = Button.builder(Component.literal(names[i]), x -> {
                tab = t;
                lastTab = t;
                scroll = 0;
                rebuildWidgets();
            }).bounds(left + 6 + i * tw, top + 22, tw - 2, 20).build();
            b.active = tab != i;
            addRenderableWidget(b);
        }
        if (tab == STYLE) {
            initStyles();
            return;
        }
        if (tab == SETTINGS) {
            addRenderableWidget(Button.builder(Component.literal("Open settings"),
                    b -> minecraft.setScreen(new GravesSettingsScreen(this, m.settingsJson(), true)))
                    .bounds(left + W / 2 - 60, listTop + 30, 120, 20).build());
            return;
        }
        List<Payloads.Row> rows = rows();
        scroll = Math.max(0, Math.min(scroll, rows.size() - listRows));
        for (int i = 0; i < listRows && scroll + i < rows.size(); i++) {
            Payloads.Row r = rows.get(scroll + i);
            int y = listTop + i * ROW + 3;
            int x = left + W - 8;
            if (tab == ALL) {
                x -= 46;
                addRenderableWidget(Button.builder(Component.literal("Delete").withStyle(ChatFormatting.RED), b -> confirmDelete(r))
                        .bounds(x, y, 44, 20).build());
                x -= 50;
                addRenderableWidget(Button.builder(Component.literal("Restore"), b -> send(Payloads.Action.RESTORE, r.id()))
                        .tooltip(Tooltip.create(Component.literal("Give everything back to the owner (must be online)"))).bounds(x, y, 48, 20).build());
            }
            if ((tab == MINE && r.protectedMinutes() > 0)) {
                x -= 40;
                addRenderableWidget(Button.builder(Component.literal("Open"), b -> send(Payloads.Action.OPEN_TO_ALL, r.id()))
                        .tooltip(Tooltip.create(Component.literal("Let anyone collect it now"))).bounds(x, y, 38, 20).build());
            }
            if (r.active() && m.canTeleport()) {
                x -= 30;
                addRenderableWidget(Button.builder(Component.literal("TP"), b -> {
                    send(Payloads.Action.TELEPORT, r.id());
                    onClose();
                }).bounds(x, y, 28, 20).build());
            }
            if (r.active()) {
                x -= 42;
                addRenderableWidget(Button.builder(Component.literal("Items"), b -> send(Payloads.Action.VIEW, r.id()))
                        .bounds(x, y, 40, 20).build());
            }
        }
    }

    private static final int CELL = 22;

    private int styleCols() {
        return (W - 16) / CELL;
    }

    private int styleRowsVisible() {
        return Math.max(1, (h - 62 - 14) / CELL);
    }

    private int styleRowsTotal() {
        return (GraveStyles.COUNT + 1 + styleCols() - 1) / styleCols();
    }

    private void initStyles() {
        scroll = Math.max(0, Math.min(scroll, styleRowsTotal() - styleRowsVisible()));
    }

    /** Cell index under the mouse: 0 = random, i + 1 = style i, -1 = none. */
    private int styleAt(double mx, double my) {
        int cols = styleCols();
        int x0 = left + (W - cols * CELL) / 2, y0 = listTop + 12;
        if (mx < x0 || my < y0) return -1;
        int c = (int) ((mx - x0) / CELL), r = (int) ((my - y0) / CELL);
        if (c >= cols || r >= styleRowsVisible()) return -1;
        int i = (r + scroll) * cols + c;
        return i <= GraveStyles.COUNT ? i : -1;
    }

    private void renderStyles(GuiGraphics g, int mx, int my) {
        int cols = styleCols();
        int x0 = left + (W - cols * CELL) / 2, y0 = listTop + 12;
        g.drawString(font, Component.literal("Click a grave to use it. Crafted ones work too: right-click one in the air.").withStyle(ChatFormatting.GRAY),
                left + 8, listTop - 4, 0xFFFFFF);
        int hover = styleAt(mx, my);
        for (int r = 0; r < styleRowsVisible(); r++) {
            for (int c = 0; c < cols; c++) {
                int i = (r + scroll) * cols + c;
                if (i > GraveStyles.COUNT) break;
                int x = x0 + c * CELL, y = y0 + r * CELL;
                Theme.row(g, x, y, CELL - 2, CELL - 2, i == hover);
                if (m.style() == i) {
                    g.renderOutline(x - 1, y - 1, CELL, CELL, 0xFFFFC040);
                }
                if (i == 0) {
                    g.drawCenteredString(font, Component.literal("?").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), x + 10, y + 6, 0xFFFFFF);
                } else if (i - 1 < com.alexgodly.graves.Graves.STYLE_ITEMS.size()) {
                    g.renderItem(new net.minecraft.world.item.ItemStack(com.alexgodly.graves.Graves.STYLE_ITEMS.get(i - 1).get()), x + 2, y + 2);
                }
            }
        }
        String cur = m.style() == 0 ? "Random" : GraveStyles.NAMES[Math.min(GraveStyles.COUNT, m.style()) - 1];
        g.drawString(font, Component.literal("Your style: ").withStyle(ChatFormatting.GRAY).append(Component.literal(cur).withStyle(ChatFormatting.GOLD)),
                left + 8, top + h - 12, 0xFFFFFF);
        if (styleRowsTotal() > styleRowsVisible()) {
            g.drawString(font, Component.literal("scroll for more").withStyle(ChatFormatting.DARK_GRAY), left + W - 80, top + h - 12, 0xFFFFFF);
        }
        if (hover >= 0) {
            java.util.List<Component> tip = new java.util.ArrayList<>();
            if (hover == 0) {
                tip.add(Component.literal("Random").withStyle(ChatFormatting.YELLOW));
                tip.add(Component.literal("A different style every time you die").withStyle(ChatFormatting.GRAY));
            } else {
                String t = GraveStyles.THEMES[GraveStyles.THEME[hover - 1]];
                tip.add(Component.literal(GraveStyles.NAMES[hover - 1]).withStyle(ChatFormatting.GOLD));
                tip.add(Component.literal(Character.toUpperCase(t.charAt(0)) + t.substring(1)).withStyle(ChatFormatting.DARK_PURPLE));
            }
            g.renderComponentTooltip(font, tip, mx, my);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (tab == STYLE && button == 0) {
            int i = styleAt(mx, my);
            if (i >= 0 && i != m.style()) {
                send(Payloads.Action.SET_STYLE, 0, i);
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void confirmDelete(Payloads.Row r) {
        minecraft.setScreen(new ConfirmScreen(yes -> {
            if (yes) send(Payloads.Action.DELETE, r.id());
            else minecraft.setScreen(this);
        }, Component.literal("Delete grave #" + r.id() + " of " + r.owner() + "?"),
                Component.literal("Everything inside it is gone forever. This can't be undone.")));
    }

    private void send(int action, int grave) {
        send(action, grave, 0);
    }

    private void send(int action, int grave, int index) {
        Payloads.toServer.accept(new Payloads.Action(action, grave, index));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int max = tab == STYLE ? Math.max(0, styleRowsTotal() - styleRowsVisible()) : Math.max(0, rows().size() - listRows);
        int ns = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy)));
        if (ns != scroll) {
            scroll = ns;
            rebuildWidgets();
        }
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        Theme.panel(g, left, top, W, h);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawString(font, Component.literal("☠ Graves").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), left + 8, top + 8, 0xFFFFFF);
        if (tab == STYLE) {
            renderStyles(g, mx, my);
            return;
        }
        if (tab == SETTINGS) {
            g.drawCenteredString(font, Component.literal("Server settings for graves (admins only)").withStyle(ChatFormatting.GRAY), left + W / 2, listTop + 10, 0xFFFFFF);
            return;
        }
        List<Payloads.Row> rows = rows();
        if (rows.isEmpty()) {
            g.drawCenteredString(font, Component.literal(tab == HISTORY ? "No deaths yet." : "No graves.").withStyle(ChatFormatting.GRAY),
                    left + W / 2, listTop + 20, 0xFFFFFF);
        }
        for (int i = 0; i < listRows && scroll + i < rows.size(); i++) {
            Payloads.Row r = rows.get(scroll + i);
            int y = listTop + i * ROW;
            boolean hover = mx >= left + 4 && mx < left + W - 4 && my >= y && my < y + ROW - 2;
            Theme.row(g, left + 4, y, W - 8, ROW - 2, hover);
            g.renderItem(Theme.head(r.owner()), left + 8, y + 4);
            String title = "#" + r.id() + "  " + r.pos().getX() + " " + r.pos().getY() + " " + r.pos().getZ();
            if (tab == ALL) title = r.owner() + "  " + title;
            g.drawString(font, Component.literal(title).withStyle(ChatFormatting.YELLOW), left + 28, y + 3, 0xFFFFFF);
            String sub = Theme.dim(r.dimension()) + " • " + r.stacks() + " stacks • " + r.ageMinutes() + " min ago";
            Component state;
            if (!r.active()) state = Component.literal(r.state().toLowerCase()).withStyle(ChatFormatting.AQUA);
            else if (r.protectedMinutes() > 0) state = Component.literal("protected " + r.protectedMinutes() + "m").withStyle(ChatFormatting.GOLD);
            else state = Component.literal("open").withStyle(ChatFormatting.GREEN);
            g.drawString(font, Component.literal(sub + " • ").withStyle(ChatFormatting.GRAY).append(state), left + 28, y + 13, 0xFFFFFF);
        }
        if (rows.size() > listRows) {
            g.drawString(font, Component.literal((scroll + 1) + "-" + Math.min(rows.size(), scroll + listRows) + " of " + rows.size() + " (scroll)")
                    .withStyle(ChatFormatting.DARK_GRAY), left + 8, top + h - 10, 0xFFFFFF);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
