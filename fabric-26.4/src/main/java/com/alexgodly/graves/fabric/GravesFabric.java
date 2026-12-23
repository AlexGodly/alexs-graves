package com.alexgodly.graves.fabric;

import com.alexgodly.graves.GraveBlock;
import com.alexgodly.graves.GraveBlockEntity;
import com.alexgodly.graves.GraveManager;
import com.alexgodly.graves.Graves;
import com.alexgodly.graves.GravesCommands;
import com.alexgodly.graves.SealedGraveItem;
import com.alexgodly.graves.GraveStyles;
import com.alexgodly.graves.StyleBlock;
import com.alexgodly.graves.StyleItem;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import com.alexgodly.graves.net.Payloads;
import com.alexgodly.graves.net.ServerNet;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public class GravesFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Graves.init(FabricLoader.getInstance().getConfigDir());
        Block block = Registry.register(BuiltInRegistries.BLOCK, id("grave"), new GraveBlock(bp("grave")
                .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
                .pushReaction(PushReaction.BLOCK).sound(SoundType.STONE)
                .lightLevel(s -> GraveStyles.LIGHT[s.getValue(GraveBlock.STYLE)])));
        BlockEntityType<GraveBlockEntity> be = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("grave"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(GraveBlockEntity::new, block).build(null));
        Item sealed = Registry.register(BuiltInRegistries.ITEM, id("sealed_grave"), new SealedGraveItem(ip("sealed_grave", false).stacksTo(1).fireResistant()));
        Graves.GRAVE_BLOCK = () -> block;
        Graves.GRAVE_BE = () -> be;
        Graves.SEALED_GRAVE = () -> sealed;
        for (int i = 0; i < GraveStyles.COUNT; i++) {
            final int light = GraveStyles.LIGHT[i];
            StyleBlock sb = Registry.register(BuiltInRegistries.BLOCK, id(GraveStyles.KEYS[i]), new StyleBlock(bp(GraveStyles.KEYS[i])
                    .mapColor(MapColor.STONE).strength(1.5F, 6.0F).noOcclusion().sound(SoundType.STONE).lightLevel(s -> light), i));
            Item si = Registry.register(BuiltInRegistries.ITEM, id(GraveStyles.KEYS[i]), new StyleItem(sb, ip(GraveStyles.KEYS[i], true)));
            Graves.STYLE_BLOCKS.add(() -> sb);
            Graves.STYLE_ITEMS.add(() -> si);
        }
        BlockEntityType<com.alexgodly.graves.TombstoneBlockEntity> tbe = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("tombstone"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(com.alexgodly.graves.TombstoneBlockEntity::new,
                        Graves.STYLE_BLOCKS.stream().map(java.util.function.Supplier::get).toArray(Block[]::new)).build(null));
        Graves.TOMBSTONE_BE = () -> tbe;
        Item rg = Registry.register(BuiltInRegistries.ITEM, id("random_grave"), Graves.newRandomGrave(ip("random_grave", false)));
        Graves.RANDOM_GRAVE = () -> rg;
        for (int i = 0; i < com.alexgodly.graves.CorpseStyles.COUNT; i++) {
            final int light = com.alexgodly.graves.CorpseStyles.LIGHT[i];
            com.alexgodly.graves.CorpseBlock cb = Registry.register(BuiltInRegistries.BLOCK, id(com.alexgodly.graves.CorpseStyles.KEYS[i]),
                    new com.alexgodly.graves.CorpseBlock(bp(com.alexgodly.graves.CorpseStyles.KEYS[i]).mapColor(MapColor.WOOL).strength(1.0F, 3.0F)
                            .noOcclusion().sound(SoundType.WOOL).lightLevel(s -> light), i));
            Item ci = Registry.register(BuiltInRegistries.ITEM, id(com.alexgodly.graves.CorpseStyles.KEYS[i]), new com.alexgodly.graves.CorpseItem(cb, ip(com.alexgodly.graves.CorpseStyles.KEYS[i], true)));
            Graves.CORPSE_BLOCKS.add(() -> cb);
            Graves.CORPSE_ITEMS.add(() -> ci);
        }
        java.util.List<Block> skinBlocks = new java.util.ArrayList<>();
        for (int i = 0; i < com.alexgodly.graves.SkinCorpseBlock.POSES.length; i++) {
            String key = "skin_corpse_" + com.alexgodly.graves.SkinCorpseBlock.POSES[i];
            com.alexgodly.graves.SkinCorpseBlock sb = Registry.register(BuiltInRegistries.BLOCK, id(key),
                    new com.alexgodly.graves.SkinCorpseBlock(bp(key).mapColor(MapColor.WOOL).strength(1.0F, 3.0F)
                            .noOcclusion().sound(SoundType.WOOL), i));
            Item si = Registry.register(BuiltInRegistries.ITEM, id(key), new com.alexgodly.graves.SkinCorpseItem(sb, ip(key, true)));
            skinBlocks.add(sb);
            Graves.SKIN_CORPSE_BLOCKS.add(() -> sb);
            Graves.SKIN_CORPSE_ITEMS.add(() -> si);
            String akey = "alex_corpse_" + com.alexgodly.graves.SkinCorpseBlock.POSES[i];
            com.alexgodly.graves.SkinCorpseBlock ab = Registry.register(BuiltInRegistries.BLOCK, id(akey),
                    new com.alexgodly.graves.SkinCorpseBlock(bp(akey).mapColor(MapColor.WOOL).strength(1.0F, 3.0F)
                            .noOcclusion().sound(SoundType.WOOL), i, true));
            Item ai = Registry.register(BuiltInRegistries.ITEM, id(akey), new com.alexgodly.graves.SkinCorpseItem(ab, ip(akey, true)));
            skinBlocks.add(ab);
            Graves.ALEX_CORPSE_BLOCKS.add(() -> ab);
            Graves.ALEX_CORPSE_ITEMS.add(() -> ai);
        }
        for (int m = 0; m < com.alexgodly.graves.MobCorpseBlock.MOBS.length; m++) {
            for (int i = 0; i < com.alexgodly.graves.SkinCorpseBlock.POSES.length; i++) {
                String key = com.alexgodly.graves.MobCorpseBlock.MOBS[m] + "_corpse_" + com.alexgodly.graves.SkinCorpseBlock.POSES[i];
                com.alexgodly.graves.MobCorpseBlock mb = Registry.register(BuiltInRegistries.BLOCK, id(key),
                        new com.alexgodly.graves.MobCorpseBlock(bp(key).mapColor(MapColor.WOOL).strength(1.0F, 3.0F)
                                .noOcclusion().sound(m < 4 ? SoundType.BONE_BLOCK : SoundType.WOOL), i, m));
                Item mi = Registry.register(BuiltInRegistries.ITEM, id(key), new com.alexgodly.graves.MobCorpseItem(mb, ip(key, true)));
                skinBlocks.add(mb);
                Graves.MOB_CORPSE_BLOCKS.add(() -> mb);
                Graves.MOB_CORPSE_ITEMS.add(() -> mi);
            }
        }
        BlockEntityType<com.alexgodly.graves.SkinCorpseBlockEntity> sbe = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("skin_corpse"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(com.alexgodly.graves.SkinCorpseBlockEntity::new, skinBlocks.toArray(new Block[0])).build(null));
        Graves.SKIN_CORPSE_BE = () -> sbe;
        net.minecraft.world.inventory.MenuType<com.alexgodly.graves.BigCoffinMenu> bigMenu = Registry.register(BuiltInRegistries.MENU, id("big_coffin"),
                new net.minecraft.world.inventory.MenuType<>(com.alexgodly.graves.BigCoffinMenu::new, net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
        Graves.BIG_COFFIN_MENU = () -> bigMenu;
        java.util.List<Block> coffinBlocks = new java.util.ArrayList<>();
        for (int i = 0; i < com.alexgodly.graves.CoffinStyles.COUNT; i++) {
            final int light = com.alexgodly.graves.CoffinStyles.LIGHT[i];
            com.alexgodly.graves.CoffinBlock cb = Registry.register(BuiltInRegistries.BLOCK, id(com.alexgodly.graves.CoffinStyles.KEYS[i]),
                    new com.alexgodly.graves.CoffinBlock(bp(com.alexgodly.graves.CoffinStyles.KEYS[i]).mapColor(MapColor.WOOD).strength(2.0F, 3.0F)
                            .noOcclusion().sound(SoundType.WOOD).lightLevel(s -> light), i));
            Item ci = Registry.register(BuiltInRegistries.ITEM, id(com.alexgodly.graves.CoffinStyles.KEYS[i]), new com.alexgodly.graves.CoffinItem(cb, ip(com.alexgodly.graves.CoffinStyles.KEYS[i], true)));
            coffinBlocks.add(cb);
            Graves.COFFIN_BLOCKS.add(() -> cb);
            Graves.COFFIN_ITEMS.add(() -> ci);
        }
        BlockEntityType<com.alexgodly.graves.CoffinBlockEntity> cbe = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("coffin"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(com.alexgodly.graves.CoffinBlockEntity::new, coffinBlocks.toArray(new Block[0])).build(null));
        Graves.COFFIN_BE = () -> cbe;
        net.minecraft.world.item.crafting.RecipeSerializer<com.alexgodly.graves.MaterialCoffinRecipe> mcr = Registry.register(
                BuiltInRegistries.RECIPE_SERIALIZER, id("material_coffin"), Graves.newMaterialCoffinSerializer());
        Graves.MATERIAL_COFFIN_RECIPE = () -> mcr;
        Item rcof = Registry.register(BuiltInRegistries.ITEM, id("random_coffin"), Graves.newRandomCoffin(ip("random_coffin", false)));
        Graves.RANDOM_COFFIN = () -> rcof;
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("coffins"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.alexs_graves.coffins"))
                .icon(() -> new ItemStack(Graves.COFFIN_ITEMS.get(0).get()))
                .displayItems((params, out) -> {
                    out.accept(Graves.RANDOM_COFFIN.get());
                    for (var s : Graves.COFFIN_ITEMS) {
                        if (((com.alexgodly.graves.Themed) s.get()).allowed()) out.accept(s.get());
                    }
                })
                .build());
        for (int i = 0; i < com.alexgodly.graves.DecorStyles.COUNT; i++) {
            final int light = com.alexgodly.graves.DecorStyles.LIGHT[i];
            BlockBehaviour.Properties dp = BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.0F, 3.0F)
                    .noOcclusion().sound(SoundType.STONE).lightLevel(s -> light);
            if (!com.alexgodly.graves.DecorStyles.SOLID[i]) dp = dp.noCollission();
            com.alexgodly.graves.DecorBlock db = Registry.register(BuiltInRegistries.BLOCK, id(com.alexgodly.graves.DecorStyles.KEYS[i]),
                    new com.alexgodly.graves.DecorBlock(dp.setId(blockKey(com.alexgodly.graves.DecorStyles.KEYS[i])), i));
            Item di = Registry.register(BuiltInRegistries.ITEM, id(com.alexgodly.graves.DecorStyles.KEYS[i]), new com.alexgodly.graves.DecorItem(db, ip(com.alexgodly.graves.DecorStyles.KEYS[i], true)));
            Graves.DECOR_BLOCKS.add(() -> db);
            Graves.DECOR_ITEMS.add(() -> di);
        }
        Item rdec = Registry.register(BuiltInRegistries.ITEM, id("random_decor"), Graves.newRandomDecor(ip("random_decor", false)));
        Graves.RANDOM_DECOR = () -> rdec;
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("decor"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.alexs_graves.decor"))
                .icon(() -> new ItemStack(Graves.DECOR_ITEMS.get(0).get()))
                .displayItems((params, out) -> {
                    out.accept(Graves.RANDOM_DECOR.get());
                    for (var s : Graves.DECOR_ITEMS) {
                        if (((com.alexgodly.graves.Themed) s.get()).allowed()) out.accept(s.get());
                    }
                })
                .build());
        Item rc = Registry.register(BuiltInRegistries.ITEM, id("random_corpse"), Graves.newRandomCorpse(ip("random_corpse", false)));
        Graves.RANDOM_CORPSE = () -> rc;
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("corpses"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.alexs_graves.corpses"))
                .icon(() -> new ItemStack(Graves.CORPSE_ITEMS.get(0).get()))
                .displayItems((params, out) -> {
                    out.accept(Graves.RANDOM_CORPSE.get());
                    for (int i = 0; i < Graves.SKIN_CORPSE_ITEMS.size(); i++) {
                        out.accept(Graves.SKIN_CORPSE_ITEMS.get(i).get());
                        out.accept(com.alexgodly.graves.SkinCorpseBlock.babyStack(Graves.SKIN_CORPSE_ITEMS.get(i).get()));
                        out.accept(Graves.ALEX_CORPSE_ITEMS.get(i).get());
                        out.accept(com.alexgodly.graves.SkinCorpseBlock.babyStack(Graves.ALEX_CORPSE_ITEMS.get(i).get()));
                    }
                    for (var s : Graves.MOB_CORPSE_ITEMS) {
                        out.accept(s.get());
                        int mob = ((com.alexgodly.graves.MobCorpseBlock) ((net.minecraft.world.item.BlockItem) s.get()).getBlock()).mob;
                        if (com.alexgodly.graves.MobCorpseBlock.hasBaby(mob)) out.accept(com.alexgodly.graves.SkinCorpseBlock.babyStack(s.get()));
                    }
                    for (var s : Graves.CORPSE_ITEMS) {
                        if (((com.alexgodly.graves.Themed) s.get()).allowed()) out.accept(s.get());
                    }
                })
                .build());
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("main"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.alexs_graves"))
                .icon(() -> new ItemStack(Graves.STYLE_ITEMS.get(1).get()))
                .displayItems((params, out) -> {
                    out.accept(Graves.RANDOM_GRAVE.get());
                    for (int i = 0; i < Graves.STYLE_ITEMS.size(); i++) {
                        if (com.alexgodly.graves.StylePicker.allowed(i)) out.accept(Graves.STYLE_ITEMS.get(i).get());
                    }
                })
                .build());
        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> GravesCommands.register(d));
        ServerTickEvents.END_SERVER_TICK.register(GraveManager::tick);
        PayloadTypeRegistry.playC2S().register(Payloads.Action.TYPE, Payloads.Action.CODEC);
        PayloadTypeRegistry.playS2C().register(Payloads.Menu.TYPE, Payloads.Menu.CODEC);
        PayloadTypeRegistry.playS2C().register(Payloads.View.TYPE, Payloads.View.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Payloads.Action.TYPE, (payload, ctx) -> ctx.server().execute(() -> ServerNet.handle(ctx.player(), payload)));
        Payloads.toClient = ServerPlayNetworking::send;
    }

    private static net.minecraft.resources.ResourceKey<Block> blockKey(String path) {
        return net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, id(path));
    }

    private static BlockBehaviour.Properties bp(String path) {
        return BlockBehaviour.Properties.of().setId(blockKey(path));
    }

    private static Item.Properties ip(String path, boolean blockItem) {
        Item.Properties p = new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, id(path)));
        return blockItem ? p.useBlockDescriptionPrefix() : p;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Graves.MODID, path);
    }
}
