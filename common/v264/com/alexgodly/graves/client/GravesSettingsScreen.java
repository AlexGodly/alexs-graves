package com.alexgodly.graves.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import com.alexgodly.graves.GravesConfig;
import com.alexgodly.graves.net.Payloads;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Settings for graves. Remote: an admin editing the server's settings (sent to the server).
 * Local: the Config button in the mod list, editing this game's settings file.
 * The options scroll, so every one of them can be reached in a small window.
 */
public class GravesSettingsScreen extends Screen {
    private final Screen parent;
    private final boolean remote;
    private final GravesConfig c;
    private final List<Runnable> apply = new ArrayList<>();
    /** Scrolling content: widgets and texts with their y inside the content. */
    private final List<AbstractWidget> items = new ArrayList<>();
    private final List<Integer> itemY = new ArrayList<>();
    private final List<EditBox> fields = new ArrayList<>();
    private final List<Object[]> texts = new ArrayList<>(); // {x, y, text, color, section?, width}
    private int left, top, h, viewTop, viewH, contentH, cursor;
    private static int scroll;
    /** 0 = graves, 1 = coffins. */
    private int page;
    /** Only changes how this game looks, so it is kept apart from the shared settings. */
    private static Boolean models3d;
    private static final int W = 330, ROW = 22, COLW = 153;

    public GravesSettingsScreen(Screen parent, String json, boolean remote) {
        super(Component.literal("Graves settings"));
        this.parent = parent;
        this.remote = remote;
        this.c = json == null || json.isEmpty() ? GravesConfig.fromJson(GravesConfig.toJson()) : GravesConfig.fromJson(json);
    }

    public static GravesSettingsScreen local(Screen parent) {
        return new GravesSettingsScreen(parent, GravesConfig.toJson(), false);
    }

    // ---------------------------------------------------------------- building the content
    private int colX(int col) {
        return left + 10 + col * (COLW + 4);
    }

    private void section(String name) {
        if (cursor > 0) cursor += 4;
        texts.add(new Object[] {left + 10, cursor + 2, name, Theme.CANDLE, true, W - 20});
        cursor += 14;
    }

    private void nextRow() {
        cursor += ROW;
    }

    private void add(AbstractWidget w, int y) {
        items.add(w);
        itemY.add(y);
        addRenderableWidget(w);
    }

    private void toggle(int col, String label, String tip, boolean value, Consumer<Boolean> set) {
        add(new HButton.Toggle(colX(col), 0, COLW, 18, label, value, set).tip(tip), cursor);
    }

    private void choice(int col, String label, String tip, String[] names, int value, IntConsumer set) {
        add(new HButton.Cycle(colX(col), 0, COLW, 18, label, names, value, set).tip(tip), cursor);
    }

    private void number(int col, String label, String tip, int value, IntConsumer set) {
        texts.add(new Object[] {colX(col) + 2, cursor + 5, label, Theme.ASH, false, COLW - 54});
        EditBox e = new EditBox(font, colX(col) + COLW - 48, 0, 44, 10, Component.literal(label));
        e.setBordered(false);
        e.setTextColor(Theme.BONE);
        e.setResponder(s -> { String d = s.replaceAll("\\D", ""); if (d.length() > 6) d = d.substring(0, 6); if (!d.equals(s)) e.setValue(d); });
        e.setValue(Integer.toString(value));
        e.setTooltip(Tooltip.create(Component.literal(tip)));
        add(e, cursor + 5);
        fields.add(e);
        apply.add(() -> set.accept(e.getValue().isEmpty() ? 0 : Integer.parseInt(e.getValue())));
    }

    private void list(String label, String tip, List<String> value, Consumer<List<String>> set) {
        texts.add(new Object[] {left + 12, cursor + 1, label, Theme.ASH, false, W - 24});
        cursor += 12;
        EditBox e = new EditBox(font, left + 14, 0, W - 28, 10, Component.literal(tip));
        e.setBordered(false);
        e.setTextColor(Theme.BONE);
        e.setMaxLength(4000);
        e.setValue(String.join(", ", value));
        e.setTooltip(Tooltip.create(Component.literal(tip)));
        add(e, cursor + 5);
        fields.add(e);
        apply.add(() -> {
            List<String> out = new ArrayList<>();
            for (String part : e.getValue().split(",")) if (!part.trim().isEmpty()) out.add(part.trim());
            set.accept(out);
        });
        nextRow();
    }

