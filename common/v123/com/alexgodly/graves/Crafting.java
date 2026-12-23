package com.alexgodly.graves;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.CraftingInput;

/** The mod's recipes as the Recipes tab shows them, and crafting straight from the player's inventory. */
public final class Crafting {
    public static final ResourceLocation RANDOM_GRAVE = ResourceLocation.fromNamespaceAndPath(Graves.MODID, "random_grave");
    public static final ResourceLocation RANDOM_CORPSE = ResourceLocation.fromNamespaceAndPath(Graves.MODID, "random_corpse");

    private static Entry randomCorpse() {
        Ingredient b = Ingredient.of(Items.BONE), f = Ingredient.of(Items.ROTTEN_FLESH), e = Ingredient.of(Items.ENDER_PEARL);
        return new Entry(RANDOM_CORPSE, List.of(b, f, b, f, e, f, b, f, b), new ItemStack(Graves.RANDOM_CORPSE.get()));
    }

    /** One recipe: a 3x3 grid (null for empty slots) and what it makes. */
    public record Entry(ResourceLocation id, List<Ingredient> grid, ItemStack result) {}

    /** The items an ingredient accepts, for showing it. */
    public static ItemStack[] options(Ingredient ing) {
        return ing == null ? new ItemStack[0] : ing.items().stream().map(h -> new ItemStack(h.value())).toArray(ItemStack[]::new);
    }

    /** Recipes as the client last received them from the server (26.x clients don't get recipes themselves). */
    public static List<Entry> clientList = new ArrayList<>();

    private Crafting() {}

    /** The Random Grave recipe only exists when random placers are allowed in survival. */
    private static Entry randomGrave() {
        Ingredient b = Ingredient.of(Items.BONE), s = Ingredient.of(Items.STONE), e = Ingredient.of(Items.ENDER_PEARL);
        return new Entry(RANDOM_GRAVE, List.of(b, s, b, s, e, s, b, s, b), new ItemStack(Graves.RANDOM_GRAVE.get()));
    }

    public static List<Entry> all(RecipeManager rm, HolderLookup.Provider reg) {
        List<Entry> out = new ArrayList<>();
        for (RecipeHolder<?> h : rm.getRecipes()) {
            if (!h.id().location().getNamespace().equals(Graves.MODID)) continue;
            Entry e = toEntry(h, reg);
            if (e != null && visible(e.result())) out.add(e);
        }
        if (GravesConfig.get().materialCoffins) {
            for (int i = 0; i < CoffinStyles.COUNT; i++) {
                if (!MaterialCoffins.isMaterial(i)) continue;
                Ingredient ring = CoffinStyles.MATERIAL[i] == 2
                        ? Ingredient.of(Items.STONE, Items.STONE_BRICKS, Items.DEEPSLATE_BRICKS, Items.POLISHED_BLACKSTONE_BRICKS, Items.SANDSTONE,
                                Items.QUARTZ_BLOCK, Items.MUD_BRICKS, Items.END_STONE_BRICKS, Items.PURPUR_BLOCK, Items.TUFF_BRICKS)
                        : Ingredient.of(reg.lookupOrThrow(net.minecraft.core.registries.Registries.ITEM).getOrThrow(net.minecraft.tags.ItemTags.PLANKS));
                Ingredient core = Ingredient.of(BuiltInRegistries.ITEM.getValue(ResourceLocation.withDefaultNamespace(CoffinStyles.CORE[i])));
                out.add(new Entry(ResourceLocation.fromNamespaceAndPath(Graves.MODID, "material/" + CoffinStyles.KEYS[i]),
                        List.of(ring, ring, ring, ring, core, ring, ring, ring, ring), new ItemStack(Graves.COFFIN_ITEMS.get(i).get())));
            }
        }
        out.sort((a, b) -> Integer.compare(order(a.result()), order(b.result())));
        if (GravesConfig.get().randomPlacersInSurvival) {
            out.add(0, randomCorpse());
            out.add(0, randomGrave());
        }
        return out;
    }

    private static int order(ItemStack s) {
        if (s.getItem() instanceof Themed t) return (t.category().equals(Themed.GRAVE) ? 0 : t.category().equals(Themed.CORPSE) ? 10000
                : t.category().equals(Themed.COFFIN) ? 20000 : 30000) + t.index();
        return 100000;
    }

    /** Hide styles that are switched off (gore level, turned-off list). */
    public static boolean visible(ItemStack s) {
        return !(s.getItem() instanceof Themed t) || t.allowed();
    }

