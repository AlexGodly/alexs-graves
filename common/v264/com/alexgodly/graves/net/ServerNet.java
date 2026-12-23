package com.alexgodly.graves.net;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.alexgodly.graves.GraveData;
import com.alexgodly.graves.GraveManager;
import com.alexgodly.graves.GraveRecord;
import com.alexgodly.graves.GraveStyles;
import com.alexgodly.graves.GravesConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Handles button presses from the grave screens. Every permission is checked here, on the server. */
public final class ServerNet {
    private ServerNet() {}

    public static void handle(ServerPlayer p, Payloads.Action a) {
        MinecraftServer server = p.level().getServer();
        if (server == null) return;
        GraveData data = GraveData.get(server);
        GraveRecord g = data.graves.get(a.grave());
        boolean admin = p.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
        boolean owner = g != null && p.getUUID().equals(g.owner);
        switch (a.action()) {
            case Payloads.Action.OPEN_MENU -> sendMenu(p);
            case Payloads.Action.VIEW -> {
                if (g != null && (owner || admin || GraveManager.accessMode(p, g) != null)) sendView(p, g);
            }
            case Payloads.Action.TAKE, Payloads.Action.TAKE_ALL -> {
                if (g == null || !g.isActive()) {
                    sendMenu(p);
                    return;
                }
                GraveManager.Mode mode = GraveManager.accessMode(p, g);
                if (mode == null || !GraveManager.near(p, g)) {
                    deny(p, mode == null ? "You can't open this grave." : "Go to the grave to take items out.");
                    sendView(p, g);
                    return;
                }
                if (a.action() == Payloads.Action.TAKE_ALL) GraveManager.claim(server, g, p, mode);
                else GraveManager.takeOne(server, g, p, a.index(), mode);
                if (g.isActive()) sendView(p, g);
                else sendMenu(p);
            }
            case Payloads.Action.TELEPORT -> {
                if (g == null) return;
                if (!GraveManager.canTeleport(p, g)) {
                    deny(p, "You don't have permission to teleport to graves. Only admins can do that.");
                    return;
                }
                GraveManager.teleport(p, g);
            }
            case Payloads.Action.OPEN_TO_ALL -> {
                if (g != null && g.isActive() && (owner || admin)) GraveManager.toggleOpen(server, g);
                refresh(p, g, a);
            }
            case Payloads.Action.CARRY_ALL -> {
                if (g != null && g.isActive() && (owner || admin)) GraveManager.toggleCarryAll(server, g);
                refresh(p, g, a);
            }
            case Payloads.Action.ANSWER -> {
                // text = "<0 deny | 1 carry | 2 collect>:<player id>"
                if (g != null && (owner || admin) && a.text().length() > 2) {
                    try {
                        GraveManager.answer(server, g, java.util.UUID.fromString(a.text().substring(2)), a.text().charAt(0) - '0');
                    } catch (IllegalArgumentException ignored) {
                    }
                }
                refresh(p, g, a);
            }
            case Payloads.Action.REVOKE -> {
                if (g != null && (owner || admin)) {
                    g.carry.clear();
                    g.loot.clear();
                    data.setDirty();
                }
                refresh(p, g, a);
            }
            case Payloads.Action.RESTORE -> {
                if (!admin || g == null || !(g.isActive() || g.state == GraveRecord.State.CARRIED)) return;
                ServerPlayer o = server.getPlayerList().getPlayer(g.owner);
                if (o == null) deny(p, "The owner must be online.");
                else GraveManager.claim(server, g, o, GraveManager.Mode.ADMIN);
                sendMenu(p);
            }
            case Payloads.Action.DELETE -> {
                if (!admin || g == null) return;
                g.items.clear();
                g.state = GraveRecord.State.DELETED;
                GraveManager.removeBlock(server, g);
                data.setDirty();
                sendMenu(p);
            }
            case Payloads.Action.SET_STYLE -> {
                int s = Math.max(0, Math.min(GraveStyles.COUNT, a.index()));
                if (s > 0 && !com.alexgodly.graves.StylePicker.allowed(s - 1)) {
                    p.sendSystemMessage(GraveManager.prefix().append(net.minecraft.network.chat.Component.literal("That grave style is turned off on this server.")
                            .withStyle(net.minecraft.ChatFormatting.RED)));
                    return;
                }
                data.styles.put(p.getUUID(), s);
                data.setDirty();
                sendMenu(p);
            }
            case Payloads.Action.CRAFT -> craft(p, a.text(), Math.max(1, Math.min(64, a.grave())));
            case Payloads.Action.EDIT_TEXT -> com.alexgodly.graves.TombstoneBlockEntity.applyEdit(p, a.text());
            case Payloads.Action.SAVE_SETTINGS -> {
                if (!admin) return;
                GravesConfig.INSTANCE = GravesConfig.fromJson(a.text());
                GravesConfig.save();
                p.sendSystemMessage(GraveManager.prefix().append(Component.literal("Settings saved.").withStyle(ChatFormatting.GREEN)));
                sendMenu(p);
            }
            default -> {
            }
        }
    }