    @Override
    protected void init() {
        apply.clear();
        items.clear();
        itemY.clear();
        fields.clear();
        texts.clear();
        cursor = 0;
        h = Math.min(height - 12, 320);
        left = (width - W) / 2;
        top = (height - h) / 2;
        viewTop = top + Theme.HEADER + 8 + 24;
        viewH = h - Theme.HEADER - 8 - 24 - 32;
        String[] tabs = {"☠ Graves", "☺ Corpses", "⚰ Coffins"};
        int tw = (W - 16 - 8) / 3;
        for (int i = 0; i < 3; i++) {
            final int to = i;
            HButton b = HButton.of(left + 8 + i * (tw + 4), top + Theme.HEADER + 4, tw, 18, tabs[i], () -> {
                if (page == to) return;
                for (Runnable r : apply) r.run();
                page = to;
                scroll = 0;
                rebuildWidgets();
            });
            if (i == page) b.kind(HButton.Kind.PRIMARY);
            addRenderableWidget(b);
        }

        int fy = top + h - 26;
        addRenderableWidget(HButton.of(left + 8, fy, 96, 20, "Save", this::save).kind(HButton.Kind.PRIMARY));
        addRenderableWidget(HButton.of(left + 108, fy, 96, 20, "Cancel", this::onClose));
        if (page == 2) coffinPage();
        else if (page == 1) corpsePage();
        else gravePage();
        contentH = cursor + 4;
        scroll = Math.max(0, Math.min(scroll, contentH - viewH));
        layout();
    }

    private void gravePage() {
        section("Graves");
        toggle(0, "Graves", "Turn graves on or off.", c.enabled, v -> c.enabled = v);
        toggle(1, "Place on ground", "Move graves down to the ground when you die in the air.", c.placeOnGround, v -> c.placeOnGround = v);
        nextRow();
        toggle(0, "Exact XP back", "On: get back your exact XP. Off: what vanilla would drop.", c.exactXp, v -> c.exactXp = v);
        toggle(1, "Death message", "Tell players where their grave is when they die.", c.deathMessage, v -> c.deathMessage = v);
        nextRow();
        toggle(0, "Players can teleport", "Players may teleport to their own graves. Admins always can.", c.playersCanTeleport, v -> c.playersCanTeleport = v);
        toggle(1, "Name above graves", "Show the owner's name and status above graves.", c.showLabel, v -> c.showLabel = v);
        nextRow();
        toggle(0, "Drop items on expire", "When a grave expires: drop its items (on) or delete them (off).", c.dropItemsOnExpire, v -> c.dropItemsOnExpire = v);
        toggle(1, "Nearest safe spot", "Put the grave on the last safe ground you stood on, instead of in lava or over the void.", c.nearestSafeSpot, v -> c.nearestSafeSpot = v);
        nextRow();
        toggle(0, "Lose items: lava/void", "Dying in lava, fire or the void makes no grave and the items are lost, like vanilla.", c.loseItemsInLavaOrVoid, v -> c.loseItemsInLavaOrVoid = v);
        nextRow();

        section("Timers and limits");
        number(0, "Protection (min)", "Minutes only the owner can open a grave. 0 = anyone right away.", c.protectionMinutes, v -> c.protectionMinutes = v);
        number(1, "Expires (min)", "Minutes before a grave expires. 0 = never.", c.expireMinutes, v -> c.expireMinutes = v);
        nextRow();
        number(0, "Max graves", "Most graves one player can have. 0 = no limit.", c.maxGravesPerPlayer, v -> c.maxGravesPerPlayer = v);
        number(1, "History size", "How many past deaths are kept per player.", c.historySize, v -> c.historySize = Math.max(5, v));
        nextRow();

        section("Look");
        if (models3d == null) models3d = !ClientModels.isFlat();
        toggle(0, "3D models", "On: plants, chains, cobwebs and carvings have depth from every side. Off: the classic flat models, "
                + "faster on slow computers. Only changes how your game looks.", models3d, v -> models3d = v);
        nextRow();
        toggle(0, "Random style", "Pick a random grave style each death (players can still choose their own).", c.randomStyle, v -> c.randomStyle = v);
        toggle(1, "Dimension themes", "Random graves match the dimension: Nether styles in the Nether, End styles in the End, sky styles in the Aether.", c.dimensionStyles, v -> c.dimensionStyles = v);
        nextRow();
        choice(0, "Blood & gore", "Full: every grave style. Mild: no gory styles. Off: no blood at all.",
                new String[] {"Off", "Mild", "Full"}, c.goreLevel, v -> c.goreLevel = v);
        nextRow();

        section("Random placers");
        toggle(0, "Work in survival", "Random Grave and the other random placers also work in survival. Off: creative only.", c.randomPlacersInSurvival, v -> c.randomPlacersInSurvival = v);
        toggle(1, "No repeats", "Random placers go through every model once before repeating one.", c.randomPlacersNoRepeat, v -> c.randomPlacersNoRepeat = v);
        nextRow();
        if (!remote) {
            texts.add(new Object[] {left + 10, cursor + 4, "On a server, admins change these with /graves → Settings.", Theme.DIM, false, W - 20});
            cursor += 16;
        }
    }

