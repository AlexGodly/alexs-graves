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

import net.minecraft.util.text.TextFormatting;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.command.arguments.EntityArgument;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;

import static com.alexgodly.graves.GraveManager.button;
import static com.alexgodly.graves.GraveManager.coords;
import static com.alexgodly.graves.GraveManager.gray;
import static com.alexgodly.graves.GraveManager.prefix;

/** /graves and its sub-commands. */
public final class GravesCommands {
    private GravesCommands() {}

    public static void register(CommandDispatcher<CommandSource> d) {
        d.register(Commands.literal("graves")
                .executes(c -> {
                    com.alexgodly.graves.net.ServerNet.sendMenu(c.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("help").executes(c -> help(c.getSource())))
                .then(Commands.literal("list").executes(c -> list(c, null, false))
                        .then(Commands.argument("player", StringArgumentType.word()).requires(s -> s.hasPermission(2))
                                .executes(c -> list(c, StringArgumentType.getString(c, "player"), false))))
                .then(Commands.literal("history").executes(c -> list(c, null, true))
                        .then(Commands.argument("player", StringArgumentType.word()).requires(s -> s.hasPermission(2))
                                .executes(c -> list(c, StringArgumentType.getString(c, "player"), true))))
                .then(Commands.literal("all").requires(s -> s.hasPermission(2)).executes(GravesCommands::all))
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
                                .suggests((ctx, b) -> {
                                    b.suggest("random");
                                    for (String k : GraveStyles.KEYS) b.suggest(k);
                                    return b.buildFuture();
                                }).executes(GravesCommands::setStyle)))
                .then(Commands.literal("restore").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(GravesCommands::restore)))
                .then(Commands.literal("delete").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(GravesCommands::delete)))
                .then(Commands.literal("reload").requires(s -> s.hasPermission(2)).executes(c -> {
                    GravesConfig.load();
                    c.getSource().sendSuccess(prefix().append(gray("Settings reloaded.")), true);
                    return 1;
                })));
    }

    private static GraveData data(CommandContext<CommandSource> c) {
        return GraveData.get(c.getSource().getServer());
    }

    private static GraveRecord grave(CommandContext<CommandSource> c) {
        GraveRecord g = data(c).graves.get(IntegerArgumentType.getInteger(c, "id"));
        if (g == null) c.getSource().sendFailure(new net.minecraft.util.text.StringTextComponent("That grave does not exist."));
        return g;
    }

    private static boolean isOwner(CommandSource s, GraveRecord g) {
        return s.getEntity() != null && s.getEntity().getUUID().equals(g.owner);
    }

    private static int help(CommandSource s) {
        s.sendSuccess(prefix().append(new net.minecraft.util.text.StringTextComponent("How graves work").withStyle(TextFormatting.GOLD)), false);
        s.sendSuccess(gray(" When you die, your items, armor, accessories and XP go into a grave where you died."), false);
        s.sendSuccess(gray(" Right-click your grave to get everything back in the same slots. Sneak + right-click to see what is inside."), false);
        s.sendSuccess(gray(" Other players can open it after the protection time, or earlier if you give them access."), false);
        s.sendSuccess(new net.minecraft.util.text.StringTextComponent(" ").append(button("My graves", "/graves list", "List your graves", TextFormatting.AQUA))
                .append(" ").append(button("History", "/graves history", "Your past deaths", TextFormatting.AQUA))
                .append(" ").append(button("Grave style", "/graves style", "Pick the look of your grave", TextFormatting.AQUA)), false);
        return 1;
    }

    private static int list(CommandContext<CommandSource> c, String name, boolean history) throws CommandSyntaxException {
        CommandSource s = c.getSource();
        MinecraftServer server = s.getServer();
        UUID who;
        String label;
        if (name == null) {
            ServerPlayerEntity p = s.getPlayerOrException();
            who = p.getUUID();
            label = history ? "Your death history" : "Your graves";
        } else {
            who = null;
            for (GraveRecord g : data(c).graves.values()) if (g.ownerName.equalsIgnoreCase(name)) who = g.owner;
            if (who == null) {
                s.sendFailure(new net.minecraft.util.text.StringTextComponent("No graves found for " + name + "."));
                return 0;
            }
            label = (history ? "Death history of " : "Graves of ") + name;
        }
        List<GraveRecord> mine = new ArrayList<>(data(c).of(who));
        if (!history) mine.removeIf(g -> !g.isActive());
        Collections.reverse(mine);
        s.sendSuccess(prefix().append(new net.minecraft.util.text.StringTextComponent(label).withStyle(TextFormatting.GOLD)), false);
        if (mine.isEmpty()) s.sendSuccess(gray(history ? " No deaths yet." : " No graves."), false);
        int shown = 0;
        for (GraveRecord g : mine) {
            if (shown++ >= 20) break;
            s.sendSuccess(line(server, g, history, name != null || !history), false);
        }
        return mine.size();
    }

    static IFormattableTextComponent line(MinecraftServer server, GraveRecord g, boolean history, boolean buttons) {
        long ago = (GraveManager.now(server) - g.created) / 1200;
        IFormattableTextComponent m = new net.minecraft.util.text.StringTextComponent(" #" + g.id + " ").withStyle(TextFormatting.GOLD).append(coords(g))
                .append(gray(" " + GraveManager.dimName(g.dimension) + " • " + g.stackCount() + " stacks • " + ago + " min ago "));
        if (history || !g.isActive()) m.append(new net.minecraft.util.text.StringTextComponent(g.state.name().toLowerCase().replace('_', ' ')).withStyle(TextFormatting.AQUA));
        if (g.isActive() && buttons) {
            m.append(" ").append(button("Items", "/graves view " + g.id, "See what is inside", TextFormatting.AQUA))
                    .append(" ").append(button("Open to all", "/graves open " + g.id, "Let anyone collect it now", TextFormatting.GREEN))
                    .append(" ").append(button("Revoke", "/graves revoke " + g.id, "Remove access you gave to friends", TextFormatting.RED));
        }
        return m;
    }

    private static int all(CommandContext<CommandSource> c) {
        CommandSource s = c.getSource();
        List<GraveRecord> act = data(c).active();
        s.sendSuccess(prefix().append(new net.minecraft.util.text.StringTextComponent("All graves (" + act.size() + ")").withStyle(TextFormatting.GOLD)), false);
        for (GraveRecord g : act) {
            s.sendSuccess(new net.minecraft.util.text.StringTextComponent(" #" + g.id + " ").withStyle(TextFormatting.GOLD)
                    .append(new net.minecraft.util.text.StringTextComponent(g.ownerName + " ").withStyle(TextFormatting.WHITE)).append(coords(g))
                    .append(gray(" " + GraveManager.dimName(g.dimension) + " • " + g.stackCount() + " stacks "))
                    .append(button("Items", "/graves view " + g.id, "See what is inside", TextFormatting.AQUA)).append(" ")
                    .append(button("Restore", "/graves restore " + g.id, "Give everything back to the owner (must be online)", TextFormatting.GREEN)).append(" ")
                    .append(button("Delete", "/graves delete " + g.id, "Delete this grave and its items forever", TextFormatting.RED)), false);
        }
        return act.size();
    }

    private static int view(CommandContext<CommandSource> c) throws CommandSyntaxException {
        GraveRecord g = grave(c);
        if (g == null) return 0;
        ServerPlayerEntity p = c.getSource().getPlayerOrException();
        if (!isOwner(c.getSource(), g) && !c.getSource().hasPermission(2)) {
            c.getSource().sendFailure(new net.minecraft.util.text.StringTextComponent("You can only look inside your own graves."));
            return 0;
        }
        GraveManager.view(p, g);
        return 1;
    }

    private static int tp(CommandContext<CommandSource> c) throws CommandSyntaxException {
        GraveRecord g = grave(c);
        if (g == null) return 0;
        ServerPlayerEntity p = c.getSource().getPlayerOrException();
        boolean ok = c.getSource().hasPermission(2) || (GravesConfig.get().playersCanTeleport && isOwner(c.getSource(), g));
        if (!ok) {
            c.getSource().sendFailure(new net.minecraft.util.text.StringTextComponent("You don't have permission to teleport to graves. Only admins can do that."));
            return 0;
        }
        ServerWorld level = GraveManager.level(c.getSource().getServer(), g.dimension);
        if (level == null) return 0;
        p.teleportTo(level, g.pos.getX() + 0.5, g.pos.getY() + 1, g.pos.getZ() + 0.5, p.yRot, p.xRot);
        c.getSource().sendSuccess(prefix().append(gray("Teleported to grave #" + g.id + ".")), false);
        return 1;
    }

    private static int openToAll(CommandContext<CommandSource> c) {
        GraveRecord g = grave(c);
        if (g == null || !g.isActive()) return 0;
        if (!isOwner(c.getSource(), g) && !c.getSource().hasPermission(2)) return 0;
        g.protectedUntil = 0;
        ServerWorld level = GraveManager.level(c.getSource().getServer(), g.dimension);
        if (level != null && level.isLoaded(g.pos) && level.getBlockEntity(g.pos) instanceof GraveBlockEntity be) {
            be.protectedUntil = 0;
            be.sync();
        }
        data(c).setDirty();
        c.getSource().sendSuccess(prefix().append(new net.minecraft.util.text.StringTextComponent("Anyone can now collect grave #" + g.id + ".").withStyle(TextFormatting.GREEN)), false);
        return 1;
    }

    private static int revoke(CommandContext<CommandSource> c) {
        GraveRecord g = grave(c);
        if (g == null || (!isOwner(c.getSource(), g) && !c.getSource().hasPermission(2))) return 0;
        g.carry.clear();
        g.loot.clear();
        data(c).setDirty();
        c.getSource().sendSuccess(prefix().append(new net.minecraft.util.text.StringTextComponent("Access removed.").withStyle(TextFormatting.GREEN)), false);
        return 1;
    }

    private static int ask(CommandContext<CommandSource> c) throws CommandSyntaxException {
        GraveRecord g = grave(c);
        if (g == null || !g.isActive()) return 0;
        ServerPlayerEntity asker = c.getSource().getPlayerOrException();
        ServerPlayerEntity owner = c.getSource().getServer().getPlayerList().getPlayer(g.owner);
        if (owner == null) {
            c.getSource().sendFailure(new net.minecraft.util.text.StringTextComponent(g.ownerName + " is not online right now."));
            return 0;
        }
        String n = asker.getGameProfile().getName();
        owner.sendMessage(prefix().append(new net.minecraft.util.text.StringTextComponent(n + " asks for access to your grave #" + g.id + ": ").withStyle(TextFormatting.YELLOW))
                .append(button("Let carry", "/graves allow " + g.id + " " + n + " carry", n + " can pick up your grave as a sealed item and bring it to you", TextFormatting.GREEN)).append(" ")
                .append(button("Let collect", "/graves allow " + g.id + " " + n + " collect", n + " gets all the items (you get the XP)", TextFormatting.GOLD)).append(" ")
                .append(button("Deny", "/graves deny " + g.id + " " + n, "Say no", TextFormatting.RED)), net.minecraft.util.Util.NIL_UUID);
        c.getSource().sendSuccess(prefix().append(new net.minecraft.util.text.StringTextComponent("Request sent to " + g.ownerName + ".").withStyle(TextFormatting.GREEN)), false);
        return 1;
    }

    private static int allow(CommandContext<CommandSource> c, boolean carry) throws CommandSyntaxException {
        GraveRecord g = grave(c);
        if (g == null || !g.isActive()) return 0;
        if (!isOwner(c.getSource(), g)) {
            c.getSource().sendFailure(new net.minecraft.util.text.StringTextComponent("That is not your grave."));
            return 0;
        }
        ServerPlayerEntity friend = EntityArgument.getPlayer(c, "player");
        (carry ? g.carry : g.loot).add(friend.getUUID());
        data(c).setDirty();
        friend.sendMessage(prefix().append(new net.minecraft.util.text.StringTextComponent(carry
                ? "You can now pick up grave #" + g.id + " and carry it to " + g.ownerName + "."
                : "You can now collect the items from grave #" + g.id + ".").withStyle(TextFormatting.GREEN)), net.minecraft.util.Util.NIL_UUID);
        c.getSource().sendSuccess(prefix().append(new net.minecraft.util.text.StringTextComponent("Done.").withStyle(TextFormatting.GREEN)), false);
        return 1;
    }

    private static int deny(CommandContext<CommandSource> c) throws CommandSyntaxException {
        GraveRecord g = grave(c);
        if (g == null || !isOwner(c.getSource(), g)) return 0;
        ServerPlayerEntity friend = EntityArgument.getPlayer(c, "player");
        friend.sendMessage(prefix().append(new net.minecraft.util.text.StringTextComponent("Your request for grave #" + g.id + " was denied.").withStyle(TextFormatting.RED)), net.minecraft.util.Util.NIL_UUID);
        return 1;
    }

    private static int styles(CommandContext<CommandSource> c) {
        c.getSource().sendSuccess(prefix().append(new net.minecraft.util.text.StringTextComponent("Pick your grave style (or press G for the menu)").withStyle(TextFormatting.GOLD)), false);
        c.getSource().sendSuccess(new net.minecraft.util.text.StringTextComponent(" ").append(button("Random", "/graves style random", "A random style every time", TextFormatting.YELLOW)), false);
        for (int t = 0; t < GraveStyles.THEMES.length; t++) {
            String th = GraveStyles.THEMES[t];
            IFormattableTextComponent m = new net.minecraft.util.text.StringTextComponent(" " + Character.toUpperCase(th.charAt(0)) + th.substring(1) + ":").withStyle(TextFormatting.GOLD);
            for (int i = 0; i < GraveStyles.COUNT; i++) {
                if (GraveStyles.THEME[i] != t || !StylePicker.allowed(i)) continue;
                m.append(" ").append(button(GraveStyles.NAMES[i], "/graves style " + GraveStyles.KEYS[i], "Always use the " + GraveStyles.NAMES[i], TextFormatting.AQUA));
            }
            c.getSource().sendSuccess(m, false);
        }
        return 1;
    }

    private static int setStyle(CommandContext<CommandSource> c) throws CommandSyntaxException {
        ServerPlayerEntity p = c.getSource().getPlayerOrException();
        String key = StringArgumentType.getString(c, "style");
        int st = key.equals("random") || key.equals("0") ? 0 : GraveStyles.byKey(key) + 1;
        if (st < 0 || (st > 0 && !StylePicker.allowed(st - 1))) {
            c.getSource().sendFailure(new net.minecraft.util.text.StringTextComponent("No grave style called " + key + "."));
            return 0;
        }
        data(c).styles.put(p.getUUID(), st);
        data(c).setDirty();
        c.getSource().sendSuccess(prefix().append(new net.minecraft.util.text.StringTextComponent("Grave style saved.").withStyle(TextFormatting.GREEN)), false);
        return 1;
    }

    private static int restore(CommandContext<CommandSource> c) {
        GraveRecord g = grave(c);
        if (g == null || !(g.isActive() || g.state == GraveRecord.State.CARRIED)) return 0;
        ServerPlayerEntity owner = c.getSource().getServer().getPlayerList().getPlayer(g.owner);
        if (owner == null) {
            c.getSource().sendFailure(new net.minecraft.util.text.StringTextComponent("The owner must be online."));
            return 0;
        }
        GraveManager.claim(c.getSource().getServer(), g, owner, GraveManager.Mode.ADMIN);
        c.getSource().sendSuccess(prefix().append(new net.minecraft.util.text.StringTextComponent("Restored grave #" + g.id + " to " + g.ownerName + ".").withStyle(TextFormatting.GREEN)), true);
        return 1;
    }

    private static int delete(CommandContext<CommandSource> c) {
        GraveRecord g = grave(c);
        if (g == null) return 0;
        g.items.clear();
        g.state = GraveRecord.State.DELETED;
        GraveManager.removeBlock(c.getSource().getServer(), g);
        data(c).setDirty();
        c.getSource().sendSuccess(prefix().append(new net.minecraft.util.text.StringTextComponent("Grave #" + g.id + " deleted.").withStyle(TextFormatting.YELLOW)), true);
        return 1;
    }
}
