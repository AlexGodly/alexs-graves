package com.alexgodly.graves;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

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
    /** What marks it: 0 = grave, 1 = corpse only, 2 = grave with the corpse next to it. */
    public int marker;
    /** The corpse lies under a dirt mound. */
    public boolean buried;
    /** Where the corpse is when there is a grave too (null = no corpse block). */
    public BlockPos corpsePos;
    /** The owner closed it: only they (and players they let in) can open it, even after protection ends. */
    public boolean closed;
    /** Anyone can pick it up and carry it to the owner. */
    public boolean carryAll;
    /** Players asking for access: id -> name. */
    public final java.util.Map<UUID, String> requests = new java.util.LinkedHashMap<>();
    /** The owner's skin, for the body. */
    public net.minecraft.world.item.component.ResolvableProfile profile;

    public boolean isActive() {
        return state == State.WAITING;
    }

    public boolean isProtected(long now) {
        return closed || protectedUntil > now;
    }

    public int stackCount() {
        return items.size();
    }

    public CompoundTag save(HolderLookup.Provider reg, boolean withItems) {
        CompoundTag t = new CompoundTag();
        t.putInt("id", id);
        if (owner != null) t.putUUID("owner", owner);
        t.putString("name", ownerName);
        t.putString("dim", dimension);
        t.put("pos", NbtUtils.writeBlockPos(pos));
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
            ListTag list = new ListTag();
            for (Entry e : items) {
                if (e.stack().isEmpty()) continue;
                CompoundTag it = new CompoundTag();
                it.putString("slot", e.slot());
                it.put("item", e.stack().save(reg));
                list.add(it);
            }
            t.put("items", list);
        }
        t.put("carry", uuids(carry));
        t.put("loot", uuids(loot));
        t.putInt("marker", marker);
        t.putBoolean("buried", buried);
        if (corpsePos != null) t.putIntArray("corpsePos", new int[] {corpsePos.getX(), corpsePos.getY(), corpsePos.getZ()});
        t.putBoolean("closed", closed);
        t.putBoolean("carryAll", carryAll);
        ListTag req = new ListTag();
        for (java.util.Map.Entry<UUID, String> e : requests.entrySet()) {
            CompoundTag r = new CompoundTag();
            r.putString("id", e.getKey().toString());
            r.putString("name", e.getValue());
            req.add(r);
        }
        t.put("requests", req);
        if (profile != null) net.minecraft.world.item.component.ResolvableProfile.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, profile).result().ifPresent(v -> t.put("profile", v));
        return t;
    }

    public static GraveRecord load(CompoundTag t, HolderLookup.Provider reg) {
        GraveRecord g = new GraveRecord();
        g.id = t.getInt("id");
        if (t.hasUUID("owner")) g.owner = t.getUUID("owner");
        g.ownerName = t.getString("name");
        g.dimension = t.getString("dim");
        g.pos = NbtUtils.readBlockPos(t, "pos").orElse(BlockPos.ZERO);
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
        ListTag list = t.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag it = list.getCompound(i);
            ItemStack s = ItemStack.parseOptional(reg, it.getCompound("item"));
            if (!s.isEmpty()) g.items.add(new Entry(it.getString("slot"), s));
        }
        readUuids(t.getList("carry", Tag.TAG_STRING), g.carry);
        readUuids(t.getList("loot", Tag.TAG_STRING), g.loot);
        g.marker = t.getInt("marker");
        g.buried = t.getBoolean("buried");
        int[] cp = t.getIntArray("corpsePos");
        g.corpsePos = cp.length == 3 ? new BlockPos(cp[0], cp[1], cp[2]) : null;
        g.closed = t.getBoolean("closed");
        g.carryAll = t.getBoolean("carryAll");
        ListTag req = t.getList("requests", Tag.TAG_COMPOUND);
        for (int i = 0; i < req.size(); i++) {
            CompoundTag r = req.getCompound(i);
            try {
                g.requests.put(UUID.fromString(r.getString("id")), r.getString("name"));
            } catch (IllegalArgumentException ignored) {
            }
        }
        g.profile = t.contains("profile") ? net.minecraft.world.item.component.ResolvableProfile.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, t.get("profile")).result().orElse(null) : null;
        return g;
    }

    private static ListTag uuids(Set<UUID> set) {
        ListTag l = new ListTag();
        for (UUID u : set) l.add(StringTag.valueOf(u.toString()));
        return l;
    }

    private static void readUuids(ListTag l, Set<UUID> out) {
        for (int i = 0; i < l.size(); i++) {
            try {
                out.add(UUID.fromString(l.getString(i)));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }
}
