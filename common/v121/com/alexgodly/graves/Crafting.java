package com.alexgodly.graves;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.NonNullList;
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

/** The mod's recipes as the Recipes tab shows them, and crafting straight from the player's inventory. */
public final class Crafting {
    public static final ResourceLocation RANDOM_GRAVE = ResourceLocation.fromNamespaceAndPath(Graves.MODID, "random_grave");
    public static final ResourceLocation RANDOM_CORPSE = ResourceLocation.fromNamespaceAndPath(Graves.MODID, "random_corpse");

    private static Entry randomCorpse() {
        Ingredient b = Ingredient.of(Items.BONE), f = Ingredient.of(Items.ROTTEN_FLESH), e = Ingredient.of(Items.ENDER_PEARL);
        return new Entry(RANDOM_CORPSE, List.of(b, f, b, f, e, f, b, f, b), new ItemStack(Graves.RANDOM_CORPSE.get()));
    }

    /** One recipe: a 3x3 grid (empty ingredients for empty slots) and what it makes. */
    public record Entry(ResourceLocation id, List<Ingredient> grid, ItemStack result) {}

    private Crafting() {}

    /** The Random Grave recipe only exists when random placers are allowed in survival. */
    private static Entry randomGrave() {
        Ingredient b = Ingredient.of(Items.BONE), s = Ingredient.of(Items.STONE), e = Ingredient.of(Items.ENDER_PEARL);
        return new Entry(RANDOM_GRAVE, List.of(b, s, b, s, e, s, b, s, b), new ItemStack(Graves.RANDOM_GRAVE.get()));
    }

    public static List<Entry> all(RecipeManager rm, HolderLookup.Provider reg) {
        List<Entry> out = new ArrayList<>();
        for (RecipeHolder<CraftingRecipe> h : rm.getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!h.id().getNamespace().equals(Graves.MODID)) continue;
            Entry e = toEntry(h, reg);
            if (e != null && visible(e.result())) out.add(e);
        }
        out.sort((a, b) -> Integer.compare(order(a.result()), order(b.result())));
        if (GravesConfig.get().randomPlacersInSurvival) {
            out.add(0, randomCorpse());
            out.add(0, randomGrave());
        }
        return out;
    }

    private static int order(ItemStack s) {
        if (s.getItem() instanceof Themed t) return (t.category().equals(Themed.GRAVE) ? 0 : t.category().equals(Themed.CORPSE) ? 10000 : 20000) + t.index();
        return 100000;
    }

    /** Hide styles that are switched off (gore level, turned-off list). */
    public static boolean visible(ItemStack s) {
        return !(s.getItem() instanceof Themed t) || t.allowed();
    }

    private static Entry toEntry(RecipeHolder<CraftingRecipe> h, HolderLookup.Provider reg) {
        if (!(h.value() instanceof ShapedRecipe r)) return null;
        List<Ingredient> grid = new ArrayList<>();
        for (int i = 0; i < 9; i++) grid.add(Ingredient.EMPTY);
        NonNullList<Ingredient> ing = r.getIngredients();
        for (int y = 0; y < r.getHeight(); y++) {
            for (int x = 0; x < r.getWidth(); x++) {
                grid.set(y * 3 + x, ing.get(y * r.getWidth() + x));
            }
        }
        return new Entry(h.id(), grid, r.getResultItem(reg).copy());
    }

    public static Entry find(RecipeManager rm, HolderLookup.Provider reg, ResourceLocation id) {
        if (id.equals(RANDOM_GRAVE)) return GravesConfig.get().randomPlacersInSurvival ? randomGrave() : null;
        if (id.equals(RANDOM_CORPSE)) return GravesConfig.get().randomPlacersInSurvival ? randomCorpse() : null;
        for (Entry e : all(rm, reg)) if (e.id().equals(id)) return e;
        return null;
    }

    /** How many times this recipe can be made from the inventory's main slots (max 64). */
    public static int canMake(Entry e, Inventory inv) {
        List<ItemStack> pool = new ArrayList<>();
        for (int i = 0; i < 36; i++) pool.add(inv.items.get(i).copy());
        int n = 0;
        while (n < 64 && take(e, pool)) n++;
        return n;
    }

    /** Which grid slots the inventory has an item for (for green / red ingredient boxes). */
    public static boolean[] have(Entry e, Inventory inv) {
        List<ItemStack> pool = new ArrayList<>();
        for (int i = 0; i < 36; i++) pool.add(inv.items.get(i).copy());
        boolean[] out = new boolean[9];
        for (int k = 0; k < 9; k++) {
            Ingredient ing = e.grid().get(k);
            if (ing.isEmpty()) {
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
            if (ing.isEmpty()) continue;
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
        List<ItemStack> pool = new ArrayList<>();
        for (int i = 0; i < 36; i++) pool.add(inv.items.get(i).copy());
        if (!take(e, pool)) return false;
        for (int i = 0; i < 36; i++) inv.items.set(i, pool.get(i));
        return true;
    }
}
