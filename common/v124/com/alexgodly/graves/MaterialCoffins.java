package com.alexgodly.graves;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** Coffins made of any wood or stone block, vanilla or modded. They draw themselves with that block's textures. */
public final class MaterialCoffins {
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "ores"));

    private MaterialCoffins() {}

    public static boolean isMaterial(int coffin) {
        return coffin >= 0 && coffin < CoffinStyles.COUNT && CoffinStyles.MATERIAL[coffin] > 0;
    }

    /** Index of an any-material coffin by key, or -1. */
    public static int index(String key) {
        for (int i = 0; i < CoffinStyles.COUNT; i++) if (CoffinStyles.KEYS[i].equals(key)) return i;
        return -1;
    }

    public static Block defaultBlock(int coffin) {
        return CoffinStyles.MATERIAL[coffin] == 2 ? Blocks.STONE : Blocks.OAK_PLANKS;
    }

    /** The block a coffin is made of (its default when unknown or missing, for example a mod that was removed). */
    public static Block block(String material, int coffin) {
        if (material != null && !material.isEmpty()) {
            ResourceLocation rl = ResourceLocation.tryParse(material);
            if (rl != null && BuiltInRegistries.BLOCK.containsKey(rl)) {
                Block b = BuiltInRegistries.BLOCK.getValue(rl);
                if (b != Blocks.AIR) return b;
            }
        }
        return defaultBlock(coffin);
    }

    /** True for wood and stone: full, solid, plain blocks you mine with an axe or a pickaxe. */
    public static boolean valid(Block b) {
        if (b == null || b == Blocks.AIR || b instanceof EntityBlock) return false;
        GravesConfig c = GravesConfig.get();
        if (!c.materialCoffins) return false;
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b);
        if (id.getNamespace().equals(Graves.MODID) || c.materialCoffinBlacklist.contains(id.toString())) return false;
        BlockState s = b.defaultBlockState();
        if (s.getRenderShape() != RenderShape.MODEL || !s.canOcclude() || s.is(ORES)) return false;
        if (!s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) return false;
        return s.is(BlockTags.MINEABLE_WITH_AXE) || s.is(BlockTags.MINEABLE_WITH_PICKAXE);
    }

    public static boolean isStone(Block b) {
        return b.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE) && !b.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE);
    }

    public static boolean valid(ItemStack s) {
        return s.getItem() instanceof BlockItem bi && valid(bi.getBlock());
    }

    /** Which coffin 8 of a material around this middle item make, or -1. */
    public static int shapeFor(Item core, Block material) {
        String want;
        if (core == Items.CHEST) want = isStone(material) ? "material_sarcophagus" : "material_coffin";
        else if (core == Items.TRAPPED_CHEST) want = "material_casket";
        else if (core == Items.BARREL) want = "material_small_coffin";
        else if (core == Items.LADDER) want = "material_standing_coffin";
        else return -1;
        return index(want);
    }

    public static String materialOf(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        if (d == null) return "";
        CompoundTag t = d.copyTag();
        return Nbt.stringOr(t, "material", "");
    }

    public static ItemStack make(int coffin, Block material) {
        ItemStack out = new ItemStack(Graves.COFFIN_ITEMS.get(coffin).get());
        CompoundTag t = new CompoundTag();
        t.putString("material", BuiltInRegistries.BLOCK.getKey(material).toString());
        out.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return out;
    }

    /** "Spruce Planks Coffin", "Deepslate Bricks Sarcophagus", ... or null when no material is set. */
    public static Component name(int coffin, String material) {
        if (material == null || material.isEmpty()) return null;
        return Component.translatable("block." + Graves.MODID + "." + CoffinStyles.KEYS[coffin] + ".of", block(material, coffin).getName());
    }
}
