package com.alexgodly.graves;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * 8 of the same wood or stone block around a middle item:
 * chest = coffin (sarcophagus for stone), trapped chest = casket, barrel = small coffin, ladder = standing coffin.
 */
public class MaterialCoffinRecipe extends CustomRecipe {
    public static final MaterialCoffinRecipe INSTANCE = new MaterialCoffinRecipe();

    public MaterialCoffinRecipe() {
        super(CraftingBookCategory.MISC);
    }

    private static int find(CraftingInput in) {
        if (in.width() != 3 || in.height() != 3) return -1;
        ItemStack ring = in.getItem(0);
        if (!MaterialCoffins.valid(ring)) return -1;
        for (int i = 0; i < 9; i++) {
            if (i == 4) continue;
            if (!ItemStack.isSameItemSameComponents(in.getItem(i), ring)) return -1;
        }
        Block b = ((BlockItem) ring.getItem()).getBlock();
        return MaterialCoffins.shapeFor(in.getItem(4).getItem(), b);
    }

    @Override
    public boolean matches(CraftingInput in, Level level) {
        return find(in) >= 0;
    }

    @Override
    public ItemStack assemble(CraftingInput in, net.minecraft.core.HolderLookup.Provider reg) {
        int c = find(in);
        if (c < 0) return ItemStack.EMPTY;
        return MaterialCoffins.make(c, ((BlockItem) in.getItem(0).getItem()).getBlock());
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return Graves.MATERIAL_COFFIN_RECIPE.get();
    }
}
