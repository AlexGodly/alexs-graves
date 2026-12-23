package com.alexgodly.graves.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.lwjgl.glfw.GLFW;

import com.alexgodly.graves.Crafting;
import com.alexgodly.graves.GraveStyles;
import com.alexgodly.graves.Graves;
import com.alexgodly.graves.StyleItem;
import com.alexgodly.graves.Themed;
import com.alexgodly.graves.net.Payloads;

import net.minecraft.ChatFormatting;
import com.alexgodly.graves.client.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** The graves menu: your graves, history, grave style, recipes and (admins) every grave and the settings. Every list can be searched. */
public class GravesMenuScreen extends Screen {
    public static final int MINE = 0, HISTORY = 1, STYLE = 2, RECIPES = 3, ALL = 4, SETTINGS = 5;
    static int lastTab = MINE;
    /** Search text and filter choices per tab, kept until the game closes. */
    private static final Map<Integer, String> SEARCH = new HashMap<>();
    private static final Map<Integer, Integer> FILTER = new HashMap<>();
    private static final Map<Integer, Integer> SORT = new HashMap<>();
    private static boolean canCraftOnly = false;
    private static boolean searchFocused = false;

    private static final int W = 340, ROW = 26, CELL = 22, RCELL = 20;
    private final Payloads.Menu m;
    private int tab;
    private int scroll;
    private int left, top, listTop, listRows, h;
    private EditBox search;
    private List<Payloads.Row> shownRows = new ArrayList<>();
    private List<Integer> shownStyles = new ArrayList<>();
    private List<Crafting.Entry> recipes = new ArrayList<>();
    private List<Crafting.Entry> shownRecipes = new ArrayList<>();
    private Crafting.Entry selected;
    private int canMake;
    private boolean[] have = new boolean[9];
    private int tickCount;

    public GravesMenuScreen(Payloads.Menu m) {
        super(new net.minecraft.network.chat.TextComponent("Graves"));
        this.m = m;
        this.tab = (lastTab >= ALL && !m.admin()) ? MINE : lastTab;
    }

    // ---------------------------------------------------------------- filters
    private static final String[] MINE_FILTERS = {"All", "Protected", "Open"};
    private static final String[] HISTORY_FILTERS = {"All", "Claimed", "Collected", "Carried", "Expired", "Deleted", "Restored"};
    private static final String[] ALL_FILTERS = {"All", "Active", "Finished"};
    private static final String[] SORTS = {"Newest", "Oldest", "Nearest", "Most items"};
    private static final String[] CATEGORIES = {"All", "Grave styles", "Corpses", "Coffins", "Decor"};

    private String text() {
        return SEARCH.getOrDefault(tab, "").toLowerCase(Locale.ROOT).trim();
    }

    private int filter() {
        return FILTER.getOrDefault(tab, 0);
    }

    private int sort() {
        return SORT.getOrDefault(tab, 0);
    }

