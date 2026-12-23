package com.alexgodly.graves;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.IInventory;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

/**
 * Accessory mods: Curios, Trinkets and Accessories. Read through reflection so none of them is needed.
 * Slot keys: "curios:ring:1", "curios:ring:1:c" (cosmetic), "trinkets:chest/back:0", "accessories:necklace:0", "accessories:necklace:0:c".
 */
public final class Compat {
    private Compat() {}

    public static void collect(ServerPlayerEntity p, GraveRecord g) {
        try { trinkets(p, g, null, null); } catch (Throwable t) { warn("Trinkets", t); }
        try { curios(p, g, null, null); } catch (Throwable t) { warn("Curios", t); }
        try { accessories(p, g, null, null); } catch (Throwable t) { warn("Accessories", t); }
    }

    /** Put a stack back into the accessory slot it came from. False when the slot is gone or taken. */
    public static boolean restore(ServerPlayerEntity p, String slot, ItemStack s) {
        try {
            if (slot.startsWith("trinkets:")) return trinkets(p, null, slot, s);
            if (slot.startsWith("curios:")) return curios(p, null, slot, s);
            if (slot.startsWith("accessories:")) return accessories(p, null, slot, s);
        } catch (Throwable t) {
            warn("restore " + slot, t);
        }
        return false;
    }

    private static boolean warned;
    private static void warn(String what, Throwable t) {
        if (!warned) {
            warned = true;
            Graves.LOG.warn("Alex's Graves: could not use {} support ({})", what, t.toString());
        }
    }

    private static Class<?> cls(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    private static Object call(Object o, String name, Object... args) throws Exception {
        for (Method m : o.getClass().getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                return m.invoke(o, args);
            }
        }
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                    m.setAccessible(true);
                    return m.invoke(o, args);
                }
            }
        }
        throw new NoSuchMethodException(name);
    }

    /** Take every item out of a container into the grave, or put one stack back (when target != null). */
    private static boolean container(IInventory c, String prefix, GraveRecord g, String target, ItemStack s) {
        if (c == null) return false;
        if (target != null) {
            int i = Integer.parseInt(target.substring(target.lastIndexOf(':') + 1));
            if (i < c.getContainerSize() && c.getItem(i).isEmpty()) {
                c.setItem(i, s);
                c.setChanged();
                return true;
            }
            return false;
        }
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack st = c.getItem(i);
            if (st.isEmpty()) continue;
            g.items.add(new GraveRecord.Entry(prefix + ":" + i, st.copy()));
            c.setItem(i, ItemStack.EMPTY);
        }
        c.setChanged();
        return false;
    }

    // ---------------------------------------------------------------- Trinkets (Fabric)
    @SuppressWarnings("unchecked")
    private static boolean trinkets(ServerPlayerEntity p, GraveRecord g, String target, ItemStack s) throws Exception {
        Class<?> api = cls("dev.emi.trinkets.api.TrinketsApi");
        if (api == null) return false;
        Optional<?> comp = (Optional<?>) api.getMethod("getTrinketComponent", LivingEntity.class).invoke(null, p);
        if (comp.isEmpty()) return false;
        Map<String, Map<String, Object>> inv = (Map<String, Map<String, Object>>) call(comp.get(), "getInventory");
        for (Map.Entry<String, Map<String, Object>> group : inv.entrySet()) {
            for (Map.Entry<String, Object> slot : group.getValue().entrySet()) {
                String prefix = "trinkets:" + group.getKey() + "/" + slot.getKey();
                if (target != null && !target.startsWith(prefix + ":")) continue;
                if (container((IInventory) slot.getValue(), prefix, g, target, s)) return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Curios (NeoForge / Forge)
    @SuppressWarnings("unchecked")
    private static boolean curios(ServerPlayerEntity p, GraveRecord g, String target, ItemStack s) throws Exception {
        Class<?> api = cls("top.theillusivec4.curios.api.CuriosApi");
        if (api == null) return false;
        Optional<?> h = (Optional<?>) api.getMethod("getCuriosInventory", LivingEntity.class).invoke(null, p);
        if (h.isEmpty()) return false;
        Map<String, Object> curios = (Map<String, Object>) call(h.get(), "getCurios");
        for (Map.Entry<String, Object> e : curios.entrySet()) {
            for (boolean cosmetic : new boolean[] {false, true}) {
                String prefix = "curios:" + e.getKey();
                Object stacks = call(e.getValue(), cosmetic ? "getCosmeticStacks" : "getStacks");
                int n = (Integer) call(stacks, "getSlots");
                for (int i = 0; i < n; i++) {
                    String key = prefix + ":" + i + (cosmetic ? ":c" : "");
                    if (target != null) {
                        if (!target.equals(key)) continue;
                        ItemStack cur = (ItemStack) call(stacks, "getStackInSlot", i);
                        if (!cur.isEmpty()) return false;
                        call(stacks, "setStackInSlot", i, s);
                        return true;
                    }
                    ItemStack cur = (ItemStack) call(stacks, "getStackInSlot", i);
                    if (cur.isEmpty()) continue;
                    g.items.add(new GraveRecord.Entry(key, cur.copy()));
                    call(stacks, "setStackInSlot", i, ItemStack.EMPTY);
                }
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Accessories (all loaders)
    @SuppressWarnings("unchecked")
    private static boolean accessories(ServerPlayerEntity p, GraveRecord g, String target, ItemStack s) throws Exception {
        Class<?> capCls = cls("io.wispforest.accessories.api.AccessoriesCapability");
        if (capCls == null) return false;
        Object cap = capCls.getMethod("get", LivingEntity.class).invoke(null, p);
        if (cap instanceof Optional<?> o) cap = o.orElse(null);
        if (cap == null) return false;
        Map<String, Object> containers = (Map<String, Object>) call(cap, "getContainers");
        for (Map.Entry<String, Object> e : containers.entrySet()) {
            IInventory main = (IInventory) call(e.getValue(), "getAccessories");
            IInventory cos = (IInventory) call(e.getValue(), "getCosmeticAccessories");
            String prefix = "accessories:" + e.getKey();
            if (target != null) {
                boolean cosmetic = target.endsWith(":c");
                String t2 = cosmetic ? target.substring(0, target.length() - 2) : target;
                if (!t2.startsWith(prefix + ":")) continue;
                return container(cosmetic ? cos : main, prefix, null, t2, s);
            }
            int before = g.items.size();
            container(main, prefix, g, null, null);
            int mid = g.items.size();
            container(cos, prefix, g, null, null);
            for (int i = mid; i < g.items.size(); i++) {
                GraveRecord.Entry en = g.items.get(i);
                g.items.set(i, new GraveRecord.Entry(en.slot() + ":c", en.stack()));
            }
        }
        return false;
    }
}
