package com.alexgodly.graves;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.nbt.StringNBT;
import net.minecraft.nbt.INBT;
import net.minecraft.item.ItemStack;

/** Everything a grave holds. Kept in the world save so graves survive restarts and unloaded chunks. */
public final class GraveRecord {
    public enum State { WAITING, CLAIMED, TAKEN, CARRIED, COLLECTED, EXPIRED, DELETED, RESTORED }

    /** A stored stack and where it came from: "inv:5" for player inventory slot 5, or "acc:..." for accessory mods. */
    public record Entry(String slot, ItemStack stack) {}

    public int id;
    public UUID owner;
    public String ownerName = "";
    public String dimension = "minecraft:overworld";
    public BlockPos pos = BlockPos.ZERO;
    public long created;
    public long protectedUntil;
    public long expiresAt;
    public int xpLevel;
    public float xpProgress;
    public int xpTotal;
    public int xpVanilla;
    public int style;
    public String deathMessage = "";
    public State state = State.WAITING;
    public final List<Entry> items = new ArrayList<>();
    public final Set<UUID> carry = new LinkedHashSet<>();
    public final Set<UUID> loot = new LinkedHashSet<>();

    public boolean isActive() {
        return state == State.WAITING;
    }

    public boolean isProtected(long now) {
        return protectedUntil > now;
    }

    public int stackCount() {
        return items.size();
    }

    public CompoundNBT save(Object reg, boolean withItems) {
        CompoundNBT t = new CompoundNBT();
        t.putInt("id", id);
        if (owner != null) t.putUUID("owner", owner);
        t.putString("name", ownerName);
        t.putString("dim", dimension);
        t.put("pos", NBTUtil.writeBlockPos(pos));
        t.putLong("created", created);
        t.putLong("protected", protectedUntil);
        t.putLong("expires", expiresAt);
        t.putInt("xpLevel", xpLevel);
        t.putFloat("xpProgress", xpProgress);
        t.putInt("xpTotal", xpTotal);
        t.putInt("xpVanilla", xpVanilla);
        t.putInt("style", style);
        t.putString("death", deathMessage);
        t.putString("state", state.name());
        t.putInt("stacks", items.size());
        if (withItems) {
            ListNBT list = new ListNBT();
            for (Entry e : items) {
                if (e.stack().isEmpty()) continue;
                CompoundNBT it = new CompoundNBT();
                it.putString("slot", e.slot());
                it.put("item", e.stack().save(new CompoundNBT()));
                list.add(it);
            }
            t.put("items", list);
        }
        t.put("carry", uuids(carry));
        t.put("loot", uuids(loot));
        return t;
    }

    public static GraveRecord load(CompoundNBT t, Object reg) {
        GraveRecord g = new GraveRecord();
        g.id = t.getInt("id");
        if (t.hasUUID("owner")) g.owner = t.getUUID("owner");
        g.ownerName = t.getString("name");
        g.dimension = t.getString("dim");
        g.pos = t.contains("pos", 10) ? NBTUtil.readBlockPos(t.getCompound("pos")) : BlockPos.ZERO;
        g.created = t.getLong("created");
        g.protectedUntil = t.getLong("protected");
        g.expiresAt = t.getLong("expires");
        g.xpLevel = t.getInt("xpLevel");
        g.xpProgress = t.getFloat("xpProgress");
        g.xpTotal = t.getInt("xpTotal");
        g.xpVanilla = t.getInt("xpVanilla");
        g.style = t.getInt("style");
        g.deathMessage = t.getString("death");
        try {
            g.state = State.valueOf(t.getString("state"));
        } catch (IllegalArgumentException e) {
            g.state = State.WAITING;
        }
        ListNBT list = t.getList("items", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundNBT it = list.getCompound(i);
            ItemStack s = ItemStack.of(it.getCompound("item"));
            if (!s.isEmpty()) g.items.add(new Entry(it.getString("slot"), s));
        }
        readUuids(t.getList("carry", 8), g.carry);
        readUuids(t.getList("loot", 8), g.loot);
        return g;
    }

    private static ListNBT uuids(Set<UUID> set) {
        ListNBT l = new ListNBT();
        for (UUID u : set) l.add(StringNBT.valueOf(u.toString()));
        return l;
    }

    private static void readUuids(ListNBT l, Set<UUID> out) {
        for (int i = 0; i < l.size(); i++) {
            try {
                out.add(UUID.fromString(l.getString(i)));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }
}