    private static String themeName(int t) {
        String n = GraveStyles.THEMES[t];
        return n.equals("aether") ? "Sky" : Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    /** Theme filter choices: 0 = all, 1 = favourites, 2.. = themes. */
    private static String themeFilterName(int f) {
        return f == 0 ? "All themes" : f == 1 ? "★ Favourites" : themeName(f - 2);
    }

    private static boolean themeMatches(int f, int style) {
        if (f == 0) return true;
        if (f == 1) return ClientPrefs.get().favourites.contains(GraveStyles.KEYS[style]);
        return GraveStyles.THEME[style] == f - 2;
    }

    private static boolean themedMatches(int f, Themed t) {
        if (f == 0) return true;
        String key = t.key();
        if (f == 1) return ClientPrefs.get().favourites.contains(key);
        return t.theme() == f - 2;
    }

    private double distance(Payloads.Row r) {
        if (minecraft == null || minecraft.player == null) return Double.MAX_VALUE;
        if (!minecraft.player.level.dimension().location().toString().equals(r.dimension())) return Double.MAX_VALUE;
        return minecraft.player.blockPosition().distSqr(r.pos());
    }

    private void refresh() {
        String q = text();
        if (tab == MINE || tab == HISTORY || tab == ALL) {
            List<Payloads.Row> src = tab == HISTORY ? m.history() : tab == ALL ? m.all() : m.mine();
            List<Payloads.Row> out = new ArrayList<>();
            int f = filter();
            for (Payloads.Row r : src) {
                String st = r.state().toLowerCase(Locale.ROOT);
                if (tab == MINE && f == 1 && !(r.active() && !r.open())) continue;
                if (tab == MINE && f == 2 && !r.open()) continue;
                if (tab == HISTORY && f > 0 && !st.contains(HISTORY_FILTERS[f].toLowerCase(Locale.ROOT))) continue;
                if (tab == ALL && f == 1 && !r.active()) continue;
                if (tab == ALL && f == 2 && r.active()) continue;
                if (!q.isEmpty()) {
                    String hay = ("#" + r.id() + " " + r.owner() + " " + r.dimension() + " " + Theme.dim(r.dimension()) + " "
                            + r.pos().getX() + " " + r.pos().getY() + " " + r.pos().getZ() + " " + st).toLowerCase(Locale.ROOT);
                    if (!hay.contains(q)) continue;
                }
                out.add(r);
            }
            Comparator<Payloads.Row> c = switch (sort()) {
                case 1 -> Comparator.comparingInt(Payloads.Row::id);
                case 2 -> Comparator.comparingDouble(this::distance);
                case 3 -> Comparator.comparingInt(Payloads.Row::stacks).reversed();
                default -> Comparator.comparingInt(Payloads.Row::id).reversed();
            };
            out.sort(c);
            shownRows = out;
        } else if (tab == STYLE) {
            List<Integer> out = new ArrayList<>();
            for (int i = 0; i < GraveStyles.COUNT; i++) {
                if (!themeMatches(filter(), i)) continue;
                if (!q.isEmpty() && !GraveStyles.NAMES[i].toLowerCase(Locale.ROOT).contains(q)
                        && !GraveStyles.THEMES[GraveStyles.THEME[i]].contains(q)) continue;
                out.add(i);
            }
            shownStyles = out;
        } else if (tab == RECIPES) {
            if (recipes.isEmpty() && minecraft != null && minecraft.level != null) {
                recipes = Crafting.all(minecraft.level.getRecipeManager(), minecraft.level.registryAccess());
            }
            List<Crafting.Entry> out = new ArrayList<>();
            int cat = filter();
            int th = SORT.getOrDefault(RECIPES, 0);
            for (Crafting.Entry e : recipes) {
                Themed t = e.result().getItem() instanceof Themed tt ? tt : null;
                String c = category(e.result());
                if (cat == 1 && !c.equals(Themed.GRAVE)) continue;
                if (cat == 2 && !c.equals(Themed.CORPSE)) continue;
                if (cat == 3 && !c.equals(Themed.COFFIN)) continue;
                if (cat == 4 && !c.equals(Themed.DECOR)) continue;
                if (th == 1 && !ClientPrefs.get().favourites.contains(favKey(e.result()))) continue;
                if (th > 1 && !(t != null && themedMatches(th, t))) continue;
                if (!q.isEmpty() && !matchesRecipe(e, q)) continue;
                if (canCraftOnly && minecraft.player != null && Crafting.canMake(e, minecraft.player.getInventory()) == 0) continue;
                out.add(e);
            }
            shownRecipes = out;
            if (selected != null && !out.contains(selected)) selected = null;
            if (selected == null && !out.isEmpty()) selected = out.get(0);
            updateSelected();
        }
    }

    /** Which recipe category an item belongs to; the random pickers go with what they pick from. */
    private static String category(ItemStack stack) {
        if (stack.getItem() instanceof Themed t) return t.category();
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem bi && bi.getBlock() instanceof com.alexgodly.graves.SkinCorpseBlock) return Themed.CORPSE;
        String id = net.minecraft.core.Registry.ITEM.getKey(stack.getItem()).getPath();
        if (id.contains("corpse")) return Themed.CORPSE;
        if (id.contains("coffin") || id.contains("casket") || id.contains("sarcophagus")) return Themed.COFFIN;
        if (id.contains("decor")) return Themed.DECOR;
        return Themed.GRAVE;
    }

