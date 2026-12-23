package com.alexgodly.graves;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/** Everything the mod registers, split by registry so each loader can feed it in at the right time. */
public final class Content {
    /** Puts one object into a registry. */
    public interface Reg {
        <T> T add(Registry<? super T> registry, String path, T value);
    }

    private static final List<Block> SKIN = new ArrayList<>();
    private static final List<Block> COFFINS = new ArrayList<>();

    private Content() {}

    public static void blocks(Reg r) {
        Block grave = r.add(BuiltInRegistries.BLOCK, "grave", new GraveBlock(bp("grave")
                .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
                .pushReaction(PushReaction.BLOCK).sound(SoundType.STONE)
                .lightLevel(s -> GraveStyles.LIGHT[s.getValue(GraveBlock.STYLE)])));
        Graves.GRAVE_BLOCK = () -> grave;
        Block corpseGrave = r.add(BuiltInRegistries.BLOCK, "corpse_grave", new CorpseGraveBlock(bp("corpse_grave")
                .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
                .pushReaction(PushReaction.BLOCK).sound(SoundType.STONE)));
        Graves.CORPSE_GRAVE_BLOCK = () -> corpseGrave;
        for (int i = 0; i < GraveStyles.COUNT; i++) {
            final int light = GraveStyles.LIGHT[i];
            StyleBlock b = r.add(BuiltInRegistries.BLOCK, GraveStyles.KEYS[i], new StyleBlock(bp(GraveStyles.KEYS[i])
                    .mapColor(MapColor.STONE).strength(1.5F, 6.0F).noOcclusion().sound(SoundType.STONE).lightLevel(s -> light), i));
            Graves.STYLE_BLOCKS.add(() -> b);
        }
        for (int i = 0; i < CorpseStyles.COUNT; i++) {
            final int light = CorpseStyles.LIGHT[i];
            CorpseBlock b = r.add(BuiltInRegistries.BLOCK, CorpseStyles.KEYS[i], new CorpseBlock(bp(CorpseStyles.KEYS[i])
                    .mapColor(MapColor.WOOL).strength(1.0F, 3.0F).noOcclusion().sound(SoundType.WOOL).lightLevel(s -> light), i));
            Graves.CORPSE_BLOCKS.add(() -> b);
        }
        for (int i = 0; i < SkinCorpseBlock.POSES.length; i++) {
            String key = "skin_corpse_" + SkinCorpseBlock.POSES[i];
            SkinCorpseBlock sb = r.add(BuiltInRegistries.BLOCK, key, new SkinCorpseBlock(bp(key)
                    .mapColor(MapColor.WOOL).strength(1.0F, 3.0F).noOcclusion().sound(SoundType.WOOL), i));
            SKIN.add(sb);
            Graves.SKIN_CORPSE_BLOCKS.add(() -> sb);
            String akey = "alex_corpse_" + SkinCorpseBlock.POSES[i];
            SkinCorpseBlock ab = r.add(BuiltInRegistries.BLOCK, akey, new SkinCorpseBlock(bp(akey)
                    .mapColor(MapColor.WOOL).strength(1.0F, 3.0F).noOcclusion().sound(SoundType.WOOL), i, true));
            SKIN.add(ab);
            Graves.ALEX_CORPSE_BLOCKS.add(() -> ab);
        }
        for (int m = 0; m < MobCorpseBlock.MOBS.length; m++) {
            for (int i = 0; i < SkinCorpseBlock.POSES.length; i++) {
                String key = MobCorpseBlock.MOBS[m] + "_corpse_" + SkinCorpseBlock.POSES[i];
                MobCorpseBlock mb = r.add(BuiltInRegistries.BLOCK, key, new MobCorpseBlock(bp(key)
                        .mapColor(MapColor.WOOL).strength(1.0F, 3.0F).noOcclusion()
                        .sound(m < 4 ? SoundType.BONE_BLOCK : SoundType.WOOL), i, m));
                SKIN.add(mb);
                Graves.MOB_CORPSE_BLOCKS.add(() -> mb);
            }
        }
        for (int i = 0; i < CoffinStyles.COUNT; i++) {
            final int light = CoffinStyles.LIGHT[i];
            CoffinBlock cb = r.add(BuiltInRegistries.BLOCK, CoffinStyles.KEYS[i], new CoffinBlock(bp(CoffinStyles.KEYS[i])
                    .mapColor(MapColor.WOOD).strength(2.0F, 3.0F).noOcclusion().sound(SoundType.WOOD).lightLevel(s -> light), i));
            COFFINS.add(cb);
            Graves.COFFIN_BLOCKS.add(() -> cb);
        }
        for (int i = 0; i < DecorStyles.COUNT; i++) {
            final int light = DecorStyles.LIGHT[i];
            BlockBehaviour.Properties p = bp(DecorStyles.KEYS[i]).mapColor(MapColor.STONE).strength(1.0F, 3.0F)
                    .noOcclusion().sound(SoundType.STONE).lightLevel(s -> light);
            if (!DecorStyles.SOLID[i]) p = p.noCollision();
            DecorBlock db = r.add(BuiltInRegistries.BLOCK, DecorStyles.KEYS[i], new DecorBlock(p, i));
            Graves.DECOR_BLOCKS.add(() -> db);
        }
    }

