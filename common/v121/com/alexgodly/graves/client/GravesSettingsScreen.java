package com.alexgodly.graves.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import com.alexgodly.graves.GravesConfig;
import com.alexgodly.graves.net.Payloads;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Settings for graves. Remote: an admin editing the server's settings (sent to the server).
 * Local: the Config button in the mod list, editing this game's settings file.
 */
public class GravesSettingsScreen extends Screen {
    private final Screen parent;
    private final boolean remote;
    private final GravesConfig c;
    private final List<Runnable> apply = new ArrayList<>();
    private int left, top;
    /** 0 = graves, 1 = coffins. */
    private int page;
    private static final int W = 330, H = 308;

    public GravesSettingsScreen(Screen parent, String json, boolean remote) {
        super(Component.literal("Graves settings"));
        this.parent = parent;
        this.remote = remote;
        this.c = json == null || json.isEmpty() ? GravesConfig.fromJson(GravesConfig.toJson()) : GravesConfig.fromJson(json);
    }

    public static GravesSettingsScreen local(Screen parent) {
        return new GravesSettingsScreen(parent, GravesConfig.toJson(), false);
    }

    private void toggle(int col, int row, String label, String tip, boolean value, Consumer<Boolean> set) {
        CycleButton<Boolean> b = CycleButton.onOffBuilder(value).create(left + 8 + col * 160, top + 26 + row * 24, 154, 20,
                Component.literal(label), (btn, v) -> set.accept(v));
        b.setTooltip(Tooltip.create(Component.literal(tip)));
        addRenderableWidget(b);
    }

    private void number(int col, int row, String label, String tip, int value, IntConsumer set) {
        EditBox e = new EditBox(font, left + 8 + col * 160 + 104, top + 26 + row * 24, 50, 20, Component.literal(label));
        e.setFilter(s -> s.matches("\\d{0,6}"));
        e.setValue(Integer.toString(value));
        e.setTooltip(Tooltip.create(Component.literal(tip)));
        addRenderableWidget(e);
        apply.add(() -> set.accept(e.getValue().isEmpty() ? 0 : Integer.parseInt(e.getValue())));
    }