    private void corpsePage() {
        section("When you die, leave behind");
        choice(0, "Death marker", "Grave: a gravestone holds your items. Corpse: your body (with your skin) holds them. "
                + "Grave + corpse: both, and you can take your items from either one.",
                new String[] {"Grave", "Corpse only", "Grave + corpse"}, c.deathMarker, v -> c.deathMarker = v);
        choice(1, "Corpse size", "How big your body is. Large matches the large craftable corpses.",
                new String[] {"Small", "Normal", "Large"}, c.corpseSize, v -> c.corpseSize = v);
        nextRow();
        note("Grave + corpse: the body lies next to the grave, head toward it, never inside it. "
                + "Right-click either one to get your items back.");

        section("Burying");
        toggle(0, "Bury: grave + corpse", "With Grave + corpse: the body is buried under a dirt mound in front of the grave instead of lying on the ground.",
                c.buryCorpseWithGrave, v -> c.buryCorpseWithGrave = v);
        toggle(1, "Bury: corpse only", "With Corpse only: the body is buried under a dirt mound instead of lying on the ground.",
                c.buryCorpseOnly, v -> c.buryCorpseOnly = v);
        nextRow();
        note("A buried corpse shows as a fresh dirt mound. It works just like the body: right-click it for your items.");

        section("Picking up");
        note("Friends you let carry your grave pick up the grave or corpse itself. They can place it down anywhere and "
                + "it still holds your items until you take them. Only you can open it.");
        if (!remote) {
            texts.add(new Object[] {left + 10, cursor + 4, "On a server, admins change these with /graves → Settings.", Theme.DIM, false, W - 20});
            cursor += 16;
        }
    }

