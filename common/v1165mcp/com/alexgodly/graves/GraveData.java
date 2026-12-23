package com.alexgodly.graves;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.INBT;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.storage.WorldSavedData;

/** All graves and the death history, saved with the world. */
public final class GraveData extends WorldSavedData {
    public GraveData() {
        super(Graves.MODID);
    }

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
        return server.overworld().getDataStorage().computeIfAbsent(GraveData::new, Graves.MODID);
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

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        Object reg = null;
        tag.putInt("next", nextId);
        ListNBT list = new ListNBT();
        for (GraveRecord g : graves.values()) {
            boolean keepItems = g.isActive() || g.state == GraveRecord.State.CARRIED;
            list.add(g.save(reg, keepItems));
        }
        tag.put("graves", list);
        CompoundNBT owed = new CompoundNBT();
        owedXp.forEach((k, v) -> owed.putInt(k.toString(), v));
        tag.put("owed", owed);
        CompoundNBT st = new CompoundNBT();
        styles.forEach((k, v) -> st.putInt(k.toString(), v));
        tag.put("styles", st);
        CompoundNBT bg = new CompoundNBT();
        bags.forEach((k, v) -> bg.putIntArray(k, v.stream().mapToInt(Integer::intValue).toArray()));
        tag.put("bags", bg);
        return tag;
    }

    @Override
    public void load(CompoundNBT tag) {
        Object reg = null;
        GraveData d = this;
        d.nextId = Math.max(1, tag.getInt("next"));
        ListNBT list = tag.getList("graves", 10);
        for (int i = 0; i < list.size(); i++) {
            GraveRecord g = GraveRecord.load(list.getCompound(i), reg);
            d.graves.put(g.id, g);
        }
        CompoundNBT owed = tag.getCompound("owed");
        for (String k : owed.getAllKeys()) d.owedXp.put(UUID.fromString(k), owed.getInt(k));
        CompoundNBT st = tag.getCompound("styles");
        for (String k : st.getAllKeys()) d.styles.put(UUID.fromString(k), st.getInt(k));
        CompoundNBT bg = tag.getCompound("bags");
        for (String k : bg.getAllKeys()) {
            List<Integer> l = new ArrayList<>();
            for (int v : bg.getIntArray(k)) l.add(v);
            d.bags.put(k, l);
        }
    }
}