    public static void items(Reg r) {
        Item sealed = r.add(BuiltInRegistries.ITEM, "sealed_grave", new SealedGraveItem(ip("sealed_grave", false).stacksTo(1).fireResistant()));
        Graves.SEALED_GRAVE = () -> sealed;
        for (int i = 0; i < GraveStyles.COUNT; i++) {
            Item it = r.add(BuiltInRegistries.ITEM, GraveStyles.KEYS[i], new StyleItem((StyleBlock) Graves.STYLE_BLOCKS.get(i).get(), ip(GraveStyles.KEYS[i], true)));
            Graves.STYLE_ITEMS.add(() -> it);
        }
        Item rg = r.add(BuiltInRegistries.ITEM, "random_grave", Graves.newRandomGrave(ip("random_grave", false)));
        Graves.RANDOM_GRAVE = () -> rg;
        for (int i = 0; i < CorpseStyles.COUNT; i++) {
            Item it = r.add(BuiltInRegistries.ITEM, CorpseStyles.KEYS[i], new CorpseItem((CorpseBlock) Graves.CORPSE_BLOCKS.get(i).get(), ip(CorpseStyles.KEYS[i], true)));
            Graves.CORPSE_ITEMS.add(() -> it);
        }
        for (int i = 0; i < SkinCorpseBlock.POSES.length; i++) {
            String key = "skin_corpse_" + SkinCorpseBlock.POSES[i];
            Item si = r.add(BuiltInRegistries.ITEM, key, new SkinCorpseItem((SkinCorpseBlock) Graves.SKIN_CORPSE_BLOCKS.get(i).get(), ip(key, true)));
            Graves.SKIN_CORPSE_ITEMS.add(() -> si);
            String akey = "alex_corpse_" + SkinCorpseBlock.POSES[i];
            Item ai = r.add(BuiltInRegistries.ITEM, akey, new SkinCorpseItem((SkinCorpseBlock) Graves.ALEX_CORPSE_BLOCKS.get(i).get(), ip(akey, true)));
            Graves.ALEX_CORPSE_ITEMS.add(() -> ai);
        }
        int n = 0;
        for (int m = 0; m < MobCorpseBlock.MOBS.length; m++) {
            for (int i = 0; i < SkinCorpseBlock.POSES.length; i++) {
                String key = MobCorpseBlock.MOBS[m] + "_corpse_" + SkinCorpseBlock.POSES[i];
                Item mi = r.add(BuiltInRegistries.ITEM, key, new MobCorpseItem((MobCorpseBlock) Graves.MOB_CORPSE_BLOCKS.get(n++).get(), ip(key, true)));
                Graves.MOB_CORPSE_ITEMS.add(() -> mi);
            }
        }
        Item rc = r.add(BuiltInRegistries.ITEM, "random_corpse", Graves.newRandomCorpse(ip("random_corpse", false)));
        Graves.RANDOM_CORPSE = () -> rc;
        for (int i = 0; i < CoffinStyles.COUNT; i++) {
            Item it = r.add(BuiltInRegistries.ITEM, CoffinStyles.KEYS[i], new CoffinItem((CoffinBlock) Graves.COFFIN_BLOCKS.get(i).get(), ip(CoffinStyles.KEYS[i], true)));
            Graves.COFFIN_ITEMS.add(() -> it);
        }
        Item rcof = r.add(BuiltInRegistries.ITEM, "random_coffin", Graves.newRandomCoffin(ip("random_coffin", false)));
        Graves.RANDOM_COFFIN = () -> rcof;
        for (int i = 0; i < DecorStyles.COUNT; i++) {
            Item it = r.add(BuiltInRegistries.ITEM, DecorStyles.KEYS[i], new DecorItem((DecorBlock) Graves.DECOR_BLOCKS.get(i).get(), ip(DecorStyles.KEYS[i], true)));
            Graves.DECOR_ITEMS.add(() -> it);
        }
        Item rdec = r.add(BuiltInRegistries.ITEM, "random_decor", Graves.newRandomDecor(ip("random_decor", false)));
        Graves.RANDOM_DECOR = () -> rdec;
    }

