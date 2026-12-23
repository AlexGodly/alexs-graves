package com.alexgodly.graves.net;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.alexgodly.graves.Graves;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Packets between the grave screens and the server. */
public final class Payloads {
    private Payloads() {}

    /** Set by each loader: how to send packets. */
    public static BiConsumer<ServerPlayer, CustomPacketPayload> toClient;
    public static Consumer<CustomPacketPayload> toServer;

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String path) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Graves.MODID, path));
    }

    // ------------------------------------------------------------ client -> server
    /** One button press in a grave screen. */
    public record Action(int action, int grave, int index, String text) implements CustomPacketPayload {
        public static final int OPEN_MENU = 0, VIEW = 1, TAKE = 2, TAKE_ALL = 3, TELEPORT = 4, OPEN_TO_ALL = 5, REVOKE = 6,
                RESTORE = 7, DELETE = 8, SET_STYLE = 9, SAVE_SETTINGS = 10, CRAFT = 11, EDIT_TEXT = 12, CARRY_ALL = 13, ANSWER = 14;
        public static final Type<Action> TYPE = typeOf("action");
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.action); b.writeVarInt(p.grave); b.writeVarInt(p.index); b.writeUtf(p.text, 32767); },
                b -> new Action(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readUtf(32767)));

        public Action(int action, int grave, int index) {
            this(action, grave, index, "");
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ------------------------------------------------------------ server -> client
    /** One line in the graves menu. */
    /** flags: 1 = closed by the owner, 2 = anyone can carry it. requests = players waiting for an answer. */
    public record Row(int id, String owner, String dimension, BlockPos pos, long ageMinutes, int stacks, String state, long protectedMinutes, boolean active,
                      int flags, int requests) {
        static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.of(
                (b, r) -> {
                    b.writeVarInt(r.id); b.writeUtf(r.owner); b.writeUtf(r.dimension); b.writeBlockPos(r.pos);
                    b.writeVarLong(r.ageMinutes); b.writeVarInt(r.stacks); b.writeUtf(r.state); b.writeVarLong(r.protectedMinutes); b.writeBoolean(r.active);
                    b.writeVarInt(r.flags); b.writeVarInt(r.requests);
                },
                b -> new Row(b.readVarInt(), b.readUtf(), b.readUtf(), b.readBlockPos(), b.readVarLong(), b.readVarInt(), b.readUtf(), b.readVarLong(), b.readBoolean(),
                        b.readVarInt(), b.readVarInt()));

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
    public record Menu(boolean admin, boolean canTeleport, int style, List<Row> mine, List<Row> history, List<Row> all, String settingsJson,
                       List<com.alexgodly.graves.Crafting.Entry> recipes) implements CustomPacketPayload {
        public static final Type<Menu> TYPE = typeOf("menu");
        public static final StreamCodec<RegistryFriendlyByteBuf, Menu> CODEC = StreamCodec.of(
                (b, m) -> {
                    b.writeBoolean(m.admin); b.writeBoolean(m.canTeleport); b.writeVarInt(m.style);
                    rows(b, m.mine); rows(b, m.history); rows(b, m.all); b.writeUtf(m.settingsJson, 32767);
                    b.writeVarInt(m.recipes.size());
                    for (com.alexgodly.graves.Crafting.Entry e : m.recipes) {
                        b.writeUtf(e.id().toString());
                        for (int i = 0; i < 9; i++) net.minecraft.world.item.crafting.Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC.encode(b, java.util.Optional.ofNullable(e.grid().get(i)));
                        ItemStack.OPTIONAL_STREAM_CODEC.encode(b, e.result());
                    }
                },
                b -> {
                    Menu m = new Menu(b.readBoolean(), b.readBoolean(), b.readVarInt(), rows(b), rows(b), rows(b), b.readUtf(32767), new ArrayList<>());
                    int n = b.readVarInt();
                    for (int k = 0; k < n; k++) {
                        ResourceLocation id = ResourceLocation.parse(b.readUtf());
                        List<net.minecraft.world.item.crafting.Ingredient> grid = new ArrayList<>();
                        for (int i = 0; i < 9; i++) grid.add(net.minecraft.world.item.crafting.Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC.decode(b).orElse(null));
                        m.recipes.add(new com.alexgodly.graves.Crafting.Entry(id, grid, ItemStack.OPTIONAL_STREAM_CODEC.decode(b)));
                    }
                    return m;
                });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** What is inside one grave. */
    public record View(int id, String owner, String dimension, BlockPos pos, long ageMinutes, long protectedMinutes, int xpLevels,
                       String death, List<String> slots, List<ItemStack> items, boolean canTake, boolean isOwner, boolean admin,
                       boolean canTeleport, int flags, String requests) implements CustomPacketPayload {
        public static final Type<View> TYPE = typeOf("view");
        public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.of(
                (b, v) -> {
                    b.writeVarInt(v.id); b.writeUtf(v.owner); b.writeUtf(v.dimension); b.writeBlockPos(v.pos);
                    b.writeVarLong(v.ageMinutes); b.writeVarLong(v.protectedMinutes); b.writeVarInt(v.xpLevels); b.writeUtf(v.death, 32767);
                    b.writeVarInt(v.items.size());
                    for (int i = 0; i < v.items.size(); i++) {
                        b.writeUtf(v.slots.get(i));
                        ItemStack.OPTIONAL_STREAM_CODEC.encode(b, v.items.get(i));
                    }
                    b.writeBoolean(v.canTake); b.writeBoolean(v.isOwner); b.writeBoolean(v.admin); b.writeBoolean(v.canTeleport);
                    b.writeVarInt(v.flags); b.writeUtf(v.requests, 32767);
                },
                b -> {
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
                        items.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(b));
                    }
                    return new View(id, owner, dim, pos, age, prot, xp, death, slots, items, b.readBoolean(), b.readBoolean(), b.readBoolean(), b.readBoolean(),
                            b.readVarInt(), b.readUtf(32767));
                });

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

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static void rows(RegistryFriendlyByteBuf b, List<Row> rows) {
        b.writeVarInt(rows.size());
        for (Row r : rows) Row.CODEC.encode(b, r);
    }

    private static List<Row> rows(RegistryFriendlyByteBuf b) {
        int n = b.readVarInt();
        List<Row> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(Row.CODEC.decode(b));
        return out;
    }
}
