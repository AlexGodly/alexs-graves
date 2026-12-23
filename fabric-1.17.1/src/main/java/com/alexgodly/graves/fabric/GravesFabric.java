package com.alexgodly.graves.fabric;

import com.alexgodly.graves.CorpseGraveBlock;
import com.alexgodly.graves.GraveBlock;
import com.alexgodly.graves.GraveBlockEntity;
import com.alexgodly.graves.GraveManager;
import com.alexgodly.graves.Graves;
import com.alexgodly.graves.GravesCommands;
import com.alexgodly.graves.SealedGraveItem;
import com.alexgodly.graves.GraveStyles;
import com.alexgodly.graves.StyleBlock;
import com.alexgodly.graves.StyleItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import com.alexgodly.graves.net.Payloads;
import com.alexgodly.graves.net.ServerNet;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.command.v1.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;

public class GravesFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Graves.init(FabricLoader.getInstance().getConfigDir());
        Block block = Registry.register(net.minecraft.core.Registry.BLOCK, id("grave"), new GraveBlock(BlockBehaviour.Properties.of(Material.HEAVY_METAL, MaterialColor.STONE)
                .strength(-1.0F, 3600000.0F).noDrops().noOcclusion()
                .sound(SoundType.STONE)
                .lightLevel(s -> GraveStyles.LIGHT[s.getValue(GraveBlock.STYLE)])));
        Block corpseBlock = Registry.register(net.minecraft.core.Registry.BLOCK, id("corpse_grave"), new CorpseGraveBlock(BlockBehaviour.Properties.of(Material.HEAVY_METAL, MaterialColor.STONE)
                .strength(-1.0F, 3600000.0F).noDrops().noOcclusion()
                .sound(SoundType.STONE)));
        BlockEntityType<GraveBlockEntity> be = Registry.register(net.minecraft.core.Registry.BLOCK_ENTITY_TYPE, id("grave"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(GraveBlockEntity::new, block, corpseBlock).build());
        Item sealed = Registry.register(net.minecraft.core.Registry.ITEM, id("sealed_grave"), new SealedGraveItem(new Item.Properties().stacksTo(1).fireResistant()));
        Graves.GRAVE_BLOCK = () -> block;
        Graves.CORPSE_GRAVE_BLOCK = () -> corpseBlock;
        Graves.GRAVE_BE = () -> be;
        Graves.SEALED_GRAVE = () -> sealed;
        for (int i = 0; i < GraveStyles.COUNT; i++) {
            final int light = GraveStyles.LIGHT[i];
            StyleBlock sb = Registry.register(net.minecraft.core.Registry.BLOCK, id(GraveStyles.KEYS[i]), new StyleBlock(BlockBehaviour.Properties.of(Material.STONE, MaterialColor.STONE).strength(1.5F, 6.0F).noOcclusion().sound(SoundType.STONE).lightLevel(s -> light), i));
            Item si = Registry.register(net.minecraft.core.Registry.ITEM, id(GraveStyles.KEYS[i]), new StyleItem(sb, new Item.Properties()));
            Graves.STYLE_BLOCKS.add(() -> sb);
            Graves.STYLE_ITEMS.add(() -> si);
        }
        BlockEntityType<com.alexgodly.graves.TombstoneBlockEntity> tbe = Registry.register(net.minecraft.core.Registry.BLOCK_ENTITY_TYPE, id("tombstone"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(com.alexgodly.graves.TombstoneBlockEntity::new,
                        Graves.STYLE_BLOCKS.stream().map(java.util.function.Supplier::get).toArray(Block[]::new)).build());
        Graves.TOMBSTONE_BE = () -> tbe;
        Item rg = Registry.register(net.minecraft.core.Registry.ITEM, id("random_grave"), Graves.newRandomGrave());
        Graves.RANDOM_GRAVE = () -> rg;
        for (int i = 0; i < com.alexgodly.graves.CorpseStyles.COUNT; i++) {
            final int light = com.alexgodly.graves.CorpseStyles.LIGHT[i];
            com.alexgodly.graves.CorpseBlock cb = Registry.register(net.minecraft.core.Registry.BLOCK, id(com.alexgodly.graves.CorpseStyles.KEYS[i]),
                    new com.alexgodly.graves.CorpseBlock(BlockBehaviour.Properties.of(Material.WOOL, MaterialColor.WOOL).strength(1.0F, 3.0F)
                            .noOcclusion().sound(SoundType.WOOL).lightLevel(s -> light), i));
            Item ci = Registry.register(net.minecraft.core.Registry.ITEM, id(com.alexgodly.graves.CorpseStyles.KEYS[i]), new com.alexgodly.graves.CorpseItem(cb, new Item.Properties()));
            Graves.CORPSE_BLOCKS.add(() -> cb);
            Graves.CORPSE_ITEMS.add(() -> ci);
        }
        java.util.List<Block> skinBlocks = new java.util.ArrayList<>();
        for (int i = 0; i < com.alexgodly.graves.SkinCorpseBlock.POSES.length; i++) {
            String key = "skin_corpse_" + com.alexgodly.graves.SkinCorpseBlock.POSES[i];
            com.alexgodly.graves.SkinCorpseBlock sb = Registry.register(net.minecraft.core.Registry.BLOCK, id(key),
                    new com.alexgodly.graves.SkinCorpseBlock(BlockBehaviour.Properties.of(Material.WOOL, MaterialColor.WOOL).strength(1.0F, 3.0F)
                            .noOcclusion().sound(SoundType.WOOL), i));
            Item si = Registry.register(net.minecraft.core.Registry.ITEM, id(key), new com.alexgodly.graves.SkinCorpseItem(sb, new Item.Properties()));
            skinBlocks.add(sb);
            Graves.SKIN_CORPSE_BLOCKS.add(() -> sb);
            Graves.SKIN_CORPSE_ITEMS.add(() -> si);
            String akey = "alex_corpse_" + com.alexgodly.graves.SkinCorpseBlock.POSES[i];
            com.alexgodly.graves.SkinCorpseBlock ab = Registry.register(net.minecraft.core.Registry.BLOCK, id(akey),
                    new com.alexgodly.graves.SkinCorpseBlock(BlockBehaviour.Properties.of(Material.WOOL, MaterialColor.WOOL).strength(1.0F, 3.0F)
                            .noOcclusion().sound(SoundType.WOOL), i, true));
            Item ai = Registry.register(net.minecraft.core.Registry.ITEM, id(akey), new com.alexgodly.graves.SkinCorpseItem(ab, new Item.Properties()));
            skinBlocks.add(ab);
            Graves.ALEX_CORPSE_BLOCKS.add(() -> ab);
            Graves.ALEX_CORPSE_ITEMS.add(() -> ai);
        }
        for (int m = 0; m < com.alexgodly.graves.MobCorpseBlock.MOBS.length; m++) {
            if (com.alexgodly.graves.MobCorpseBlock.MOBS[m].equals("bogged")) continue;   // no bogged in 1.20.1
            for (int i = 0; i < com.alexgodly.graves.SkinCorpseBlock.POSES.length; i++) {
                String key = com.alexgodly.graves.MobCorpseBlock.MOBS[m] + "_corpse_" + com.alexgodly.graves.SkinCorpseBlock.POSES[i];
                com.alexgodly.graves.MobCorpseBlock mb = Registry.register(net.minecraft.core.Registry.BLOCK, id(key),
                        new com.alexgodly.graves.MobCorpseBlock(BlockBehaviour.Properties.of(Material.WOOL, MaterialColor.WOOL).strength(1.0F, 3.0F)
                                .noOcclusion().sound(m < 4 ? SoundType.BONE_BLOCK : SoundType.WOOL), i, m));
                Item mi = Registry.register(net.minecraft.core.Registry.ITEM, id(key), new com.alexgodly.graves.MobCorpseItem(mb, new Item.Properties()));
                skinBlocks.add(mb);
                Graves.MOB_CORPSE_BLOCKS.add(() -> mb);
                Graves.MOB_CORPSE_ITEMS.add(() -> mi);
            }
        }
        BlockEntityType<com.alexgodly.graves.SkinCorpseBlockEntity> sbe = Registry.register(net.minecraft.core.Registry.BLOCK_ENTITY_TYPE, id("skin_corpse"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(com.alexgodly.graves.SkinCorpseBlockEntity::new, skinBlocks.toArray(new Block[0])).build());
        Graves.SKIN_CORPSE_BE = () -> sbe;
        net.minecraft.world.inventory.MenuType<com.alexgodly.graves.BigCoffinMenu> bigMenu = Registry.register(net.minecraft.core.Registry.MENU, id("big_coffin"),
                new net.minecraft.world.inventory.MenuType<>(com.alexgodly.graves.BigCoffinMenu::new));
        Graves.BIG_COFFIN_MENU = () -> bigMenu;
        java.util.List<Block> coffinBlocks = new java.util.ArrayList<>();
        for (int i = 0; i < com.alexgodly.graves.CoffinStyles.COUNT; i++) {
            final int light = com.alexgodly.graves.CoffinStyles.LIGHT[i];
            com.alexgodly.graves.CoffinBlock cb = Registry.register(net.minecraft.core.Registry.BLOCK, id(com.alexgodly.graves.CoffinStyles.KEYS[i]),
                    new com.alexgodly.graves.CoffinBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.WOOD).strength(2.0F, 3.0F)
                            .noOcclusion().sound(SoundType.WOOD).lightLevel(s -> light), i));
            Item ci = Registry.register(net.minecraft.core.Registry.ITEM, id(com.alexgodly.graves.CoffinStyles.KEYS[i]), new com.alexgodly.graves.CoffinItem(cb, new Item.Properties()));
            coffinBlocks.add(cb);
            Graves.COFFIN_BLOCKS.add(() -> cb);
            Graves.COFFIN_ITEMS.add(() -> ci);
        }
        BlockEntityType<com.alexgodly.graves.CoffinBlockEntity> cbe = Registry.register(net.minecraft.core.Registry.BLOCK_ENTITY_TYPE, id("coffin"),
                net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(com.alexgodly.graves.CoffinBlockEntity::new, coffinBlocks.toArray(new Block[0])).build());
        Graves.COFFIN_BE = () -> cbe;
        net.minecraft.world.item.crafting.RecipeSerializer<com.alexgodly.graves.MaterialCoffinRecipe> mcr = Registry.register(
                net.minecraft.core.Registry.RECIPE_SERIALIZER, id("material_coffin"), Graves.newMaterialCoffinSerializer());
        Graves.MATERIAL_COFFIN_RECIPE = () -> mcr;
        Item rcof = Registry.register(net.minecraft.core.Registry.ITEM, id("random_coffin"), Graves.newRandomCoffin());
        Graves.RANDOM_COFFIN = () -> rcof;
        net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder.create(id("coffins"))
                .icon(() -> new ItemStack(Graves.COFFIN_ITEMS.get(0).get()))
                .appendItems(list -> { TabOut out = new TabOut(list);
                    out.accept(Graves.RANDOM_COFFIN.get());
                    for (var s : Graves.COFFIN_ITEMS) {
                        if (((com.alexgodly.graves.Themed) s.get()).allowed()) out.accept(s.get());
                    }
                })
                .build();
        for (int i = 0; i < com.alexgodly.graves.DecorStyles.COUNT; i++) {
            final int light = com.alexgodly.graves.DecorStyles.LIGHT[i];
            BlockBehaviour.Properties dp = BlockBehaviour.Properties.of(Material.STONE, MaterialColor.STONE).strength(1.0F, 3.0F)
                    .noOcclusion().sound(SoundType.STONE).lightLevel(s -> light);
            if (!com.alexgodly.graves.DecorStyles.SOLID[i]) dp = dp.noCollission();
            com.alexgodly.graves.DecorBlock db = Registry.register(net.minecraft.core.Registry.BLOCK, id(com.alexgodly.graves.DecorStyles.KEYS[i]),
                    new com.alexgodly.graves.DecorBlock(dp, i));
            Item di = Registry.register(net.minecraft.core.Registry.ITEM, id(com.alexgodly.graves.DecorStyles.KEYS[i]), new com.alexgodly.graves.DecorItem(db, new Item.Properties()));
            Graves.DECOR_BLOCKS.add(() -> db);
            Graves.DECOR_ITEMS.add(() -> di);
        }
        Item rdec = Registry.register(net.minecraft.core.Registry.ITEM, id("random_decor"), Graves.newRandomDecor());
        Graves.RANDOM_DECOR = () -> rdec;
        net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder.create(id("decor"))
                .icon(() -> new ItemStack(Graves.DECOR_ITEMS.get(0).get()))
                .appendItems(list -> { TabOut out = new TabOut(list);
                    out.accept(Graves.RANDOM_DECOR.get());
                    for (var s : Graves.DECOR_ITEMS) {
                        if (((com.alexgodly.graves.Themed) s.get()).allowed()) out.accept(s.get());
                    }
                })
                .build();
        Item rc = Registry.register(net.minecraft.core.Registry.ITEM, id("random_corpse"), Graves.newRandomCorpse());
        Graves.RANDOM_CORPSE = () -> rc;
        net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder.create(id("corpses"))
                .icon(() -> new ItemStack(Graves.CORPSE_ITEMS.get(0).get()))
                .appendItems(list -> { TabOut out = new TabOut(list);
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
                .build();
        net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder.create(id("main"))
                .icon(() -> new ItemStack(Graves.STYLE_ITEMS.get(1).get()))
                .appendItems(list -> { TabOut out = new TabOut(list);
                    out.accept(Graves.RANDOM_GRAVE.get());
                    for (int i = 0; i < Graves.STYLE_ITEMS.size(); i++) {
                        if (com.alexgodly.graves.StylePicker.allowed(i)) out.accept(Graves.STYLE_ITEMS.get(i).get());
                    }
                })
                .build();
        CommandRegistrationCallback.EVENT.register((d, dedicated) -> GravesCommands.register(d));
        ServerTickEvents.END_SERVER_TICK.register(GraveManager::tick);
        ServerPlayNetworking.registerGlobalReceiver(Payloads.Action.ID, (server, player, handler, buf, sender) -> {
            Payloads.Action a = Payloads.Action.read(buf);
            server.execute(() -> ServerNet.handle(player, a));
        });
        Payloads.toClient = (player, payload) -> {
            net.minecraft.network.FriendlyByteBuf b = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
            payload.write(b);
            ServerPlayNetworking.send(player, payload.channel(), b);
        };
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(Graves.MODID, path);
    }

    private record TabOut(java.util.List<ItemStack> list) {
        void accept(net.minecraft.world.level.ItemLike i) { list.add(new ItemStack(i)); }
        void accept(ItemStack s) { list.add(s); }
    }
}