    public static void blockEntities(Reg r) {
        BlockEntityType<GraveBlockEntity> grave = r.add(BuiltInRegistries.BLOCK_ENTITY_TYPE, "grave",
                blockEntityType(GraveBlockEntity::new, Set.of(Graves.GRAVE_BLOCK.get(), Graves.CORPSE_GRAVE_BLOCK.get())));
        Graves.GRAVE_BE = () -> grave;
        BlockEntityType<TombstoneBlockEntity> tomb = r.add(BuiltInRegistries.BLOCK_ENTITY_TYPE, "tombstone",
                blockEntityType(TombstoneBlockEntity::new, blocks(Graves.STYLE_BLOCKS)));
        Graves.TOMBSTONE_BE = () -> tomb;
        BlockEntityType<SkinCorpseBlockEntity> skin = r.add(BuiltInRegistries.BLOCK_ENTITY_TYPE, "skin_corpse",
                blockEntityType(SkinCorpseBlockEntity::new, Set.copyOf(SKIN)));
        Graves.SKIN_CORPSE_BE = () -> skin;
        BlockEntityType<CoffinBlockEntity> coffin = r.add(BuiltInRegistries.BLOCK_ENTITY_TYPE, "coffin",
                blockEntityType(CoffinBlockEntity::new, Set.copyOf(COFFINS)));
        Graves.COFFIN_BE = () -> coffin;
    }

