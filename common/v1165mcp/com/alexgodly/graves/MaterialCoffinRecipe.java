package com.alexgodly.graves;

import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.util.registry.DynamicRegistries;
import net.minecraft.util.ResourceLocation;
import net.minecraft.item.crafting.SpecialRecipe;
import net.minecraft.item.crafting.IRecipeSerializer;
import net.minecraft.world.World;
import net.minecraft.block.Block;

/**
 * 8 of the same wood or stone block around a middle item:
 * chest = coffin (sarcophagus for stone), trapped chest = casket, barrel = small coffin, ladder = standing coffin.
 */
public class MaterialCoffinRecipe extends SpecialRecipe {
    public MaterialCoffinRecipe(ResourceLocation id) {
        super(id);
    }

    private static int find(CraftingInventory in) {
        if (in.getWidth() != 3 || in.getHeight() != 3) return -1;
        ItemStack ring = in.getItem(0);
        if (!MaterialCoffins.valid(ring)) return -1;
        for (int i = 0; i < 9; i++) {
            if (i == 4) continue;
            if (!(ItemStack.isSame(in.getItem(i), ring) && ItemStack.tagMatches(in.getItem(i), ring))) return -1;
        }
        Block b = ((BlockItem) ring.getItem()).getBlock();
        return MaterialCoffins.shapeFor(in.getItem(4).getItem(), b);
    }

    @Override
    public boolean matches(CraftingInventory in, World level) {
        return find(in) >= 0;
    }

    @Override
    public ItemStack assemble(CraftingInventory in) {
        int c = find(in);
        if (c < 0) return ItemStack.EMPTY;
        return MaterialCoffins.make(c, ((BlockItem) in.getItem(0).getItem()).getBlock());
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w >= 3 && h >= 3;
    }

    @Override
    public IRecipeSerializer<?> getSerializer() {
        return Graves.MATERIAL_COFFIN_RECIPE.get();
    }
}
