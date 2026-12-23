package com.alexgodly.graves;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * 8 of the same wood or stone block around a middle item:
 * chest = coffin (sarcophagus for stone), trapped chest = casket, barrel = small coffin, ladder = standing coffin.
 */
public class MaterialCoffinRecipe extends CustomRecipe {
    public MaterialCoffinRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static int find(CraftingContainer in) {
        if (in.getWidth() != 3 || in.getHeight() != 3) return -1;
        ItemStack ring = in.getItem(0);
        if (!MaterialCoffins.valid(ring)) return -1;
        for (int i = 0; i < 9; i++) {
            if (i == 4) continue;
            if (!ItemStack.isSameItemSameTags(in.getItem(i), ring)) return -1;
        }
        Block b = ((BlockItem) ring.getItem()).getBlock();
        return MaterialCoffins.shapeFor(in.getItem(4).getItem(), b);
    }

    @Override
    public boolean matches(CraftingContainer in, Level level) {
        return find(in) >= 0;
    }

    @Override
    public ItemStack assemble(CraftingContainer in, RegistryAccess reg) {
        int c = find(in);
        if (c < 0) return ItemStack.EMPTY;
        return MaterialCoffins.make(c, ((BlockItem) in.getItem(0).getItem()).getBlock());
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w >= 3 && h >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Graves.MATERIAL_COFFIN_RECIPE.get();
    }
}
