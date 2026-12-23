package com.alexgodly.graves.net;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.alexgodly.graves.Graves;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Packets between the grave screens and the server. */
public final class Payloads {
    private Payloads() {}

    /** A packet: its channel id and how to write it. */
    public interface Payload {
        ResourceLocation channel();

        void write(FriendlyByteBuf b);
    }

    /** Set by each loader: how to send packets. */
    public static BiConsumer<ServerPlayer, Payload> toClient;
    public static Consumer<Payload> toServer;

    private static ResourceLocation key(String path) {
        return new ResourceLocation(Graves.MODID, path);
    }

    // ------------------------------------------------------------ client -> server
    /** One button press in a grave screen. */
    public record Action(int action, int grave, int index, String text) implements Payload {
        public static final int OPEN_MENU = 0, VIEW = 1, TAKE = 2, TAKE_ALL = 3, TELEPORT = 4, OPEN_TO_ALL = 5, REVOKE = 6,
                RESTORE = 7, DELETE = 8, SET_STYLE = 9, SAVE_SETTINGS = 10, CRAFT = 11, EDIT_TEXT = 12, CARRY_ALL = 13, ANSWER = 14;
        public static final ResourceLocation ID = key("action");

        public Action(int action, int grave, int index) {
            this(action, grave, index, "");
        }

        @Override
        public ResourceLocation channel() {
            return ID;
        }

        @Override
        public void write(FriendlyByteBuf b) {
            b.writeVarInt(action); b.writeVarInt(grave); b.writeVarInt(index); b.writeUtf(text, 32767);
        }

        public static Action read(FriendlyByteBuf b) {
            return new Action(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readUtf(32767));
        }
    }

    // ------------------------------------------------------------ server -> client
    /** One line in the graves menu. */
    /** flags: 1 = closed by the owner, 2 = anyone can carry it. requests = players waiting for an answer. */
    public record Row(int id, String owner, String dimension, BlockPos pos, long ageMinutes, int stacks, String state, long protectedMinutes, boolean active,
                      int flags, int requests) {
        void write(FriendlyByteBuf b) {
            b.writeVarInt(id); b.writeUtf(owner); b.writeUtf(dimension); b.writeBlockPos(pos);
            b.writeVarLong(ageMinutes); b.writeVarInt(stacks); b.writeUtf(state); b.writeVarLong(protectedMinutes); b.writeBoolean(active);
            b.writeVarInt(flags); b.writeVarInt(requests);
        }

        static Row read(FriendlyByteBuf b) {
            return new Row(b.readVarInt(), b.readUtf(), b.readUtf(), b.readBlockPos(), b.readVarLong(), b.readVarInt(), b.readUtf(), b.readVarLong(), b.readBoolean(),
                    b.readVarInt(), b.readVarInt());
        }

        public boolean closed() {
            return (flags & 1) != 0;
        }

        public boolean carryAll() {
            return (flags & 2) != 0;
        }

        /** Anyone can take the items right now. */
        public boolean open() {
            return active && protectedMinutes <= 0 && !closed();
        }
    }

    /** The graves menu: my graves, history and (admins) all graves. */
    public record Menu(boolean admin, boolean canTeleport, int style, List<Row> mine, List<Row> history, List<Row> all, String settingsJson)
            implements Payload {
        public static final ResourceLocation ID = key("menu");

        @Override
        public ResourceLocation channel() {
            return ID;
        }

        @Override
        public void write(FriendlyByteBuf b) {
            b.writeBoolean(admin); b.writeBoolean(canTeleport); b.writeVarInt(style);
            rows(b, mine); rows(b, history); rows(b, all); b.writeUtf(settingsJson, 32767);
        }

        public static Menu read(FriendlyByteBuf b) {
            return new Menu(b.readBoolean(), b.readBoolean(), b.readVarInt(), rows(b), rows(b), rows(b), b.readUtf(32767));
        }
    }

    /** What is inside one grave. */
    public record View(int id, String owner, String dimension, BlockPos pos, long ageMinutes, long protectedMinutes, int xpLevels,
                       String death, List<String> slots, List<ItemStack> items, boolean canTake, boolean isOwner, boolean admin,
                       boolean canTeleport, int flags, String requests) implements Payload {
        public static final ResourceLocation ID = key("view");

        @Override
        public ResourceLocation channel() {
            return ID;
        }

        @Override
        public void write(FriendlyByteBuf b) {
            b.writeVarInt(id); b.writeUtf(owner); b.writeUtf(dimension); b.writeBlockPos(pos);
            b.writeVarLong(ageMinutes); b.writeVarLong(protectedMinutes); b.writeVarInt(xpLevels); b.writeUtf(death, 32767);
            b.writeVarInt(items.size());
            for (int i = 0; i < items.size(); i++) {
                b.writeUtf(slots.get(i));
                b.writeItem(items.get(i));
            }
            b.writeBoolean(canTake); b.writeBoolean(isOwner); b.writeBoolean(admin); b.writeBoolean(canTeleport);
            b.writeVarInt(flags); b.writeUtf(requests, 32767);
        }

        public static View read(FriendlyByteBuf b) {
            int id = b.readVarInt();
            String owner = b.readUtf(), dim = b.readUtf();
            BlockPos pos = b.readBlockPos();
            long age = b.readVarLong(), prot = b.readVarLong();
            int xp = b.readVarInt();
            String death = b.readUtf(32767);
            int n = b.readVarInt();
            List<String> slots = new ArrayList<>();
            List<ItemStack> items = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                slots.add(b.readUtf());
                items.add(b.readItem());
            }
            return new View(id, owner, dim, pos, age, prot, xp, death, slots, items, b.readBoolean(), b.readBoolean(), b.readBoolean(), b.readBoolean(),
                    b.readVarInt(), b.readUtf(32767));
        }

        public boolean closed() {
            return (flags & 1) != 0;
        }

        public boolean carryAll() {
            return (flags & 2) != 0;
        }

        /** Players asking for access, as {id, name} pairs. */
        public List<String[]> requestList() {
            List<String[]> out = new ArrayList<>();
            for (String line : requests.split("\n")) {
                int i = line.indexOf('=');
                if (i > 0) out.add(new String[] {line.substring(0, i), line.substring(i + 1)});
            }
            return out;
        }
    }

    private static void rows(FriendlyByteBuf b, List<Row> rows) {
        b.writeVarInt(rows.size());
        for (Row r : rows) r.write(b);
    }

    private static List<Row> rows(FriendlyByteBuf b) {
        int n = b.readVarInt();
        List<Row> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(Row.read(b));
        return out;
    }
}
