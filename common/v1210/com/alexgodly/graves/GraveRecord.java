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
        if (owner != null) t.store("owner", net.minecraft.core.UUIDUtil.CODEC, owner);
        t.putString("name", ownerName);
        t.putString("dim", dimension);
        t.putIntArray("pos", new int[] {pos.getX(), pos.getY(), pos.getZ()});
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
                ItemStack.CODEC.encodeStart(reg.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), e.stack()).result().ifPresent(v -> it.put("item", v));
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
        if (profile != null) t.store("profile", net.minecraft.world.item.component.ResolvableProfile.CODEC, profile);
        return t;
    }

    public static GraveRecord load(CompoundTag t, HolderLookup.Provider reg) {
        GraveRecord g = new GraveRecord();
        g.id = t.getIntOr("id", 0);
        g.owner = t.read("owner", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
        g.ownerName = t.getStringOr("name", "");
        g.dimension = t.getStringOr("dim", "");
        int[] p = t.getIntArray("pos").orElse(new int[0]);
        g.pos = p.length == 3 ? new BlockPos(p[0], p[1], p[2]) : BlockPos.ZERO;
        g.created = t.getLongOr("created", 0L);
        g.protectedUntil = t.getLongOr("protected", 0L);
        g.expiresAt = t.getLongOr("expires", 0L);
        g.xpLevel = t.getIntOr("xpLevel", 0);
        g.xpProgress = t.getFloatOr("xpProgress", 0f);
        g.xpTotal = t.getIntOr("xpTotal", 0);
        g.xpVanilla = t.getIntOr("xpVanilla", 0);
        g.style = t.getIntOr("style", 0);
        g.deathMessage = t.getStringOr("death", "");
        try {
            g.state = State.valueOf(t.getStringOr("state", ""));
        } catch (IllegalArgumentException e) {
            g.state = State.WAITING;
        }
        ListTag list = t.getListOrEmpty("items");
        for (int i = 0; i < list.size(); i++) {
            CompoundTag it = list.getCompoundOrEmpty(i);
            ItemStack s = it.get("item") == null ? ItemStack.EMPTY : ItemStack.OPTIONAL_CODEC.parse(reg.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), it.get("item")).result().orElse(ItemStack.EMPTY);
            if (!s.isEmpty()) g.items.add(new Entry(it.getStringOr("slot", ""), s));
        }
        readUuids(t.getListOrEmpty("carry"), g.carry);
        readUuids(t.getListOrEmpty("loot"), g.loot);
        g.marker = t.getIntOr("marker", 0);
        g.buried = t.getBooleanOr("buried", false);
        int[] cp = t.getIntArray("corpsePos").orElse(new int[0]);
        g.corpsePos = cp.length == 3 ? new BlockPos(cp[0], cp[1], cp[2]) : null;
        g.closed = t.getBooleanOr("closed", false);
        g.carryAll = t.getBooleanOr("carryAll", false);
        ListTag req = t.getListOrEmpty("requests");
        for (int i = 0; i < req.size(); i++) {
            CompoundTag r = req.getCompoundOrEmpty(i);
            try {
                g.requests.put(UUID.fromString(r.getStringOr("id", "")), r.getStringOr("name", ""));
            } catch (IllegalArgumentException ignored) {
            }
        }
        g.profile = t.read("profile", net.minecraft.world.item.component.ResolvableProfile.CODEC).orElse(null);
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
                out.add(UUID.fromString(l.getStringOr(i, "")));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }
}
