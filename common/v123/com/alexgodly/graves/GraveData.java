package com.alexgodly.graves;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** All graves and the death history, saved with the world. */
public final class GraveData extends SavedData {
    /** Registries for reading and writing items, set before the data is loaded or saved. */
    static HolderLookup.Provider registries;
    private static final SavedData.Factory<GraveData> TYPE = new SavedData.Factory<>(GraveData::new, GraveData::load, null);

    public int nextId = 1;
    /** Every grave ever made, newest last. Claimed graves keep their info (without items) for the history. */
    public final Map<Integer, GraveRecord> graves = new LinkedHashMap<>();
    /** XP waiting for players whose grave a friend collected: uuid -> points. */
    public final Map<UUID, Integer> owedXp = new LinkedHashMap<>();
    /** Grave style each player picked (0 = random). */
    public final Map<UUID, Integer> styles = new LinkedHashMap<>();
    /** Random placer rounds: "uuid|category|theme" -> models not placed yet this round. */
    public final Map<String, List<Integer>> bags = new LinkedHashMap<>();

    public static GraveData get(MinecraftServer server) {
        registries = server.registryAccess();
        return server.overworld().getDataStorage().computeIfAbsent(TYPE, Graves.MODID + "_graves");
    }

    public List<GraveRecord> active() {
        List<GraveRecord> out = new ArrayList<>();
        for (GraveRecord g : graves.values()) if (g.isActive()) out.add(g);
        return out;
    }

    public List<GraveRecord> of(UUID owner) {
        List<GraveRecord> out = new ArrayList<>();
        for (GraveRecord g : graves.values()) if (owner.equals(g.owner)) out.add(g);
        return out;
    }

    /** Trim old finished graves so the save does not grow forever. */
    public void trimHistory(UUID owner) {
        int keep = Math.max(5, GravesConfig.get().historySize);
        List<GraveRecord> mine = of(owner);
        int extra = mine.size() - keep;
        for (GraveRecord g : mine) {
            if (extra <= 0) break;
            if (!g.isActive() && g.state != GraveRecord.State.CARRIED) {
                graves.remove(g.id);
                extra--;
            }
        }
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        tag.putInt("next", nextId);
        ListTag list = new ListTag();
        for (GraveRecord g : graves.values()) {
            boolean keepItems = g.isActive() || g.state == GraveRecord.State.CARRIED;
            list.add(g.save(reg, keepItems));
        }
        tag.put("graves", list);
        CompoundTag owed = new CompoundTag();
        owedXp.forEach((k, v) -> owed.putInt(k.toString(), v));
        tag.put("owed", owed);
        CompoundTag st = new CompoundTag();
        styles.forEach((k, v) -> st.putInt(k.toString(), v));
        tag.put("styles", st);
        CompoundTag bg = new CompoundTag();
        bags.forEach((k, v) -> bg.putIntArray(k, v.stream().mapToInt(Integer::intValue).toArray()));
        tag.put("bags", bg);
        return tag;
    }

    private static GraveData load(CompoundTag tag, HolderLookup.Provider reg) {
        GraveData d = new GraveData();
        d.nextId = Math.max(1, Nbt.intOr(tag, "next", 0));
        ListTag list = tag.getList("graves", 10);
        for (int i = 0; i < list.size(); i++) {
            GraveRecord g = GraveRecord.load(list.getCompound(i), reg);
            d.graves.put(g.id, g);
        }
        CompoundTag owed = tag.getCompound("owed");
        for (String k : owed.getAllKeys()) d.owedXp.put(UUID.fromString(k), Nbt.intOr(owed, k, 0));
        CompoundTag st = tag.getCompound("styles");
        for (String k : st.getAllKeys()) d.styles.put(UUID.fromString(k), Nbt.intOr(st, k, 0));
        CompoundTag bg = tag.getCompound("bags");
        for (String k : bg.getAllKeys()) {
            List<Integer> l = new ArrayList<>();
            for (int v : bg.getIntArray(k)) l.add(v);
            d.bags.put(k, l);
        }
        return d;
    }
}