    private static void refresh(ServerPlayer p, GraveRecord g, Payloads.Action a) {
        if (a.index() == 1 && g != null) sendView(p, g);
        else sendMenu(p);
    }

    private static void deny(ServerPlayer p, String msg) {
        p.sendSystemMessage(GraveManager.prefix().append(Component.literal(msg).withStyle(ChatFormatting.RED)));
    }

    private static Payloads.Row row(MinecraftServer server, GraveRecord g) {
        long now = GraveManager.now(server);
        long prot = g.isProtected(now) ? Math.max(1, (g.protectedUntil - now) / 1200 + 1) : 0;
        return new Payloads.Row(g.id, g.ownerName, g.dimension, g.pos, (now - g.created) / 1200, g.stackCount(),
                g.state.name(), prot, g.isActive(), (g.closed ? 1 : 0) | (g.carryAll ? 2 : 0), g.requests.size());
    }

    public static void sendMenu(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        GraveData data = GraveData.get(server);
        boolean admin = p.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
        List<Payloads.Row> mine = new ArrayList<>(), history = new ArrayList<>(), all = new ArrayList<>();
        List<GraveRecord> own = new ArrayList<>(data.of(p.getUUID()));
        Collections.reverse(own);
        for (GraveRecord g : own) {
            if (g.isActive()) mine.add(row(server, g));
            if (history.size() < 100) history.add(row(server, g));
        }
        if (admin) {
            List<GraveRecord> act = data.active();
            Collections.reverse(act);
            for (GraveRecord g : act) all.add(row(server, g));
        }
        Payloads.toClient.accept(p, new Payloads.Menu(admin, admin || GravesConfig.get().playersCanTeleport,
                data.styles.getOrDefault(p.getUUID(), 0), mine, history, all, admin ? GravesConfig.toJson() : "",
                com.alexgodly.graves.Crafting.all(server.getRecipeManager(), server.registryAccess())));
    }

    private static String requests(GraveRecord g) {
        StringBuilder sb = new StringBuilder();
        for (java.util.Map.Entry<java.util.UUID, String> e : g.requests.entrySet()) sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        return sb.toString();
    }

    public static void sendView(ServerPlayer p, GraveRecord g) {
        MinecraftServer server = p.level().getServer();
        long now = GraveManager.now(server);
        List<String> slots = new ArrayList<>();
        List<ItemStack> items = new ArrayList<>();
        for (GraveRecord.Entry e : g.items) {
            slots.add(e.slot());
            items.add(e.stack().copy());
        }
        boolean canTake = GraveManager.accessMode(p, g) != null && GraveManager.near(p, g);
        Payloads.toClient.accept(p, new Payloads.View(g.id, g.ownerName, g.dimension, g.pos, (now - g.created) / 1200,
                g.isProtected(now) ? Math.max(1, (g.protectedUntil - now) / 1200 + 1) : 0, g.xpLevel, g.deathMessage, slots, items,
                canTake, p.getUUID().equals(g.owner), p.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER), GraveManager.canTeleport(p, g),
                (g.closed ? 1 : 0) | (g.carryAll ? 2 : 0), p.getUUID().equals(g.owner) || p.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER) ? requests(g) : ""));
    }

    /** Quick craft from the Recipes tab: checked fully here, ingredients come from the main inventory. */
    private static void craft(ServerPlayer p, String id, int times) {
        net.minecraft.resources.Identifier rl = net.minecraft.resources.Identifier.tryParse(id);
        if (rl == null || !rl.getNamespace().equals(com.alexgodly.graves.Graves.MODID)) return;
        com.alexgodly.graves.Crafting.Entry e = com.alexgodly.graves.Crafting.find(p.level().getServer().getRecipeManager(), p.level().getServer().registryAccess(), rl);
        if (e == null || !com.alexgodly.graves.Crafting.visible(e.result())) {
            deny(p, "That recipe is turned off on this server.");
            return;
        }
        e = com.alexgodly.graves.Crafting.specialize(e, p.getInventory());
        int made = 0;
        while (made < times && com.alexgodly.graves.Crafting.craftOnce(e, p.getInventory())) {
            ItemStack out = e.result().copy();
            if (!p.getInventory().add(out)) p.drop(out, false, net.minecraft.util.Prediction.SERVER_ONLY);
            made++;
        }
        p.containerMenu.broadcastChanges();
        p.inventoryMenu.broadcastChanges();
        if (made == 0) {
            p.sendOverlayMessage(Component.literal("You don't have the ingredients.").withStyle(ChatFormatting.RED));
        } else {
            p.sendOverlayMessage(Component.literal("Crafted " + made + " × ").withStyle(ChatFormatting.GREEN)
                    .append(e.result().getHoverName().copy().withStyle(ChatFormatting.GOLD)));
            p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1f);
        }
    }
}