    public static void menus(Reg r) {
        net.minecraft.world.inventory.MenuType<BigCoffinMenu> big = r.add(BuiltInRegistries.MENU, "big_coffin",
                com.alexgodly.graves.mixin.MenuTypeAccess.create(BigCoffinMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
        Graves.BIG_COFFIN_MENU = () -> big;
    }

    public static void recipeSerializers(Reg r) {
        net.minecraft.world.item.crafting.RecipeSerializer<MaterialCoffinRecipe> s = r.add(BuiltInRegistries.RECIPE_SERIALIZER,
                "material_coffin", Graves.newMaterialCoffinSerializer());
        Graves.MATERIAL_COFFIN_RECIPE = () -> s;
    }

    /** Creative tabs; the builder comes from the loader because each one wants its own. */
    public static void tabs(Reg r, Supplier<CreativeModeTab.Builder> builder) {
        r.add(BuiltInRegistries.CREATIVE_MODE_TAB, "main", builder.get()
                .title(Component.translatable("itemGroup.alexs_graves"))
                .icon(() -> new ItemStack(Graves.STYLE_ITEMS.get(1).get()))
                .displayItems((params, out) -> {
                    out.accept(Graves.RANDOM_GRAVE.get());
                    for (int i = 0; i < Graves.STYLE_ITEMS.size(); i++) {
                        if (StylePicker.allowed(i)) out.accept(Graves.STYLE_ITEMS.get(i).get());
                    }
                })
                .build());
        r.add(BuiltInRegistries.CREATIVE_MODE_TAB, "corpses", builder.get()
                .title(Component.translatable("itemGroup.alexs_graves.corpses"))
                .icon(() -> new ItemStack(Graves.CORPSE_ITEMS.get(0).get()))
                .displayItems((params, out) -> {
                    out.accept(Graves.RANDOM_CORPSE.get());
                    for (int i = 0; i < Graves.SKIN_CORPSE_ITEMS.size(); i++) {
                        out.accept(Graves.SKIN_CORPSE_ITEMS.get(i).get());
                        out.accept(SkinCorpseBlock.babyStack(Graves.SKIN_CORPSE_ITEMS.get(i).get()));
                        out.accept(Graves.ALEX_CORPSE_ITEMS.get(i).get());
                        out.accept(SkinCorpseBlock.babyStack(Graves.ALEX_CORPSE_ITEMS.get(i).get()));
                    }
                    for (var s : Graves.MOB_CORPSE_ITEMS) {
                        out.accept(s.get());
                        int mob = ((MobCorpseBlock) ((BlockItem) s.get()).getBlock()).mob;
                        if (MobCorpseBlock.hasBaby(mob)) out.accept(SkinCorpseBlock.babyStack(s.get()));
                    }
                    for (var s : Graves.CORPSE_ITEMS) {
                        if (((Themed) s.get()).allowed()) out.accept(s.get());
                    }
                })
                .build());
        r.add(BuiltInRegistries.CREATIVE_MODE_TAB, "coffins", builder.get()
                .title(Component.translatable("itemGroup.alexs_graves.coffins"))
                .icon(() -> new ItemStack(Graves.COFFIN_ITEMS.get(0).get()))
                .displayItems((params, out) -> {
                    out.accept(Graves.RANDOM_COFFIN.get());
                    for (var s : Graves.COFFIN_ITEMS) {
                        if (((Themed) s.get()).allowed()) out.accept(s.get());
                    }
                })
                .build());
        r.add(BuiltInRegistries.CREATIVE_MODE_TAB, "decor", builder.get()
                .title(Component.translatable("itemGroup.alexs_graves.decor"))
                .icon(() -> new ItemStack(Graves.DECOR_ITEMS.get(0).get()))
                .displayItems((params, out) -> {
                    out.accept(Graves.RANDOM_DECOR.get());
                    for (var s : Graves.DECOR_ITEMS) {
                        if (((Themed) s.get()).allowed()) out.accept(s.get());
                    }
                })
                .build());
    }

    private static Set<Block> blocks(List<? extends Supplier<? extends Block>> list) {
        Set<Block> out = new java.util.HashSet<>();
        for (var s : list) out.add(s.get());
        return out;
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Graves.MODID, path);
    }

    private static BlockBehaviour.Properties bp(String path) {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id(path)));
    }

    private static Item.Properties ip(String path, boolean blockItem) {
        Item.Properties p = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(path)));
        return blockItem ? p.useBlockDescriptionPrefix() : p;
    }

    @SuppressWarnings("unchecked")
    private static <T extends net.minecraft.world.level.block.entity.BlockEntity> BlockEntityType<T> blockEntityType(
            java.util.function.BiFunction<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, T> make, Set<Block> blocks) {
        try {
            Class<?> supplier = Class.forName("net.minecraft.world.level.block.entity.BlockEntityType$BlockEntitySupplier");
            Object factory = java.lang.reflect.Proxy.newProxyInstance(supplier.getClassLoader(), new Class<?>[]{supplier}, (proxy, method, args) -> {
                if (method.getName().equals("create")) return make.apply((net.minecraft.core.BlockPos) args[0], (net.minecraft.world.level.block.state.BlockState) args[1]);
                if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
                if (method.getName().equals("equals")) return proxy == args[0];
                return "BlockEntitySupplier";
            });
            var c = BlockEntityType.class.getDeclaredConstructor(supplier, Set.class);
            c.setAccessible(true);
            return (BlockEntityType<T>) c.newInstance(factory, blocks);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not create block entity type", e);
        }
    }
}
