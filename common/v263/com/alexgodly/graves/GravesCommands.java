package com.alexgodly.graves;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import static com.alexgodly.graves.GraveManager.button;
import static com.alexgodly.graves.GraveManager.coords;
import static com.alexgodly.graves.GraveManager.gray;
import static com.alexgodly.graves.GraveManager.prefix;

/** /graves and its sub-commands. */
public final class GravesCommands {
    private GravesCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("graves")
                .executes(c -> {
                    com.alexgodly.graves.net.ServerNet.sendMenu(c.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("help").executes(c -> help(c.getSource())))
                .then(Commands.literal("list").executes(c -> list(c, null, false))
                        .then(Commands.argument("player", StringArgumentType.word()).requires(net.minecraft.commands.Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
                                .executes(c -> list(c, StringArgumentType.getString(c, "player"), false))))
                .then(Commands.literal("history").executes(c -> list(c, null, true))
                        .then(Commands.argument("player", StringArgumentType.word()).requires(net.minecraft.commands.Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
                                .executes(c -> list(c, StringArgumentType.getString(c, "player"), true))))
                .then(Commands.literal("all").requires(net.minecraft.commands.Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))).executes(GravesCommands::all))
                .then(Commands.literal("view").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(GravesCommands::view)))
                .then(Commands.literal("tp").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(GravesCommands::tp)))
                .then(Commands.literal("open").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(GravesCommands::openToAll)))
                .then(Commands.literal("revoke").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(GravesCommands::revoke)))
                .then(Commands.literal("ask").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(GravesCommands::ask)))
                .then(Commands.literal("allow").then(Commands.argument("id", IntegerArgumentType.integer(1))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.literal("carry").executes(c -> allow(c, true)))
                                .then(Commands.literal("collect").executes(c -> allow(c, false))))))
                .then(Commands.literal("deny").then(Commands.argument("id", IntegerArgumentType.integer(1))
                        .then(Commands.argument("player", EntityArgument.player()).executes(GravesCommands::deny))))
                .then(Commands.literal("style").executes(GravesCommands::styles)
                        .then(Commands.argument("style", StringArgumentType.word())
                                .suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, ctx, b) -> {
                                    b.suggest("random");
                                    for (String k : GraveStyles.KEYS) b.suggest(k);
                                    return b.buildFuture();
                                })).executes(GravesCommands::setStyle)))
                .then(Commands.literal("restore").requires(net.minecraft.commands.Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
                        .then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(GravesCommands::restore)))
                .then(Commands.literal("delete").requires(net.minecraft.commands.Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
                        .then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(GravesCommands::delete)))
                .then(Commands.literal("reload").requires(net.minecraft.commands.Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))).executes(c -> {
                    GravesConfig.load();
                    c.getSource().sendSuccess(() -> prefix().append(gray("Settings reloaded.")), true);
                    return 1;
                })));
    }

    private static GraveData data(CommandContext<CommandSourceStack> c) {
        return GraveData.get(c.getSource().getServer());
    }

    private static GraveRecord grave(CommandContext<CommandSourceStack> c) {
        GraveRecord g = data(c).graves.get(IntegerArgumentType.getInteger(c, "id"));
        if (g == null) c.getSource().sendFailure(Component.literal("That grave does not exist."));
        return g;
    }

    private static boolean isOwner(CommandSourceStack s, GraveRecord g) {
        return s.getEntity() != null && s.getEntity().getUUID().equals(g.owner);
    }

    private static int help(CommandSourceStack s) {
        s.sendSystemMessage(prefix().append(Component.literal("How graves work").withStyle(ChatFormatting.GOLD)));
        s.sendSystemMessage(gray(" When you die, your items, armor, accessories and XP go into a grave where you died."));
        s.sendSystemMessage(gray(" Right-click your grave to get everything back in the same slots. Sneak + right-click to see what is inside."));
        s.sendSystemMessage(gray(" Other players can open it after the protection time, or earlier if you give them access."));
        s.sendSystemMessage(Component.literal(" ").append(button("My graves", "/graves list", "List your graves", ChatFormatting.AQUA))
                .append(" ").append(button("History", "/graves history", "Your past deaths", ChatFormatting.AQUA))
                .append(" ").append(button("Grave style", "/graves style", "Pick the look of your grave", ChatFormatting.AQUA)));
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> c, String name, boolean history) throws CommandSyntaxException {
        CommandSourceStack s = c.getSource();
        MinecraftServer server = s.getServer();
        UUID who;
        String label;
        if (name == null) {
            ServerPlayer p = s.getPlayerOrException();
            who = p.getUUID();
            label = history ? "Your death history" : "Your graves";
        } else {
            who = null;
            for (GraveRecord g : data(c).graves.values()) if (g.ownerName.equalsIgnoreCase(name)) who = g.owner;
            if (who == null) {
                s.sendFailure(Component.literal("No graves found for " + name + "."));
                return 0;
            }
            label = (history ? "Death history of " : "Graves of ") + name;
        }
        List<GraveRecord> mine = new ArrayList<>(data(c).of(who));
        if (!history) mine.removeIf(g -> !g.isActive());
        Collections.reverse(mine);
        s.sendSystemMessage(prefix().append(Component.literal(label).withStyle(ChatFormatting.GOLD)));
        if (mine.isEmpty()) s.sendSystemMessage(gray(history ? " No deaths yet." : " No graves."));
        int shown = 0;
        for (GraveRecord g : mine) {
            if (shown++ >= 20) break;
            s.sendSystemMessage(line(server, g, history, name != null || !history));
        }
        return mine.size();
    }

    static MutableComponent line(MinecraftServer server, GraveRecord g, boolean history, boolean buttons) {
        long ago = (GraveManager.now(server) - g.created) / 1200;
        MutableComponent m = Component.literal(" #" + g.id + " ").withStyle(ChatFormatting.GOLD).append(coords(g))
                .append(gray(" " + GraveManager.dimName(g.dimension) + " • " + g.stackCount() + " stacks • " + ago + " min ago "));
        if (history || !g.isActive()) m.append(Component.literal(g.state.name().toLowerCase().replace('_', ' ')).withStyle(ChatFormatting.AQUA));
        if (g.isActive() && buttons) {
            m.append(" ").append(button("Items", "/graves view " + g.id, "See what is inside", ChatFormatting.AQUA))
                    .append(" ").append(button("Open to all", "/graves open " + g.id, "Let anyone collect it now", ChatFormatting.GREEN))
                    .append(" ").append(button("Revoke", "/graves revoke " + g.id, "Remove access you gave to friends", ChatFormatting.RED));
        }
        return m;
    }

    private static int all(CommandContext<CommandSourceStack> c) {
        CommandSourceStack s = c.getSource();
        List<GraveRecord> act = data(c).active();
        s.sendSystemMessage(prefix().append(Component.literal("All graves (" + act.size() + ")").withStyle(ChatFormatting.GOLD)));
        for (GraveRecord g : act) {
            s.sendSystemMessage(Component.literal(" #" + g.id + " ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(g.ownerName + " ").withStyle(ChatFormatting.WHITE)).append(coords(g))
                    .append(gray(" " + GraveManager.dimName(g.dimension) + " • " + g.stackCount() + " stacks "))
                    .append(button("Items", "/graves view " + g.id, "See what is inside", ChatFormatting.AQUA)).append(" ")
                    .append(button("Restore", "/graves restore " + g.id, "Give everything back to the owner (must be online)", ChatFormatting.GREEN)).append(" ")
                    .append(button("Delete", "/graves delete " + g.id, "Delete this grave and its items forever", ChatFormatting.RED)));
        }
        return act.size();
    }

    private static int view(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        GraveRecord g = grave(c);
        if (g == null) return 0;
        ServerPlayer p = c.getSource().getPlayerOrException();
        if (!isOwner(c.getSource(), g) && !c.getSource().permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)) {
            c.getSource().sendFailure(Component.literal("You can only look inside your own graves."));
            return 0;
        }
        GraveManager.view(p, g);
        return 1;
    }

    private static int tp(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        GraveRecord g = grave(c);
        if (g == null) return 0;
        ServerPlayer p = c.getSource().getPlayerOrException();
        boolean ok = c.getSource().permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER) || (GravesConfig.get().playersCanTeleport && isOwner(c.getSource(), g));
        if (!ok) {
            c.getSource().sendFailure(Component.literal("You don't have permission to teleport to graves. Only admins can do that."));
            return 0;
        }
        ServerLevel level = GraveManager.level(c.getSource().getServer(), g.dimension);
        if (level == null) return 0;
        p.teleportTo(level, g.pos.getX() + 0.5, g.pos.getY() + 1, g.pos.getZ() + 0.5, java.util.Set.of(), p.getYRot(), p.getXRot(), true);
        c.getSource().sendSuccess(() -> prefix().append(gray("Teleported to grave #" + g.id + ".")), false);
        return 1;
    }

    private static int openToAll(CommandContext<CommandSourceStack> c) {
        GraveRecord g = grave(c);
        if (g == null || !g.isActive()) return 0;
        if (!isOwner(c.getSource(), g) && !c.getSource().permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)) return 0;
        g.protectedUntil = 0;
        ServerLevel level = GraveManager.level(c.getSource().getServer(), g.dimension);
        if (level != null && level.isLoaded(g.pos) && level.getBlockEntity(g.pos) instanceof GraveBlockEntity be) {
            be.protectedUntil = 0;
            be.sync();
        }
        data(c).setDirty();
        c.getSource().sendSuccess(() -> prefix().append(Component.literal("Anyone can now collect grave #" + g.id + ".").withStyle(ChatFormatting.GREEN)), false);
        return 1;
    }

    private static int revoke(CommandContext<CommandSourceStack> c) {
        GraveRecord g = grave(c);
        if (g == null || (!isOwner(c.getSource(), g) && !c.getSource().permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))) return 0;
        g.carry.clear();
        g.loot.clear();
        data(c).setDirty();
        c.getSource().sendSuccess(() -> prefix().append(Component.literal("Access removed.").withStyle(ChatFormatting.GREEN)), false);
        return 1;
    }

    private static int ask(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        GraveRecord g = grave(c);
        if (g == null || !g.isActive()) return 0;
        ServerPlayer asker = c.getSource().getPlayerOrException();
        ServerPlayer owner = c.getSource().getServer().getPlayerList().getPlayer(g.owner);
        if (owner == null) {
            c.getSource().sendFailure(Component.literal(g.ownerName + " is not online right now."));
            return 0;
        }
        String n = asker.getGameProfile().name();
        owner.sendSystemMessage(prefix().append(Component.literal(n + " asks for access to your grave #" + g.id + ": ").withStyle(ChatFormatting.YELLOW))
                .append(button("Let carry", "/graves allow " + g.id + " " + n + " carry", n + " can pick up your grave as a sealed item and bring it to you", ChatFormatting.GREEN)).append(" ")
                .append(button("Let collect", "/graves allow " + g.id + " " + n + " collect", n + " gets all the items (you get the XP)", ChatFormatting.GOLD)).append(" ")
                .append(button("Deny", "/graves deny " + g.id + " " + n, "Say no", ChatFormatting.RED)));
        c.getSource().sendSuccess(() -> prefix().append(Component.literal("Request sent to " + g.ownerName + ".").withStyle(ChatFormatting.GREEN)), false);
        return 1;
    }

    private static int allow(CommandContext<CommandSourceStack> c, boolean carry) throws CommandSyntaxException {
        GraveRecord g = grave(c);
        if (g == null || !g.isActive()) return 0;
        if (!isOwner(c.getSource(), g)) {
            c.getSource().sendFailure(Component.literal("That is not your grave."));
            return 0;
        }
        ServerPlayer friend = EntityArgument.getPlayer(c, "player");
        (carry ? g.carry : g.loot).add(friend.getUUID());
        data(c).setDirty();
        friend.sendSystemMessage(prefix().append(Component.literal(carry
                ? "You can now pick up grave #" + g.id + " and carry it to " + g.ownerName + "."
                : "You can now collect the items from grave #" + g.id + ".").withStyle(ChatFormatting.GREEN)));
        c.getSource().sendSuccess(() -> prefix().append(Component.literal("Done.").withStyle(ChatFormatting.GREEN)), false);
        return 1;
    }

    private static int deny(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        GraveRecord g = grave(c);
        if (g == null || !isOwner(c.getSource(), g)) return 0;
        ServerPlayer friend = EntityArgument.getPlayer(c, "player");
        friend.sendSystemMessage(prefix().append(Component.literal("Your request for grave #" + g.id + " was denied.").withStyle(ChatFormatting.RED)));
        return 1;
    }

    private static int styles(CommandContext<CommandSourceStack> c) {
        c.getSource().sendSystemMessage(prefix().append(Component.literal("Pick your grave style (or press G for the menu)").withStyle(ChatFormatting.GOLD)));
        c.getSource().sendSystemMessage(Component.literal(" ").append(button("Random", "/graves style random", "A random style every time", ChatFormatting.YELLOW)));
        for (int t = 0; t < GraveStyles.THEMES.length; t++) {
            String th = GraveStyles.THEMES[t];
            MutableComponent m = Component.literal(" " + Character.toUpperCase(th.charAt(0)) + th.substring(1) + ":").withStyle(ChatFormatting.GOLD);
            for (int i = 0; i < GraveStyles.COUNT; i++) {
                if (GraveStyles.THEME[i] != t || !StylePicker.allowed(i)) continue;
                m.append(" ").append(button(GraveStyles.NAMES[i], "/graves style " + GraveStyles.KEYS[i], "Always use the " + GraveStyles.NAMES[i], ChatFormatting.AQUA));
            }
            c.getSource().sendSystemMessage(m);
        }
        return 1;
    }

    private static int setStyle(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String key = StringArgumentType.getString(c, "style");
        int st = key.equals("random") || key.equals("0") ? 0 : GraveStyles.byKey(key) + 1;
        if (st < 0 || (st > 0 && !StylePicker.allowed(st - 1))) {
            c.getSource().sendFailure(Component.literal("No grave style called " + key + "."));
            return 0;
        }
        data(c).styles.put(p.getUUID(), st);
        data(c).setDirty();
        c.getSource().sendSuccess(() -> prefix().append(Component.literal("Grave style saved.").withStyle(ChatFormatting.GREEN)), false);
        return 1;
    }

    private static int restore(CommandContext<CommandSourceStack> c) {
        GraveRecord g = grave(c);
        if (g == null || !(g.isActive() || g.state == GraveRecord.State.CARRIED)) return 0;
        ServerPlayer owner = c.getSource().getServer().getPlayerList().getPlayer(g.owner);
        if (owner == null) {
            c.getSource().sendFailure(Component.literal("The owner must be online."));
            return 0;
        }
        GraveManager.claim(c.getSource().getServer(), g, owner, GraveManager.Mode.ADMIN);
        c.getSource().sendSuccess(() -> prefix().append(Component.literal("Restored grave #" + g.id + " to " + g.ownerName + ".").withStyle(ChatFormatting.GREEN)), true);
        return 1;
    }

    private static int delete(CommandContext<CommandSourceStack> c) {
        GraveRecord g = grave(c);
        if (g == null) return 0;
        g.items.clear();
        g.state = GraveRecord.State.DELETED;
        GraveManager.removeBlock(c.getSource().getServer(), g);
        data(c).setDirty();
        c.getSource().sendSuccess(() -> prefix().append(Component.literal("Grave #" + g.id + " deleted.").withStyle(ChatFormatting.YELLOW)), true);
        return 1;
    }
}
