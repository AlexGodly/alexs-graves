package com.alexgodly.graves;

import java.nio.file.Path;
import java.util.function.Supplier;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared entry point. Each loader fills in the registered objects and the config folder. */
public final class Graves {
    public static final String MODID = "alexs_graves";
    public static final Logger LOG = LoggerFactory.getLogger("Alex's Graves");

    public static Supplier<Block> GRAVE_BLOCK;
    /** The body that marks a death when graves are set to corpses (alone or next to the grave). */
    public static Supplier<Block> CORPSE_GRAVE_BLOCK;
    public static Supplier<BlockEntityType<GraveBlockEntity>> GRAVE_BE;
    public static Supplier<Item> SEALED_GRAVE;
    /** One decoration block and item per grave style, in style order. */
    public static final java.util.List<Supplier<Block>> STYLE_BLOCKS = new java.util.ArrayList<>();
    public static final java.util.List<Supplier<Item>> STYLE_ITEMS = new java.util.ArrayList<>();
    /** Creative tool that places a random grave style. */
    public static Supplier<Item> RANDOM_GRAVE;
    public static final java.util.List<Supplier<Block>> CORPSE_BLOCKS = new java.util.ArrayList<>();
    public static final java.util.List<Supplier<Item>> CORPSE_ITEMS = new java.util.ArrayList<>();
    public static Supplier<Item> RANDOM_CORPSE;
    /** Player skin corpses, one per pose (SkinCorpseBlock.POSES). */
    public static final java.util.List<Supplier<Block>> SKIN_CORPSE_BLOCKS = new java.util.ArrayList<>();
    public static final java.util.List<Supplier<Item>> SKIN_CORPSE_ITEMS = new java.util.ArrayList<>();
    /** The same poses showing Alex instead of Steve when no player skin is set. */
    public static final java.util.List<Supplier<Block>> ALEX_CORPSE_BLOCKS = new java.util.ArrayList<>();
    public static final java.util.List<Supplier<Block>> MOB_CORPSE_BLOCKS = new java.util.ArrayList<>();
    public static final java.util.List<Supplier<Item>> MOB_CORPSE_ITEMS = new java.util.ArrayList<>();
    public static final java.util.List<Supplier<Item>> ALEX_CORPSE_ITEMS = new java.util.ArrayList<>();
    public static Supplier<BlockEntityType<SkinCorpseBlockEntity>> SKIN_CORPSE_BE;
    public static Supplier<net.minecraft.world.inventory.MenuType<BigCoffinMenu>> BIG_COFFIN_MENU;
    public static final java.util.List<Supplier<Block>> COFFIN_BLOCKS = new java.util.ArrayList<>();
    public static final java.util.List<Supplier<Item>> COFFIN_ITEMS = new java.util.ArrayList<>();
    public static final java.util.List<Supplier<Block>> DECOR_BLOCKS = new java.util.ArrayList<>();
    public static final java.util.List<Supplier<Item>> DECOR_ITEMS = new java.util.ArrayList<>();
    public static Supplier<Item> RANDOM_DECOR;
    public static Supplier<net.minecraft.world.level.block.entity.BlockEntityType<TombstoneBlockEntity>> TOMBSTONE_BE;
    /** Opens the text editor for a placed grave style. Set by the client; does nothing on a server. */
    public static java.util.function.Consumer<net.minecraft.core.BlockPos> openTombstoneEditor = pos -> {};
    public static Supplier<BlockEntityType<CoffinBlockEntity>> COFFIN_BE;
    public static Supplier<Item> RANDOM_COFFIN;
    public static Supplier<net.minecraft.world.item.crafting.RecipeSerializer<MaterialCoffinRecipe>> MATERIAL_COFFIN_RECIPE;

    public static net.minecraft.world.item.crafting.RecipeSerializer<MaterialCoffinRecipe> newMaterialCoffinSerializer() {
        return new net.minecraft.world.item.crafting.RecipeSerializer<>(com.mojang.serialization.MapCodec.unit(MaterialCoffinRecipe.INSTANCE), net.minecraft.network.codec.StreamCodec.unit(MaterialCoffinRecipe.INSTANCE));
    }

    public static Item newRandomCoffin(Item.Properties props) {
        return new RandomPlacerItem(props, "coffin", "Random Coffin", () -> COFFIN_BLOCKS, CoffinStyles.THEME, CoffinStyles.GORE);
    }

    public static Item newRandomDecor(Item.Properties props) {
        return new RandomPlacerItem(props, "decor", "Random Decoration", () -> DECOR_BLOCKS, DecorStyles.THEME, DecorStyles.GORE);
    }

    public static Item newRandomCorpse(Item.Properties props) {
        return new RandomPlacerItem(props, "corpse", "Random Corpse", () -> CORPSE_BLOCKS, CorpseStyles.THEME, CorpseStyles.GORE);
    }

    public static Item newRandomGrave(Item.Properties props) {
        return new RandomPlacerItem(props, "grave", "Random Grave", () -> STYLE_BLOCKS, GraveStyles.THEME, GraveStyles.GORE);
    }

    public static Path configDir;

    private Graves() {}

    public static void init(Path configFolder) {
        configDir = configFolder;
        GravesConfig.load();
    }
}