    /** The key a favourite is saved under: the style key for styled items, the item id for everything else. */
    private static String favKey(ItemStack stack) {
        if (stack.getItem() instanceof Themed t) return t.key();
        return net.minecraft.core.Registry.ITEM.getKey(stack.getItem()).getPath();
    }

    private static boolean matchesRecipe(Crafting.Entry e, String q) {
        if (e.result().getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)) return true;
        for (Ingredient ing : e.grid()) {
            for (ItemStack s : ing.getItems()) {
                if (s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)) return true;
            }
        }
        return false;
    }

    private void updateSelected() {
        if (selected == null || minecraft == null || minecraft.player == null) {
            canMake = 0;
            have = new boolean[9];
            return;
        }
        canMake = Crafting.canMake(selected, minecraft.player.getInventory());
        have = Crafting.have(selected, minecraft.player.getInventory());
    }

    // ---------------------------------------------------------------- layout
    @Override
    protected void init() {
        h = Math.min(height - 20, 262);
        left = (width - W) / 2;
        top = (height - h) / 2;
        listTop = top + 70;
        listRows = Math.max(1, (h - 84) / ROW);
        String[] names = m.admin() ? new String[] {"My graves", "History", "Style", "Recipes", "All graves", "Settings"}
                : new String[] {"My graves", "History", "Grave style", "Recipes"};
        int tw = (W - 8) / names.length;
        for (int i = 0; i < names.length; i++) {
            final int t = i;
            HButton b = HButton.of(left + 4 + i * tw, top + Theme.HEADER + 4, tw - 1, 18, names[i], () -> {
                if (tab == t) return;
                tab = t;
                lastTab = t;
                scroll = 0;
                searchFocused = false;
                this.init(this.minecraft, this.width, this.height);
            }).kind(HButton.Kind.TAB);
            b.selected = tab == i;
            addRenderableWidget(b);
        }
        if (tab == SETTINGS) {
            addRenderableWidget(HButton.of(left + W / 2 - 60, listTop + 20, 120, 20, "Open settings",
                    () -> minecraft.setScreen(new GravesSettingsScreen(this, m.settingsJson(), true))).kind(HButton.Kind.PRIMARY));
            return;
        }
        // search box and filters
        search = new EditBox(font, left + 12, top + 50, 102, 10, new net.minecraft.network.chat.TextComponent("Search"));
        search.setBordered(false);
        search.setTextColor(Theme.BONE);
        search.setValue(SEARCH.getOrDefault(tab, ""));
        search.setResponder(s -> {
            if (s.equals(SEARCH.getOrDefault(tab, ""))) return;
            SEARCH.put(tab, s);
            scroll = 0;
            searchFocused = true;
            this.init(this.minecraft, this.width, this.height);
        });
        addRenderableWidget(search);
        if (searchFocused) {
            setFocused(search);
            search.setFocus(true);
        }
        int fx = left + 124;
        if (tab == MINE || tab == HISTORY || tab == ALL) {
            String[] fl = tab == MINE ? MINE_FILTERS : tab == HISTORY ? HISTORY_FILTERS : ALL_FILTERS;
            addRenderableWidget(cycle(fx, 100, "Show", fl, filter(), v -> FILTER.put(tab, v)));
            String[] so = tab == HISTORY ? new String[] {"Newest", "Oldest"} : SORTS;
            addRenderableWidget(cycle(fx + 104, 104, "Sort", so, Math.min(sort(), so.length - 1), v -> SORT.put(tab, v)));
        } else if (tab == STYLE) {
            String[] th = new String[GraveStyles.THEMES.length + 2];
            for (int i = 0; i < th.length; i++) th[i] = themeFilterName(i);
            addRenderableWidget(cycle(fx, 130, "Theme", th, filter(), v -> FILTER.put(tab, v)));
        } else if (tab == RECIPES) {
            addRenderableWidget(cycle(fx, 64, "", CATEGORIES, Math.min(filter(), CATEGORIES.length - 1), v -> FILTER.put(tab, v)));
            String[] th = new String[GraveStyles.THEMES.length + 2];
            for (int i = 0; i < th.length; i++) th[i] = themeFilterName(i);
            addRenderableWidget(cycle(fx + 66, 76, "", th, SORT.getOrDefault(RECIPES, 0), v -> SORT.put(RECIPES, v)));
            addRenderableWidget(new HButton.Cycle(fx + 144, top + 46, 56, 18, "", new String[] {"All", "Craftable"}, canCraftOnly ? 1 : 0, v -> {
                canCraftOnly = v == 1;
                scroll = 0;
                this.init(this.minecraft, this.width, this.height);
            }).tip("Show everything, or only what you can craft right now"));
        }
        refresh();
        if (tab == RECIPES) {
            initRecipes();
            return;
        }
        if (tab == STYLE) {
            scroll = Math.max(0, Math.min(scroll, styleRowsTotal() - styleRowsVisible()));
            return;
        }
        List<Payloads.Row> rows = shownRows;
        scroll = Math.max(0, Math.min(scroll, rows.size() - listRows));
        rowTextEnd.clear();
        for (int i = 0; i < listRows && scroll + i < rows.size(); i++) {
            Payloads.Row r = rows.get(scroll + i);
            int y = listTop + i * ROW + 3;
            int x = left + W - 8;
            if (tab == ALL) {
                x -= 46;
                addRenderableWidget(HButton.of(x, y, 44, 18, "Delete", () -> confirmDelete(r)).kind(HButton.Kind.DANGER));
                x -= 50;
                addRenderableWidget(HButton.of(x, y, 48, 18, "Restore", () -> send(Payloads.Action.RESTORE, r.id()))
                        .tip("Give everything back to the owner (must be online)"));
            }
            if (tab == MINE && r.active()) {
                x -= 46;
                addRenderableWidget(HButton.of(x, y, 44, 18, r.carryAll() ? "§aCarry" : "§7Carry", () -> send(Payloads.Action.CARRY_ALL, r.id()))
                        .tip(r.carryAll() ? "Anyone can pick it up and bring it to you. Click to allow only players you let carry it."
                                : "Only players you let carry it can pick it up. Click to let anyone carry it to you."));
                x -= 46;
                addRenderableWidget(HButton.of(x, y, 44, 18, r.open() ? "§aOpen" : "§6Closed", () -> send(Payloads.Action.OPEN_TO_ALL, r.id()))
                        .tip(r.open() ? "Anyone can take the items. Click to close it to everyone but you."
                                : "Only you (and players you let in) can open it. Click to open it to everyone."));
                if (r.requests() > 0) {
                    x -= 30;
                    addRenderableWidget(HButton.of(x, y, 28, 18, "§e✉" + r.requests(), () -> send(Payloads.Action.VIEW, r.id())).kind(HButton.Kind.PRIMARY)
                            .tip(r.requests() + (r.requests() == 1 ? " player is" : " players are") + " asking for access. Click to let them carry, collect or deny."));
                }
            }
            if (r.active() && m.canTeleport()) {
                x -= 30;
                addRenderableWidget(HButton.of(x, y, 28, 18, "TP", () -> {
                    send(Payloads.Action.TELEPORT, r.id());
                    onClose();
                }).tip("Teleport to this grave"));
            }
            if (r.active()) {
                x -= 42;
                addRenderableWidget(HButton.of(x, y, 40, 18, "Items", () -> send(Payloads.Action.VIEW, r.id())).kind(HButton.Kind.PRIMARY));
            }
            rowTextEnd.add(x - 6);
        }
    }

    /** Where the text of each shown row has to stop, so it never runs under that row's buttons. */
    private final List<Integer> rowTextEnd = new ArrayList<>();

    private HButton cycle(int x, int w, String label, String[] names, int value, java.util.function.IntConsumer set) {
        return new HButton.Cycle(x, top + 46, w, 18, label, names, value, v -> {
            set.accept(v);
            scroll = 0;
            this.init(this.minecraft, this.width, this.height);
        });
    }

    // ---------------------------------------------------------------- grave style grid
    private int styleCols() {
        return (W - 16) / CELL;
    }

    private int styleRowsVisible() {
        return Math.max(1, (h - 84 - 14) / CELL);
    }

    private int styleCells() {
        return shownStyles.size() + 1;
    }

    private int styleRowsTotal() {
        return (styleCells() + styleCols() - 1) / styleCols();
    }

    /** Cell under the mouse: 0 = random, i + 1 = style i, -1 = none. */
    private int styleAt(double mx, double my) {
        int cols = styleCols();
        int x0 = left + (W - cols * CELL) / 2, y0 = listTop + 2;
        if (mx < x0 || my < y0) return -1;
        int c = (int) ((mx - x0) / CELL), r = (int) ((my - y0) / CELL);
        if (c >= cols || r >= styleRowsVisible()) return -1;
        int i = (r + scroll) * cols + c;
        if (i >= styleCells()) return -1;
        return i == 0 ? 0 : shownStyles.get(i - 1) + 1;
    }

    private void renderStyles(GuiGraphics g, int mx, int my) {
        int cols = styleCols();
        int x0 = left + (W - cols * CELL) / 2, y0 = listTop + 2;
        int hover = styleAt(mx, my);
        for (int r = 0; r < styleRowsVisible(); r++) {
            for (int c = 0; c < cols; c++) {
                int i = (r + scroll) * cols + c;
                if (i >= styleCells()) break;
                int cell = i == 0 ? 0 : shownStyles.get(i - 1) + 1;
                int x = x0 + c * CELL, y = y0 + r * CELL;
                Theme.row(g, x, y, CELL - 2, CELL - 2, cell == hover);
                if (m.style() == cell) g.renderOutline(x - 1, y - 1, CELL, CELL, 0xFFFFC040);
                if (cell == 0) {
                    g.drawCenteredString(font, new net.minecraft.network.chat.TextComponent("?").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD), x + 10, y + 6, 0xFFFFFF);
                } else {
                    g.renderItem(new ItemStack(Graves.STYLE_ITEMS.get(cell - 1).get()), x + 2, y + 2);
                    if (ClientPrefs.get().favourites.contains(GraveStyles.KEYS[cell - 1])) {
                        g.pose().pushPose();
                        g.pose().translate(0, 0, 200);
                        g.drawString(font, "★", x + 12, y, 0xFFFFD700);
                        g.pose().popPose();
                    }
                }
            }
        }
        String cur = m.style() == 0 ? "Random" : GraveStyles.NAMES[Math.min(GraveStyles.COUNT, m.style()) - 1];
        String info = "Showing " + shownStyles.size() + " of " + GraveStyles.COUNT + " · right-click = ★";
        int iw = font.width(info);
        g.drawString(font, info, left + W - 8 - iw, top + h - 12, Theme.DIM, false);
        String yours = Theme.fit(font, "Your style: " + cur, W - 24 - iw);
        g.drawString(font, yours, left + 8, top + h - 12, Theme.CANDLE, false);
        if (hover >= 0) {
            List<Component> tip = new ArrayList<>();
            if (hover == 0) {
                tip.add(new net.minecraft.network.chat.TextComponent("Random").withStyle(ChatFormatting.YELLOW));
                tip.add(new net.minecraft.network.chat.TextComponent("A different style every time you die").withStyle(ChatFormatting.GRAY));
            } else {
                tip.add(new net.minecraft.network.chat.TextComponent(GraveStyles.NAMES[hover - 1]).withStyle(ChatFormatting.GOLD));
                tip.add(new net.minecraft.network.chat.TextComponent(themeName(GraveStyles.THEME[hover - 1])).withStyle(ChatFormatting.DARK_PURPLE));
                tip.add(new net.minecraft.network.chat.TextComponent("Click: use it • Right-click: favourite").withStyle(ChatFormatting.DARK_GRAY));
            }
            g.renderComponentTooltip(font, tip, mx, my);
        }
    }

    // ---------------------------------------------------------------- recipes
    private int recipeCols() {
        return 8;
    }

    private int recipeRowsVisible() {
        return Math.max(1, (h - 84 - 14) / RCELL);
    }

    private int recipeRowsTotal() {
        return (shownRecipes.size() + recipeCols() - 1) / recipeCols();
    }

    private void initRecipes() {
        scroll = Math.max(0, Math.min(scroll, recipeRowsTotal() - recipeRowsVisible()));
        int px = left + 8 + recipeCols() * RCELL + 10;
        int by = listTop + 104;
        int pw = left + W - 8 - px;
        int bw = (pw - 16) / 2;
        HButton one = HButton.of(px + 6, by, bw, 18, "Craft", () -> craft(1)).kind(HButton.Kind.PRIMARY)
                .tip("Craft one, using items from your inventory");
        HButton max = HButton.of(px + 10 + bw, by, bw, 18, "Craft all", () -> craft(64))
                .tip("Craft as many as you can (Shift + Craft does the same)");
        one.active = max.active = selected != null && canMake > 0;
        addRenderableWidget(one);
        addRenderableWidget(max);
    }

    private void craft(int times) {
        if (selected == null) return;
        if (times == 1 && hasShiftDown()) times = 64;
        Payloads.toServer.accept(new Payloads.Action(Payloads.Action.CRAFT, times, 0, selected.id().toString()));
    }

    private Crafting.Entry recipeAt(double mx, double my) {
        int x0 = left + 8, y0 = listTop + 2;
        if (mx < x0 || my < y0) return null;
        int c = (int) ((mx - x0) / RCELL), r = (int) ((my - y0) / RCELL);
        if (c >= recipeCols() || r >= recipeRowsVisible()) return null;
        int i = (r + scroll) * recipeCols() + c;
        return i < shownRecipes.size() ? shownRecipes.get(i) : null;
    }

    private void renderRecipes(GuiGraphics g, int mx, int my) {
        int x0 = left + 8, y0 = listTop + 2;
        Crafting.Entry hover = recipeAt(mx, my);
        for (int r = 0; r < recipeRowsVisible(); r++) {
            for (int c = 0; c < recipeCols(); c++) {
                int i = (r + scroll) * recipeCols() + c;
                if (i >= shownRecipes.size()) break;
                Crafting.Entry e = shownRecipes.get(i);
                int x = x0 + c * RCELL, y = y0 + r * RCELL;
                Theme.row(g, x, y, RCELL - 2, RCELL - 2, e == hover);
                if (e == selected) g.renderOutline(x - 1, y - 1, RCELL, RCELL, 0xFFFFC040);
                g.renderItem(e.result(), x + 1, y + 1);
                if (ClientPrefs.get().favourites.contains(favKey(e.result()))) {
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 200);
                    g.drawString(font, "★", x + RCELL - 9, y - 1, 0xFFFFD700);
                    g.pose().popPose();
                }
            }
        }
        g.drawString(font, new net.minecraft.network.chat.TextComponent(Theme.fit(font, shownRecipes.size() + " of " + recipes.size() + " · right-click: ★", recipeCols() * RCELL)).withStyle(ChatFormatting.DARK_GRAY),
                left + 8, top + h - 12, 0xFFFFFF);
        // recipe panel
        int px = left + 8 + recipeCols() * RCELL + 10, pw = left + W - 8 - px;
        Theme.row(g, px, listTop, pw, h - 84, false);
        ItemStack hoverIng = ItemStack.EMPTY;
        if (selected != null) {
            g.drawString(font, Theme.fit(font, selected.result().getHoverName().getString(), pw - 12), px + 6, listTop + 6, Theme.CANDLE, false);
            if (selected.result().getItem() instanceof Themed ti) {
                g.drawString(font, new net.minecraft.network.chat.TextComponent(themeName(ti.theme())).withStyle(ChatFormatting.DARK_PURPLE),
                        px + 6, listTop + 16, 0xFFFFFF);
            }
            int gx = px + 8, gy = listTop + 30;
            long t = System.currentTimeMillis() / 1000;
            for (int k = 0; k < 9; k++) {
                int sx = gx + (k % 3) * 19, sy = gy + (k / 3) * 19;
                Theme.slot(g, sx, sy);
                Ingredient ing = selected.grid().get(k);
                if (ing.isEmpty()) continue;
                ItemStack[] opts = ing.getItems();
                if (opts.length == 0) continue;
                ItemStack show = opts[(int) (t % opts.length)];
                g.fill(sx + 1, sy + 1, sx + 17, sy + 17, have[k] ? 0x3020C020 : 0x50C02020);
                g.renderItem(show, sx + 1, sy + 1);
                if (mx >= sx && mx < sx + 18 && my >= sy && my < sy + 18) hoverIng = show;
            }
            g.drawString(font, "→", gx + 62, gy + 23, 0xFFAAAAAA);
            Theme.slot(g, gx + 76, gy + 19);
            g.renderItem(selected.result(), gx + 77, gy + 20);
            Component can = canMake > 0 ? new net.minecraft.network.chat.TextComponent("You can make: " + canMake + (canMake >= 64 ? "+" : "")).withStyle(ChatFormatting.GREEN)
                    : new net.minecraft.network.chat.TextComponent("Missing ingredients").withStyle(ChatFormatting.RED);
            g.drawString(font, can, px + 6, listTop + 92, 0xFFFFFF);
        } else {
            g.drawString(font, new net.minecraft.network.chat.TextComponent("Nothing found").withStyle(ChatFormatting.GRAY), px + 6, listTop + 6, 0xFFFFFF);
        }
        if (!hoverIng.isEmpty()) {
            g.renderTooltip(font, hoverIng, mx, my);
        } else if (hover != null) {
            g.renderTooltip(font, hover.result(), mx, my);
        }
    }

    // ---------------------------------------------------------------- input
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (tab == STYLE) {
            int i = styleAt(mx, my);
            if (i > 0 && button == 1) {
                String k = GraveStyles.KEYS[i - 1];
                ClientPrefs p = ClientPrefs.get();
                if (!p.favourites.remove(k)) p.favourites.add(k);
                p.save();
                if (filter() == 1) this.init(this.minecraft, this.width, this.height);
                return true;
            }
            if (i >= 0 && button == 0 && i != m.style()) {
                send(Payloads.Action.SET_STYLE, 0, i);
                click();
                return true;
            }
        }
        if (tab == RECIPES && button == 1) {
            Crafting.Entry e = recipeAt(mx, my);
            if (e != null) {
                String k = favKey(e.result());
                ClientPrefs p = ClientPrefs.get();
                if (!p.favourites.remove(k)) p.favourites.add(k);
                p.save();
                click();
                if (SORT.getOrDefault(RECIPES, 0) == 1) this.init(this.minecraft, this.width, this.height);
                return true;
            }
        }
        if (tab == RECIPES && button == 0) {
            Crafting.Entry e = recipeAt(mx, my);
            if (e != null) {
                selected = e;
                click();
                this.init(this.minecraft, this.width, this.height);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (search != null && key == GLFW.GLFW_KEY_F && (mods & GLFW.GLFW_MOD_CONTROL) != 0) {
            setFocused(search);
            search.setFocus(true);
            searchFocused = true;
            return true;
        }
        if (search != null && search.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            return search.keyPressed(key, scan, mods) || search.canConsumeInput();
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void tick() {
        super.tick();
        if (tab == RECIPES && ++tickCount % 10 == 0) {
            int before = canMake;
            updateSelected();
            if ((before > 0) != (canMake > 0) || (canCraftOnly && tickCount % 40 == 0)) this.init(this.minecraft, this.width, this.height);
        }
    }

    private void confirmDelete(Payloads.Row r) {
        minecraft.setScreen(new ConfirmScreen(ok -> {
            if (ok) send(Payloads.Action.DELETE, r.id());
            minecraft.setScreen(this);
        }, new net.minecraft.network.chat.TextComponent("Delete grave #" + r.id() + "?"),
                new net.minecraft.network.chat.TextComponent("Its " + r.stacks() + " item stacks will be gone for good. This can't be undone.")));
    }

    private void send(int action, int grave) {
        send(action, grave, 0);
    }

    private void send(int action, int grave, int index) {
        Payloads.toServer.accept(new Payloads.Action(action, grave, index));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dy) {
        int max = tab == STYLE ? Math.max(0, styleRowsTotal() - styleRowsVisible())
                : tab == RECIPES ? Math.max(0, recipeRowsTotal() - recipeRowsVisible())
                : Math.max(0, shownRows.size() - listRows);
        int ns = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy)));
        if (ns != scroll) {
            scroll = ns;
            searchFocused = search != null && search.isFocused();
            this.init(this.minecraft, this.width, this.height);
        }
        return true;
    }

    // ---------------------------------------------------------------- drawing
    @Override
    public void renderBackground(com.mojang.blaze3d.vertex.PoseStack ps) {
        GuiGraphics g = new GuiGraphics(ps);
        Theme.backdrop(g, width, height);
        Theme.panel(g, font, left, top, W, h, new net.minecraft.network.chat.TextComponent("☠ Graves"));
        if (search != null) Theme.field(g, left + 8, top + 46, 110, 18, search.isFocused());
    }

    @Override
    public void render(com.mojang.blaze3d.vertex.PoseStack ps, int mx, int my, float pt) {
        GuiGraphics g = new GuiGraphics(ps);
        renderBackground(ps);
        super.render(ps, mx, my, pt);
        if (tab == STYLE) {
            renderStyles(g, mx, my);
            return;
        }
        if (tab == RECIPES) {
            renderRecipes(g, mx, my);
            return;
        }
        if (tab == SETTINGS) {
            g.drawCenteredString(font, new net.minecraft.network.chat.TextComponent("Server settings for graves (admins only)").withStyle(ChatFormatting.GRAY), left + W / 2, listTop + 4, 0xFFFFFF);
            return;
        }
        List<Payloads.Row> rows = shownRows;
        int total = (tab == HISTORY ? m.history() : tab == ALL ? m.all() : m.mine()).size();
        if (rows.isEmpty()) {
            g.drawCenteredString(font, new net.minecraft.network.chat.TextComponent(total > 0 ? "Nothing matches your search." : tab == HISTORY ? "No deaths yet." : "No graves.")
                    .withStyle(ChatFormatting.GRAY), left + W / 2, listTop + 20, 0xFFFFFF);
        }
        for (int i = 0; i < listRows && scroll + i < rows.size(); i++) {
            Payloads.Row r = rows.get(scroll + i);
            int y = listTop + i * ROW;
            boolean hover = mx >= left + 4 && mx < left + W - 4 && my >= y && my < y + ROW - 2;
            Theme.row(g, left + 4, y, W - 8, ROW - 2, hover);
            g.renderItem(Theme.head(r.owner()), left + 8, y + 4);
            int end = i < rowTextEnd.size() ? rowTextEnd.get(i) : left + W - 8;
            int room = end - (left + 28);
            String title = "#" + r.id() + "  " + r.pos().getX() + " " + r.pos().getY() + " " + r.pos().getZ();
            if (tab == ALL) title = r.owner() + "  " + title;
            g.drawString(font, Theme.fit(font, title, room), left + 28, y + 3, Theme.BONE, false);
            String state;
            int sc;
            if (!r.active()) {
                state = r.state().toLowerCase(Locale.ROOT);
                sc = Theme.SOUL;
            } else if (r.closed()) {
                state = "closed";
                sc = Theme.CANDLE;
            } else if (r.protectedMinutes() > 0) {
                state = "protected " + r.protectedMinutes() + "m";
                sc = Theme.CANDLE;
            } else {
                state = "open";
                sc = Theme.MOSS;
            }
            int sw = font.width(state);
            String sub = Theme.fit(font, Theme.dim(r.dimension()) + " · " + r.stacks() + " stacks · " + r.ageMinutes() + " min ago", room - sw - 8);
            g.drawString(font, sub, left + 28, y + 13, Theme.ASH, false);
            g.drawString(font, state, left + 28 + font.width(sub) + 6, y + 13, sc, false);
        }
        String info = "Showing " + rows.size() + " of " + total + (rows.size() > listRows ? "  (scroll)" : "");
        g.drawString(font, new net.minecraft.network.chat.TextComponent(info).withStyle(ChatFormatting.DARK_GRAY), left + 8, top + h - 12, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