    private static Entry toEntry(RecipeHolder<?> h, HolderLookup.Provider reg) {
        List<Ingredient> grid = new ArrayList<>();
        for (int i = 0; i < 9; i++) grid.add(null);
        ResourceLocation id = h.id().location();
        if (h.value() instanceof net.minecraft.world.item.crafting.ShapelessRecipe sl) {
            List<Ingredient> ing = sl.placementInfo().ingredients();
            for (int i = 0; i < Math.min(9, ing.size()); i++) grid.set(i, ing.get(i));
            return new Entry(id, grid, sl.assemble(CraftingInput.EMPTY, net.minecraft.core.RegistryAccess.EMPTY).copy());
        }
        if (!(h.value() instanceof ShapedRecipe r)) return null;
        List<java.util.Optional<Ingredient>> ing = r.getIngredients();
        for (int y = 0; y < r.getHeight(); y++) {
            for (int x = 0; x < r.getWidth(); x++) {
                grid.set(y * 3 + x, ing.get(y * r.getWidth() + x).orElse(null));
            }
        }
        return new Entry(id, grid, r.assemble(CraftingInput.EMPTY, net.minecraft.core.RegistryAccess.EMPTY).copy());
    }

    public static Entry find(RecipeManager rm, HolderLookup.Provider reg, ResourceLocation id) {
        if (id.equals(RANDOM_GRAVE)) return GravesConfig.get().randomPlacersInSurvival ? randomGrave() : null;
        if (id.equals(RANDOM_CORPSE)) return GravesConfig.get().randomPlacersInSurvival ? randomCorpse() : null;
        for (Entry e : all(rm, reg)) if (e.id().equals(id)) return e;
        return null;
    }

    /**
     * Any-material coffins: picks the first wood or stone block the player has 8 of and makes the recipe exact
     * (8 of that block, result made of it). With no such block the ring can't be filled.
     */
    public static Entry specialize(Entry e, Inventory inv) {
        if (!e.id().getPath().startsWith("material/") || !MaterialCoffins.materialOf(e.result()).isEmpty()) return e;
        int c = MaterialCoffins.index(e.id().getPath().substring("material/".length()));
        ItemStack[] core = options(e.grid().get(4));
        ItemStack coreStack = core.length > 0 ? core[0] : ItemStack.EMPTY;
        java.util.Map<net.minecraft.world.item.Item, Integer> counts = new java.util.LinkedHashMap<>();
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && MaterialCoffins.valid(s)) counts.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        for (var en : counts.entrySet()) {
            net.minecraft.world.level.block.Block b = ((net.minecraft.world.item.BlockItem) en.getKey()).getBlock();
            if (en.getValue() >= 8 && MaterialCoffins.shapeFor(coreStack.getItem(), b) == c) {
                Ingredient ring = Ingredient.of(en.getKey());
                return new Entry(e.id(), List.of(ring, ring, ring, ring, e.grid().get(4), ring, ring, ring, ring), MaterialCoffins.make(c, b));
            }
        }
        Ingredient none = Ingredient.of(Items.BARRIER);
        return new Entry(e.id(), List.of(none, none, none, none, e.grid().get(4), none, none, none, none), e.result());
    }

    /** How many times this recipe can be made from the inventory's main slots (max 64). */
    public static int canMake(Entry e, Inventory inv) {
        e = specialize(e, inv);
        List<ItemStack> pool = new ArrayList<>();
        for (int i = 0; i < 36; i++) pool.add(inv.getItem(i).copy());
        int n = 0;
        while (n < 64 && take(e, pool)) n++;
        return n;
    }

    /** Which grid slots the inventory has an item for (for green / red ingredient boxes). */
    public static boolean[] have(Entry e, Inventory inv) {
        e = specialize(e, inv);
        List<ItemStack> pool = new ArrayList<>();
        for (int i = 0; i < 36; i++) pool.add(inv.getItem(i).copy());
        boolean[] out = new boolean[9];
        for (int k = 0; k < 9; k++) {
            Ingredient ing = e.grid().get(k);
            if (ing == null) {
                out[k] = true;
                continue;
            }
            for (ItemStack s : pool) {
                if (!s.isEmpty() && ing.test(s)) {
                    s.shrink(1);
                    out[k] = true;
                    break;
                }
            }
        }
        return out;
    }

    private static boolean take(Entry e, List<ItemStack> pool) {
        List<ItemStack> copy = new ArrayList<>();
        for (ItemStack s : pool) copy.add(s.copy());
        for (Ingredient ing : e.grid()) {
            if (ing == null) continue;
            boolean found = false;
            for (ItemStack s : copy) {
                if (!s.isEmpty() && ing.test(s)) {
                    s.shrink(1);
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        for (int i = 0; i < pool.size(); i++) pool.set(i, copy.get(i));
        return true;
    }

    /** Server side: take the ingredients from the real inventory once. */
    public static boolean craftOnce(Entry e, Inventory inv) {
        e = specialize(e, inv);
        List<ItemStack> pool = new ArrayList<>();
        for (int i = 0; i < 36; i++) pool.add(inv.getItem(i).copy());
        if (!take(e, pool)) return false;
        for (int i = 0; i < 36; i++) inv.setItem(i, pool.get(i));
        return true;
    }
}
