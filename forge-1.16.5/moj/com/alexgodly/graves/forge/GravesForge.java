package com.alexgodly.graves.forge;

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
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import com.alexgodly.graves.client.GraveRenderer;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;
import com.alexgodly.graves.client.ClientNet;
import com.alexgodly.graves.client.GravesSettingsScreen;
import com.alexgodly.graves.net.Payloads;
import com.alexgodly.graves.net.ServerNet;
import net.minecraft.server.level.ServerPlayer;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.RegistryObject;

@Mod(Graves.MODID)
public class GravesForge {
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Graves.MODID);
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Graves.MODID);
    static final DeferredRegister<BlockEntityType<?>> BES = DeferredRegister.create(ForgeRegistries.TILE_ENTITIES, Graves.MODID);

    static final RegistryObject<Block> GRAVE = BLOCKS.register("grave", () -> new GraveBlock(BlockBehaviour.Properties.of(Material.HEAVY_METAL, MaterialColor.STONE)
            .strength(-1.0F, 3600000.0F).noDrops().noOcclusion().sound(SoundType.STONE)
            .lightLevel(s -> GraveStyles.LIGHT[s.getValue(GraveBlock.STYLE)])));
    static final RegistryObject<Block> CORPSE_GRAVE = BLOCKS.register("corpse_grave", () -> new CorpseGraveBlock(BlockBehaviour.Properties.of(Material.HEAVY_METAL, MaterialColor.STONE)
            .strength(-1.0F, 3600000.0F).noDrops().noOcclusion().sound(SoundType.STONE)));
    static final RegistryObject<BlockEntityType<GraveBlockEntity>> GRAVE_BE = BES.register("grave",
            () -> BlockEntityType.Builder.of(() -> new GraveBlockEntity(null), GRAVE.get(), CORPSE_GRAVE.get()).build(null));
    static final RegistryObject<Item> SEALED = ITEMS.register("sealed_grave", () -> new SealedGraveItem(new Item.Properties().stacksTo(1).fireResistant()));
    static RegistryObject<BlockEntityType<com.alexgodly.graves.SkinCorpseBlockEntity>> SKIN_BE;
    static RegistryObject<BlockEntityType<com.alexgodly.graves.TombstoneBlockEntity>> TOMBSTONE_BE;
    static RegistryObject<BlockEntityType<com.alexgodly.graves.CoffinBlockEntity>> COFFIN_BE;
    static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.CONTAINERS, Graves.MODID);
    static final RegistryObject<net.minecraft.world.inventory.MenuType<com.alexgodly.graves.BigCoffinMenu>> BIG_COFFIN =
            MENUS.register("big_coffin", () -> new net.minecraft.world.inventory.MenuType<>(com.alexgodly.graves.BigCoffinMenu::new));
    static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, Graves.MODID);
    static final RegistryObject<net.minecraft.world.item.crafting.RecipeSerializer<com.alexgodly.graves.MaterialCoffinRecipe>>
            MATERIAL_COFFIN = SERIALIZERS.register("material_coffin", Graves::newMaterialCoffinSerializer);

    static {
        for (int i = 0; i < GraveStyles.COUNT; i++) {
            final int style = i;
            RegistryObject<StyleBlock> b = BLOCKS.register(GraveStyles.KEYS[i], () -> new StyleBlock(BlockBehaviour.Properties.of(Material.STONE, MaterialColor.STONE).strength(1.5F, 6.0F).noOcclusion().sound(SoundType.STONE)
                    .lightLevel(s -> GraveStyles.LIGHT[style]), style));
            RegistryObject<Item> it = ITEMS.register(GraveStyles.KEYS[i], () -> new StyleItem(b.get(), new Item.Properties()));
            Graves.STYLE_BLOCKS.add(b::get);
            Graves.STYLE_ITEMS.add(it::get);
        }
        TOMBSTONE_BE = BES.register("tombstone", () -> BlockEntityType.Builder.of(() -> new com.alexgodly.graves.TombstoneBlockEntity(null),
                Graves.STYLE_BLOCKS.stream().map(java.util.function.Supplier::get).toArray(net.minecraft.world.level.block.Block[]::new)).build(null));
        Graves.TOMBSTONE_BE = TOMBSTONE_BE::get;
        RegistryObject<Item> rg = ITEMS.register("random_grave", Graves::newRandomGrave);
        Graves.RANDOM_GRAVE = rg::get;
        for (int i = 0; i < com.alexgodly.graves.CorpseStyles.COUNT; i++) {
            final int corpse = i;
            RegistryObject<com.alexgodly.graves.CorpseBlock> cb = BLOCKS.register(com.alexgodly.graves.CorpseStyles.KEYS[i],
                    () -> new com.alexgodly.graves.CorpseBlock(BlockBehaviour.Properties.of(Material.WOOL, MaterialColor.WOOL).strength(1.0F, 3.0F)
                            .noOcclusion().sound(SoundType.WOOL).lightLevel(s -> com.alexgodly.graves.CorpseStyles.LIGHT[corpse]), corpse));
            RegistryObject<Item> ci = ITEMS.register(com.alexgodly.graves.CorpseStyles.KEYS[i], () -> new com.alexgodly.graves.CorpseItem(cb.get(), new Item.Properties()));
            Graves.CORPSE_BLOCKS.add(cb::get);
            Graves.CORPSE_ITEMS.add(ci::get);
        }
        java.util.List<RegistryObject<com.alexgodly.graves.SkinCorpseBlock>> skin = new java.util.ArrayList<>();
        for (int i = 0; i < com.alexgodly.graves.SkinCorpseBlock.POSES.length; i++) {
            final int pose = i;
            String key = "skin_corpse_" + com.alexgodly.graves.SkinCorpseBlock.POSES[i];
            RegistryObject<com.alexgodly.graves.SkinCorpseBlock> sb = BLOCKS.register(key, () -> new com.alexgodly.graves.SkinCorpseBlock(
                    BlockBehaviour.Properties.of(Material.WOOL, MaterialColor.WOOL).strength(1.0F, 3.0F).noOcclusion().sound(SoundType.WOOL), pose));
            RegistryObject<Item> si = ITEMS.register(key, () -> new com.alexgodly.graves.SkinCorpseItem(sb.get(), new Item.Properties()));
            skin.add(sb);
            Graves.SKIN_CORPSE_BLOCKS.add(sb::get);
            Graves.SKIN_CORPSE_ITEMS.add(si::get);
            String akey = "alex_corpse_" + com.alexgodly.graves.SkinCorpseBlock.POSES[i];
            RegistryObject<com.alexgodly.graves.SkinCorpseBlock> ab = BLOCKS.register(akey, () -> new com.alexgodly.graves.SkinCorpseBlock(
                    BlockBehaviour.Properties.of(Material.WOOL, MaterialColor.WOOL).strength(1.0F, 3.0F).noOcclusion().sound(SoundType.WOOL), pose, true));
            RegistryObject<Item> ai = ITEMS.register(akey, () -> new com.alexgodly.graves.SkinCorpseItem(ab.get(), new Item.Properties()));
            skin.add(ab);
            Graves.ALEX_CORPSE_BLOCKS.add(ab::get);
            Graves.ALEX_CORPSE_ITEMS.add(ai::get);
        }
        for (int m = 0; m < com.alexgodly.graves.MobCorpseBlock.MOBS.length; m++) {
            if (com.alexgodly.graves.MobCorpseBlock.MOBS[m].equals("bogged")) continue;   // no bogged before 1.21
            for (int i = 0; i < com.alexgodly.graves.SkinCorpseBlock.POSES.length; i++) {
                final int pose = i, mob = m;
                String key = com.alexgodly.graves.MobCorpseBlock.MOBS[m] + "_corpse_" + com.alexgodly.graves.SkinCorpseBlock.POSES[i];
                RegistryObject<com.alexgodly.graves.SkinCorpseBlock> mb = BLOCKS.register(key, () -> new com.alexgodly.graves.MobCorpseBlock(
                        BlockBehaviour.Properties.of(Material.WOOL, MaterialColor.WOOL).strength(1.0F, 3.0F).noOcclusion()
                                .sound(mob < 4 ? SoundType.BONE_BLOCK : SoundType.WOOL), pose, mob));
                RegistryObject<Item> mi = ITEMS.register(key, () -> new ForgeItems.MobCorpse((com.alexgodly.graves.MobCorpseBlock) mb.get(), new Item.Properties()));
                skin.add(mb);
                Graves.MOB_CORPSE_BLOCKS.add(mb::get);
                Graves.MOB_CORPSE_ITEMS.add(mi::get);
            }
        }
        SKIN_BE = BES.register("skin_corpse", () -> BlockEntityType.Builder.of(() -> new com.alexgodly.graves.SkinCorpseBlockEntity(null),
                skin.stream().map(RegistryObject::get).toArray(net.minecraft.world.level.block.Block[]::new)).build(null));
        java.util.List<RegistryObject<com.alexgodly.graves.CoffinBlock>> coffinBlocks = new java.util.ArrayList<>();
        for (int i = 0; i < com.alexgodly.graves.CoffinStyles.COUNT; i++) {
            final int c = i;
            RegistryObject<com.alexgodly.graves.CoffinBlock> cb = BLOCKS.register(com.alexgodly.graves.CoffinStyles.KEYS[i],
                    () -> new com.alexgodly.graves.CoffinBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.WOOD).strength(2.0F, 3.0F)
                            .noOcclusion().sound(SoundType.WOOD).lightLevel(s -> com.alexgodly.graves.CoffinStyles.LIGHT[c]), c));
            RegistryObject<Item> ci = ITEMS.register(com.alexgodly.graves.CoffinStyles.KEYS[i], () -> com.alexgodly.graves.MaterialCoffins.isMaterial(c) ? new ForgeItems.MaterialCoffin(cb.get(), new Item.Properties()) : new com.alexgodly.graves.CoffinItem(cb.get(), new Item.Properties()));
            coffinBlocks.add(cb);
            Graves.COFFIN_BLOCKS.add(cb::get);
            Graves.COFFIN_ITEMS.add(ci::get);
        }
        COFFIN_BE = BES.register("coffin", () -> BlockEntityType.Builder.of(() -> new com.alexgodly.graves.CoffinBlockEntity(null),
                coffinBlocks.stream().map(RegistryObject::get).toArray(net.minecraft.world.level.block.Block[]::new)).build(null));
        RegistryObject<Item> rcof = ITEMS.register("random_coffin", Graves::newRandomCoffin);
        Graves.RANDOM_COFFIN = rcof::get;
        new CreativeModeTab("alexs_graves.coffins") {
            @Override
            public ItemStack makeIcon() {
                return new ItemStack(Graves.COFFIN_ITEMS.get(0).get());
            }

            @Override
            public void fillItemList(net.minecraft.core.NonNullList<ItemStack> list) {
                TabOut out = new TabOut(list);
                    out.accept(Graves.RANDOM_COFFIN.get());
                    for (java.util.function.Supplier<Item> s : Graves.COFFIN_ITEMS) {
                        if (((com.alexgodly.graves.Themed) s.get()).allowed()) out.accept(s.get());
                    }
                }
        };
        for (int i = 0; i < com.alexgodly.graves.DecorStyles.COUNT; i++) {
            final int d = i;
            RegistryObject<com.alexgodly.graves.DecorBlock> db = BLOCKS.register(com.alexgodly.graves.DecorStyles.KEYS[i], () -> {
                BlockBehaviour.Properties dp = BlockBehaviour.Properties.of(Material.STONE, MaterialColor.STONE).strength(1.0F, 3.0F)
                        .noOcclusion().sound(SoundType.STONE).lightLevel(s -> com.alexgodly.graves.DecorStyles.LIGHT[d]);
                if (!com.alexgodly.graves.DecorStyles.SOLID[d]) dp = dp.noCollission();
                return new com.alexgodly.graves.DecorBlock(dp, d);
            });
            RegistryObject<Item> di = ITEMS.register(com.alexgodly.graves.DecorStyles.KEYS[i], () -> new com.alexgodly.graves.DecorItem(db.get(), new Item.Properties()));
            Graves.DECOR_BLOCKS.add(db::get);
            Graves.DECOR_ITEMS.add(di::get);
        }
        RegistryObject<Item> rdec = ITEMS.register("random_decor", Graves::newRandomDecor);
        Graves.RANDOM_DECOR = rdec::get;
        new CreativeModeTab("alexs_graves.decor") {
            @Override
            public ItemStack makeIcon() {
                return new ItemStack(Graves.DECOR_ITEMS.get(0).get());
            }

            @Override
            public void fillItemList(net.minecraft.core.NonNullList<ItemStack> list) {
                TabOut out = new TabOut(list);
                    out.accept(Graves.RANDOM_DECOR.get());
                    for (java.util.function.Supplier<Item> s : Graves.DECOR_ITEMS) {
                        if (((com.alexgodly.graves.Themed) s.get()).allowed()) out.accept(s.get());
                    }
                }
        };
        RegistryObject<Item> rc = ITEMS.register("random_corpse", Graves::newRandomCorpse);
        Graves.RANDOM_CORPSE = rc::get;
        new CreativeModeTab("alexs_graves.corpses") {
            @Override
            public ItemStack makeIcon() {
                return new ItemStack(Graves.CORPSE_ITEMS.get(0).get());
            }

            @Override
            public void fillItemList(net.minecraft.core.NonNullList<ItemStack> list) {
                TabOut out = new TabOut(list);
                    out.accept(Graves.RANDOM_CORPSE.get());
                    for (int i = 0; i < Graves.SKIN_CORPSE_ITEMS.size(); i++) {
                        out.accept(Graves.SKIN_CORPSE_ITEMS.get(i).get());
                        out.accept(com.alexgodly.graves.SkinCorpseBlock.babyStack(Graves.SKIN_CORPSE_ITEMS.get(i).get()));
                        out.accept(Graves.ALEX_CORPSE_ITEMS.get(i).get());
                        out.accept(com.alexgodly.graves.SkinCorpseBlock.babyStack(Graves.ALEX_CORPSE_ITEMS.get(i).get()));
                    }
                    for (java.util.function.Supplier<Item> s : Graves.MOB_CORPSE_ITEMS) {
                        out.accept(s.get());
                        int mob = ((com.alexgodly.graves.MobCorpseBlock) ((net.minecraft.world.item.BlockItem) s.get()).getBlock()).mob;
                        if (com.alexgodly.graves.MobCorpseBlock.hasBaby(mob)) out.accept(com.alexgodly.graves.SkinCorpseBlock.babyStack(s.get()));
                    }
                    for (java.util.function.Supplier<Item> s : Graves.CORPSE_ITEMS) {
                        if (((com.alexgodly.graves.Themed) s.get()).allowed()) out.accept(s.get());
                    }
                }
        };
        new CreativeModeTab("alexs_graves") {
            @Override
            public ItemStack makeIcon() {
                return new ItemStack(Graves.STYLE_ITEMS.get(1).get());
            }

            @Override
            public void fillItemList(net.minecraft.core.NonNullList<ItemStack> list) {
                TabOut out = new TabOut(list);
                    out.accept(Graves.RANDOM_GRAVE.get());
                    for (int i = 0; i < Graves.STYLE_ITEMS.size(); i++) {
                        if (com.alexgodly.graves.StylePicker.allowed(i)) out.accept(Graves.STYLE_ITEMS.get(i).get());
                    }
                }
        };
    }

    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new net.minecraft.resources.ResourceLocation(Graves.MODID, "main"),
            () -> "1", "1"::equals, "1"::equals);

    public GravesForge() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        Graves.init(FMLPaths.CONFIGDIR.get());
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BES.register(bus);
        MENUS.register(bus);
        SERIALIZERS.register(bus);
        Graves.MATERIAL_COFFIN_RECIPE = MATERIAL_COFFIN::get;
        Graves.GRAVE_BLOCK = GRAVE::get;
        Graves.CORPSE_GRAVE_BLOCK = CORPSE_GRAVE::get;
        Graves.GRAVE_BE = GRAVE_BE::get;
        Graves.SKIN_CORPSE_BE = SKIN_BE::get;
        Graves.BIG_COFFIN_MENU = BIG_COFFIN::get;
        Graves.COFFIN_BE = COFFIN_BE::get;
        Graves.SEALED_GRAVE = SEALED::get;
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> GravesCommands.register(e.getDispatcher()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) GraveManager.tick(net.minecraftforge.fml.server.ServerLifecycleHooks.getCurrentServer());
        });
        CHANNEL.messageBuilder(Payloads.Action.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Payloads.Action::write).decoder(Payloads.Action::read)
                .consumer((p, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                    ServerPlayer sp = ctx.get().getSender();
                    if (sp != null) ServerNet.handle(sp, p);
                    });
                    ctx.get().setPacketHandled(true);
                }).add();
        CHANNEL.messageBuilder(Payloads.Menu.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Payloads.Menu::write).decoder(Payloads.Menu::read)
                .consumer((p, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientNet.onMenu(p));
                    });
                    ctx.get().setPacketHandled(true);
                }).add();
        CHANNEL.messageBuilder(Payloads.View.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Payloads.View::write).decoder(Payloads.View::read)
                .consumer((p, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientNet.onView(p));
                    });
                    ctx.get().setPacketHandled(true);
                }).add();
        Payloads.toClient = (p, pl) -> CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), pl);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            GravesForgeClient.init(bus);
        }
    }

    private record TabOut(java.util.List<ItemStack> list) {
        void accept(net.minecraft.world.level.ItemLike i) { list.add(new ItemStack(i)); }
        void accept(ItemStack s) { list.add(s); }
    }
}