    /** A short explanation under a group of settings, wrapped to the panel width. */
    private void note(String text) {
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String next = line.length() == 0 ? word : line + " " + word;
            if (font.width(next) > W - 24 && line.length() > 0) {
                texts.add(new Object[] {left + 12, cursor + 2, line.toString(), Theme.ASH, false, W - 24});
                cursor += 11;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(next);
            }
        }
        if (line.length() > 0) {
            texts.add(new Object[] {left + 12, cursor + 2, line.toString(), Theme.ASH, false, W - 24});
            cursor += 11;
        }
        cursor += 4;
    }

    private void coffinPage() {
        section("Sleeping");
        toggle(0, "Sleep in coffins", "Sneak + empty hand on a coffin to lie down in it.", c.coffinSleep, v -> c.coffinSleep = v);
        toggle(1, "Skips the night", "Sleeping in coffins skips the night like a bed (or the day, in vampire mode).", c.coffinSkipNight, v -> c.coffinSkipNight = v);
        nextRow();
        toggle(0, "Sets spawn point", "Sleeping in a coffin sets your spawn there.", c.coffinSetSpawn, v -> c.coffinSetSpawn = v);
        toggle(1, "Vampire mode", "Rest in coffins during the day instead; it skips to nightfall.", c.coffinVampire, v -> c.coffinVampire = v);
        nextRow();
        toggle(0, "Lid must be open", "First sneak + use slides the lid off, the next one lies down.", c.coffinLidMustBeOpen, v -> c.coffinLidMustBeOpen = v);
        toggle(1, "Lid closes on you", "The lid closes over you while you sleep.", c.coffinLidCloses, v -> c.coffinLidCloses = v);
        nextRow();
        choice(0, "Sleep in", "Which coffins you can sleep in. Small coffins, urns and standing coffins never.",
                new String[] {"All", "Wooden", "Sarcophagi"}, c.coffinSleepKinds, v -> c.coffinSleepKinds = v);
        nextRow();
        section("Crafting");
        toggle(0, "Any wood or stone", "Craft coffins from any wood or stone block, modded too: 8 of it around a chest, trapped chest, barrel or ladder.",
                c.materialCoffins, v -> c.materialCoffins = v);
        nextRow();
        section("Lists");
        list("Coffins nobody can sleep in", "By key, comma separated (for example tnt_coffin).", c.coffinsNoSleep, v -> c.coffinsNoSleep = v);
        list("Blocks that can't become coffins", "Comma separated (for example minecraft:obsidian).", c.materialCoffinBlacklist, v -> c.materialCoffinBlacklist = v);
    }

    /** Moves the content to the scroll position and hides what is outside the visible area. */
    private void layout() {
        for (int i = 0; i < items.size(); i++) {
            AbstractWidget w = items.get(i);
            int y = viewTop + itemY.get(i) - scroll;
            w.setY(y);
            w.setVisible(y >= viewTop - 1 && y + w.getHeight() <= viewTop + viewH + 1);
        }
    }

    private void save() {
        for (Runnable r : apply) r.run();
        if (models3d != null) {
            ClientModels.setFlat(!models3d);
            models3d = null;
        }
        if (remote) {
            Payloads.toServer.accept(new Payloads.Action(Payloads.Action.SAVE_SETTINGS, 0, 0, GravesConfig.toJson(c)));
        } else {
            GravesConfig.INSTANCE = c;
            GravesConfig.save();
            onClose();
        }
    }

    @Override
    public void onClose() {
        models3d = null;
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int max = Math.max(0, contentH - viewH);
        int ns = Math.max(0, Math.min(max, scroll - (int) (dy * 16)));
        if (ns != scroll) {
            scroll = ns;
            layout();
        }
        return true;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        Theme.backdrop(g, width, height);
        Theme.panel(g, font, left, top, W, h, Component.literal(page == 0 ? "☠ Graves settings" : page == 1 ? "☺ Corpse settings" : "⚰ Coffin settings"));
        Theme.well(g, left + 4, viewTop - 4, W - 8, viewH + 8);
        for (EditBox e : fields) {
            if (e.isVisible()) Theme.field(g, e.getX() - 4, e.getY() - 5, e.getWidth() + 8, 18, e.isFocused());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int mx = g.mouseX(), my = g.mouseY();
        float pt = g.partialTicks();
        super.extractRenderState(g);
        g.enableScissor(left, viewTop - 3, left + W, viewTop + viewH + 3);
        for (Object[] t : texts) {
            int y = viewTop + (int) t[1] - scroll;
            if (y < viewTop - 10 || y > viewTop + viewH) continue;
            if ((boolean) t[4]) Theme.label(g, font, (String) t[2], (int) t[0], y, (int) t[5], (int) t[3]);
            else g.text(font, Theme.fit(font, (String) t[2], (int) t[5]), (int) t[0], y, (int) t[3], false);
        }
        g.disableScissor();
        Theme.scrollbar(g, left + W - 8, viewTop, viewH, scroll, Math.max(0, contentH - viewH), viewH);
    }
}
