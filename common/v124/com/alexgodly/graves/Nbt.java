package com.alexgodly.graves;

import java.util.Optional;

import com.mojang.serialization.Codec;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/** NBT reads with defaults (built into CompoundTag from 1.21.5). */
public final class Nbt {
    private Nbt() {}

    public static int intOr(CompoundTag t, String k, int d) {
        return t.contains(k) ? t.getInt(k) : d;
    }

    public static long longOr(CompoundTag t, String k, long d) {
        return t.contains(k) ? t.getLong(k) : d;
    }

    public static float floatOr(CompoundTag t, String k, float d) {
        return t.contains(k) ? t.getFloat(k) : d;
    }

    public static boolean boolOr(CompoundTag t, String k, boolean d) {
        return t.contains(k) ? t.getBoolean(k) : d;
    }

    public static String stringOr(CompoundTag t, String k, String d) {
        return t.contains(k) ? t.getString(k) : d;
    }

    public static <T> void store(CompoundTag t, String k, Codec<T> codec, T value) {
        codec.encodeStart(NbtOps.INSTANCE, value).result().ifPresent(v -> t.put(k, v));
    }

    public static <T> Optional<T> read(CompoundTag t, String k, Codec<T> codec) {
        return t.contains(k) ? codec.parse(NbtOps.INSTANCE, t.get(k)).result() : Optional.empty();
    }
}
