package com.alexgodly.graves;

import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.EmptyBlockReader;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;

/** Coffins made of any wood or stone block, vanilla or modded. They draw themselves with that block's textures. */
public final class MaterialCoffins {
    private static final ResourceLocation ORES = new ResourceLocation("c", "ores");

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
            if (rl != null && net.minecraft.util.registry.Registry.BLOCK.containsKey(rl)) {
                Block b = net.minecraft.util.registry.Registry.BLOCK.get(rl);
                if (b != Blocks.AIR) return b;
            }
        }
        return defaultBlock(coffin);
    }

    /** True for wood and stone: full, solid, plain blocks you mine with an axe or a pickaxe. */
    public static boolean valid(Block b) {
        if (b == null || b == Blocks.AIR || b instanceof ITileEntityProvider) return false;
        GravesConfig c = GravesConfig.get();
        if (!c.materialCoffins) return false;
        ResourceLocation id = net.minecraft.util.registry.Registry.BLOCK.getKey(b);
        if (id.getNamespace().equals(Graves.MODID) || c.materialCoffinBlacklist.contains(id.toString())) return false;
        BlockState s = b.defaultBlockState();
        if (s.getRenderShape() != BlockRenderType.MODEL || !s.canOcclude() || java.util.Optional.ofNullable(net.minecraft.tags.BlockTags.getAllTags().getTag(ORES)).map(s::is).orElse(false)) return false;
        if (!s.isCollisionShapeFullBlock(EmptyBlockReader.INSTANCE, BlockPos.ZERO)) return false;
        return (s.getMaterial() == net.minecraft.block.material.Material.WOOD || s.getMaterial() == net.minecraft.block.material.Material.STONE || s.getMaterial() == net.minecraft.block.material.Material.METAL);
    }

    public static boolean isStone(Block b) {
        return (b.defaultBlockState().getMaterial() == net.minecraft.block.material.Material.STONE || b.defaultBlockState().getMaterial() == net.minecraft.block.material.Material.METAL) && !(b.defaultBlockState().getMaterial() == net.minecraft.block.material.Material.WOOD);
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
        CompoundNBT t = s.getTag();
        if (t == null) return "";
        if (t.contains("BlockEntityTag")) return t.getCompound("BlockEntityTag").getString("material");
        return t.getString("material");
    }

    public static ItemStack make(int coffin, Block material) {
        ItemStack out = new ItemStack(Graves.COFFIN_ITEMS.get(coffin).get());
        CompoundNBT t = new CompoundNBT();
        t.putString("material", net.minecraft.util.registry.Registry.BLOCK.getKey(material).toString());
        out.getOrCreateTag().put("BlockEntityTag", t);
        return out;
    }

    /** "Spruce Planks Coffin", "Deepslate Bricks Sarcophagus", ... or null when no material is set. */
    public static ITextComponent name(int coffin, String material) {
        if (material == null || material.isEmpty()) return null;
        return new net.minecraft.util.text.TranslationTextComponent("block." + Graves.MODID + "." + CoffinStyles.KEYS[coffin] + ".of", block(material, coffin).getName());
    }
}