    @Override
    protected void init() {
        apply.clear();
        left = (width - W) / 2;
        top = (height - H) / 2;
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> save()).bounds(left + 8, top + H - 28, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose()).bounds(left + 108, top + H - 28, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal(page == 0 ? "Coffins ▶" : "◀ Graves"), b -> {
            for (Runnable r : apply) r.run();
            page = 1 - page;
            rebuildWidgets();
        }).bounds(left + W - 112, top + H - 28, 104, 20).build());
        if (page == 1) {
            coffinPage();
            return;
        }
        toggle(0, 0, "Graves", "Turn graves on or off.", c.enabled, v -> c.enabled = v);
        toggle(0, 1, "Exact XP back", "On: get back your exact XP. Off: what vanilla would drop.", c.exactXp, v -> c.exactXp = v);
        toggle(0, 2, "Drop items on expire", "When a grave expires: drop its items (on) or delete them (off).", c.dropItemsOnExpire, v -> c.dropItemsOnExpire = v);
        toggle(0, 3, "Players can teleport", "Players may teleport to their own graves. Admins always can.", c.playersCanTeleport, v -> c.playersCanTeleport = v);
        toggle(0, 4, "Name above graves", "Show the owner's name and status above graves.", c.showLabel, v -> c.showLabel = v);
        toggle(1, 0, "Place on ground", "Move graves down to the ground when you die in the air.", c.placeOnGround, v -> c.placeOnGround = v);
        toggle(1, 1, "Random style", "Pick a random grave style each death (players can still choose their own).", c.randomStyle, v -> c.randomStyle = v);
        toggle(1, 2, "Dimension themes", "Random graves match the dimension: Nether styles in the Nether, End styles in the End, sky styles in the Aether.", c.dimensionStyles, v -> c.dimensionStyles = v);
        toggle(0, 7, "Lose items: lava/void", "Dying in lava, fire or the void makes no grave and the items are lost, like vanilla.", c.loseItemsInLavaOrVoid, v -> c.loseItemsInLavaOrVoid = v);
        toggle(1, 7, "Nearest safe spot", "Put the grave on the last safe ground you stood on, instead of in lava or over the void.", c.nearestSafeSpot, v -> c.nearestSafeSpot = v);
        CycleButton<Integer> gore = CycleButton.<Integer>builder(v -> Component.literal(v == 2 ? "Full" : v == 1 ? "Mild" : "Off"))
                .withValues(2, 1, 0).withInitialValue(c.goreLevel)
                .create(left + 8, top + 26 + 8 * 24, 154, 20, Component.literal("Blood & gore"), (btn, v) -> c.goreLevel = v);
        gore.setTooltip(Tooltip.create(Component.literal("Full: every grave style. Mild: no gory styles. Off: no blood at all.")));
        addRenderableWidget(gore);
        toggle(1, 8, "Random placers: survival", "Random Grave and the other random placers also work in survival. Off: creative only.", c.randomPlacersInSurvival, v -> c.randomPlacersInSurvival = v);
        toggle(0, 9, "Random: no repeats", "Random placers go through every model once before repeating one.", c.randomPlacersNoRepeat, v -> c.randomPlacersNoRepeat = v);
        toggle(1, 9, "Corpse at grave", "Your body, with your skin, lies in front of your grave.", c.corpseAtGrave, v -> c.corpseAtGrave = v);
        toggle(1, 3, "Death message", "Tell players where their grave is when they die.", c.deathMessage, v -> c.deathMessage = v);
        number(0, 5, "Protection (min)", "Minutes only the owner can open a grave. 0 = anyone right away.", c.protectionMinutes, v -> c.protectionMinutes = v);
        number(1, 5, "Expires (min)", "Minutes before a grave expires. 0 = never.", c.expireMinutes, v -> c.expireMinutes = v);
        number(0, 6, "Max graves", "Most graves one player can have. 0 = no limit.", c.maxGravesPerPlayer, v -> c.maxGravesPerPlayer = v);
        number(1, 6, "History size", "How many past deaths are kept per player.", c.historySize, v -> c.historySize = Math.max(5, v));
    }

    private void coffinPage() {
        toggle(0, 0, "Sleep in coffins", "Sneak + empty hand on a coffin to lie down in it.", c.coffinSleep, v -> c.coffinSleep = v);
        toggle(1, 0, "Skips the night", "Sleeping in coffins skips the night like a bed (or the day, in vampire mode).", c.coffinSkipNight, v -> c.coffinSkipNight = v);
        toggle(0, 1, "Sets spawn point", "Sleeping in a coffin sets your spawn there.", c.coffinSetSpawn, v -> c.coffinSetSpawn = v);
        toggle(1, 1, "Vampire mode", "Rest in coffins during the day instead; it skips to nightfall.", c.coffinVampire, v -> c.coffinVampire = v);
        toggle(0, 2, "Lid must be open", "First sneak + use slides the lid off, the next one lies down.", c.coffinLidMustBeOpen, v -> c.coffinLidMustBeOpen = v);
        toggle(1, 2, "Lid closes on you", "The lid closes over you while you sleep.", c.coffinLidCloses, v -> c.coffinLidCloses = v);
        CycleButton<Integer> kinds = CycleButton.<Integer>builder(v -> Component.literal(v == 0 ? "All" : v == 1 ? "Wooden" : "Sarcophagi"))
                .withValues(0, 1, 2).withInitialValue(c.coffinSleepKinds)
                .create(left + 8, top + 26 + 3 * 24, 154, 20, Component.literal("Sleep in"), (btn, v) -> c.coffinSleepKinds = v);
        kinds.setTooltip(Tooltip.create(Component.literal("Which coffins you can sleep in. Small coffins, urns and standing coffins never.")));
        addRenderableWidget(kinds);
        toggle(1, 3, "Any wood or stone", "Craft coffins from any wood or stone block, modded too: 8 of it around a chest, trapped chest, barrel or ladder.",
                c.materialCoffins, v -> c.materialCoffins = v);
        list(5, "Coffins nobody can sleep in, by key, comma separated (for example tnt_coffin).", c.coffinsNoSleep, v -> c.coffinsNoSleep = v);
        list(7, "Blocks that can't become coffins, comma separated (for example minecraft:obsidian).", c.materialCoffinBlacklist, v -> c.materialCoffinBlacklist = v);
    }

    private void list(int row, String tip, List<String> value, Consumer<List<String>> set) {
        EditBox e = new EditBox(font, left + 8, top + 26 + row * 24, W - 16, 20, Component.literal(tip));
        e.setMaxLength(4000);
        e.setValue(String.join(", ", value));
        e.setTooltip(Tooltip.create(Component.literal(tip)));
        addRenderableWidget(e);
        apply.add(() -> {
            List<String> out = new ArrayList<>();
            for (String part : e.getValue().split(",")) if (!part.trim().isEmpty()) out.add(part.trim());
            set.accept(out);
        });
    }

    private void save() {
        for (Runnable r : apply) r.run();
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
        minecraft.setScreen(parent);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        Theme.panel(g, left, top, W, H);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawString(font, Component.literal(page == 0 ? "☠ Graves settings" : "⚰ Coffin settings").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), left + 8, top + 9, 0xFFFFFF);
        if (page == 1) {
            g.drawString(font, Component.literal("Coffins nobody can sleep in").withStyle(ChatFormatting.GRAY), left + 10, top + 32 + 4 * 24 + 6, 0xFFFFFF);
            g.drawString(font, Component.literal("Blocks that can't become coffins").withStyle(ChatFormatting.GRAY), left + 10, top + 32 + 6 * 24 + 6, 0xFFFFFF);
            return;
        }
        String[] labels = {"Protection (min)", "Expires (min)", "Max graves", "History size"};
        for (int i = 0; i < 4; i++) {
            g.drawString(font, Component.literal(labels[i]).withStyle(ChatFormatting.GRAY), left + 10 + (i % 2) * 160, top + 32 + (5 + i / 2) * 24, 0xFFFFFF);
        }
        if (!remote) {
            g.drawString(font, Component.literal("On a server, admins change these with /graves → Settings.").withStyle(ChatFormatting.DARK_GRAY),
                    left + 8, top + H - 40, 0xFFFFFF);
        }
    }
}
