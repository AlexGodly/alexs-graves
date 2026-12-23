package com.alexgodly.graves.neoforge;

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

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.api.distmarker.Dist;
import com.alexgodly.graves.client.ClientNet;
import com.alexgodly.graves.client.GravesSettingsScreen;
import com.alexgodly.graves.net.Payloads;
import com.alexgodly.graves.net.ServerNet;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Graves.MODID)
public class GravesNeoForge {
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Graves.MODID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Graves.MODID);
    static final DeferredRegister<BlockEntityType<?>> BES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Graves.MODID);

    static final DeferredBlock<Block> GRAVE = BLOCKS.register("grave", () -> new GraveBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
            .pushReaction(PushReaction.BLOCK).sound(SoundType.STONE)
            .lightLevel(s -> GraveStyles.LIGHT[s.getValue(GraveBlock.STYLE)])));
    static final DeferredBlock<Block> CORPSE_GRAVE = BLOCKS.register("corpse_grave", () -> new CorpseGraveBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
            .pushReaction(PushReaction.BLOCK).sound(SoundType.STONE)));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GraveBlockEntity>> GRAVE_BE = BES.register("grave",
            () -> BlockEntityType.Builder.of(GraveBlockEntity::new, GRAVE.get(), CORPSE_GRAVE.get()).build(null));
    static final DeferredItem<Item> SEALED = ITEMS.register("sealed_grave", () -> new SealedGraveItem(new Item.Properties().stacksTo(1).fireResistant()));
    static DeferredHolder<BlockEntityType<?>, BlockEntityType<com.alexgodly.graves.SkinCorpseBlockEntity>> SKIN_BE;
    static DeferredHolder<BlockEntityType<?>, BlockEntityType<com.alexgodly.graves.TombstoneBlockEntity>> TOMBSTONE_BE;
    static DeferredHolder<BlockEntityType<?>, BlockEntityType<com.alexgodly.graves.CoffinBlockEntity>> COFFIN_BE;
    static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Graves.MODID);
    static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<com.alexgodly.graves.BigCoffinMenu>> BIG_COFFIN =
            MENUS.register("big_coffin", () -> new net.minecraft.world.inventory.MenuType<>(com.alexgodly.graves.BigCoffinMenu::new,
                    net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Graves.MODID);
    static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Graves.MODID);
    static final DeferredHolder<net.minecraft.world.item.crafting.RecipeSerializer<?>, net.minecraft.world.item.crafting.RecipeSerializer<com.alexgodly.graves.MaterialCoffinRecipe>>
            MATERIAL_COFFIN = SERIALIZERS.register("material_coffin", Graves::newMaterialCoffinSerializer);

    static {
        for (int i = 0; i < GraveStyles.COUNT; i++) {
            final int style = i;
            DeferredBlock<StyleBlock> b = BLOCKS.register(GraveStyles.KEYS[i], () -> new StyleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE).strength(1.5F, 6.0F).noOcclusion().sound(SoundType.STONE)
                    .lightLevel(s -> GraveStyles.LIGHT[style]), style));
            DeferredItem<Item> it = ITEMS.register(GraveStyles.KEYS[i], () -> new StyleItem(b.get(), new Item.Properties()));
            Graves.STYLE_BLOCKS.add(b::get);
            Graves.STYLE_ITEMS.add(it::get);
        }
        TOMBSTONE_BE = BES.register("tombstone", () -> BlockEntityType.Builder.of(com.alexgodly.graves.TombstoneBlockEntity::new,
                Graves.STYLE_BLOCKS.stream().map(java.util.function.Supplier::get).toArray(net.minecraft.world.level.block.Block[]::new)).build(null));
        Graves.TOMBSTONE_BE = TOMBSTONE_BE::get;
        DeferredItem<Item> rg = ITEMS.register("random_grave", Graves::newRandomGrave);
        Graves.RANDOM_GRAVE = rg::get;
        for (int i = 0; i < com.alexgodly.graves.CorpseStyles.COUNT; i++) {
            final int corpse = i;
            DeferredBlock<com.alexgodly.graves.CorpseBlock> cb = BLOCKS.register(com.alexgodly.graves.CorpseStyles.KEYS[i],
                    () -> new com.alexgodly.graves.CorpseBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(1.0F, 3.0F)
                            .noOcclusion().sound(SoundType.WOOL).lightLevel(s -> com.alexgodly.graves.CorpseStyles.LIGHT[corpse]), corpse));
            DeferredItem<Item> ci = ITEMS.register(com.alexgodly.graves.CorpseStyles.KEYS[i], () -> new com.alexgodly.graves.CorpseItem(cb.get(), new Item.Properties()));
            Graves.CORPSE_BLOCKS.add(cb::get);
            Graves.CORPSE_ITEMS.add(ci::get);
        }
        java.util.List<DeferredBlock<com.alexgodly.graves.SkinCorpseBlock>> skin = new java.util.ArrayList<>();
        for (int i = 0; i < com.alexgodly.graves.SkinCorpseBlock.POSES.length; i++) {
            final int pose = i;
            String key = "skin_corpse_" + com.alexgodly.graves.SkinCorpseBlock.POSES[i];
            DeferredBlock<com.alexgodly.graves.SkinCorpseBlock> sb = BLOCKS.register(key, () -> new com.alexgodly.graves.SkinCorpseBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(1.0F, 3.0F).noOcclusion().sound(SoundType.WOOL), pose));
            DeferredItem<Item> si = ITEMS.register(key, () -> new com.alexgodly.graves.SkinCorpseItem(sb.get(), new Item.Properties()));
            skin.add(sb);
            Graves.SKIN_CORPSE_BLOCKS.add(sb::get);
            Graves.SKIN_CORPSE_ITEMS.add(si::get);
            String akey = "alex_corpse_" + com.alexgodly.graves.SkinCorpseBlock.POSES[i];
            DeferredBlock<com.alexgodly.graves.SkinCorpseBlock> ab = BLOCKS.register(akey, () -> new com.alexgodly.graves.SkinCorpseBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(1.0F, 3.0F).noOcclusion().sound(SoundType.WOOL), pose, true));
            DeferredItem<Item> ai = ITEMS.register(akey, () -> new com.alexgodly.graves.SkinCorpseItem(ab.get(), new Item.Properties()));
            skin.add(ab);
            Graves.ALEX_CORPSE_BLOCKS.add(ab::get);
            Graves.ALEX_CORPSE_ITEMS.add(ai::get);
        }
        for (int m = 0; m < com.alexgodly.graves.MobCorpseBlock.MOBS.length; m++) {
            for (int i = 0; i < com.alexgodly.graves.SkinCorpseBlock.POSES.length; i++) {
                final int pose = i, mob = m;
                String key = com.alexgodly.graves.MobCorpseBlock.MOBS[m] + "_corpse_" + com.alexgodly.graves.SkinCorpseBlock.POSES[i];
                DeferredBlock<com.alexgodly.graves.SkinCorpseBlock> mb = BLOCKS.register(key, () -> new com.alexgodly.graves.MobCorpseBlock(
                        BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(1.0F, 3.0F).noOcclusion()
                                .sound(mob < 4 ? SoundType.BONE_BLOCK : SoundType.WOOL), pose, mob));
                DeferredItem<Item> mi = ITEMS.register(key, () -> new com.alexgodly.graves.MobCorpseItem((com.alexgodly.graves.MobCorpseBlock) mb.get(), new Item.Properties()));
                skin.add(mb);
                Graves.MOB_CORPSE_BLOCKS.add(mb::get);
                Graves.MOB_CORPSE_ITEMS.add(mi::get);
            }
        }
        SKIN_BE = BES.register("skin_corpse", () -> BlockEntityType.Builder.of(com.alexgodly.graves.SkinCorpseBlockEntity::new,
                skin.stream().map(DeferredBlock::get).toArray(net.minecraft.world.level.block.Block[]::new)).build(null));
        java.util.List<DeferredBlock<com.alexgodly.graves.CoffinBlock>> coffinBlocks = new java.util.ArrayList<>();
        for (int i = 0; i < com.alexgodly.graves.CoffinStyles.COUNT; i++) {
            final int c = i;
            DeferredBlock<com.alexgodly.graves.CoffinBlock> cb = BLOCKS.register(com.alexgodly.graves.CoffinStyles.KEYS[i],
                    () -> new com.alexgodly.graves.CoffinBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F)
                            .noOcclusion().sound(SoundType.WOOD).lightLevel(s -> com.alexgodly.graves.CoffinStyles.LIGHT[c]), c));
            DeferredItem<Item> ci = ITEMS.register(com.alexgodly.graves.CoffinStyles.KEYS[i], () -> new com.alexgodly.graves.CoffinItem(cb.get(), new Item.Properties()));
            coffinBlocks.add(cb);
            Graves.COFFIN_BLOCKS.add(cb::get);
            Graves.COFFIN_ITEMS.add(ci::get);
        }
        COFFIN_BE = BES.register("coffin", () -> BlockEntityType.Builder.of(com.alexgodly.graves.CoffinBlockEntity::new,
                coffinBlocks.stream().map(DeferredBlock::get).toArray(net.minecraft.world.level.block.Block[]::new)).build(null));
        DeferredItem<Item> rcof = ITEMS.register("random_coffin", Graves::newRandomCoffin);
        Graves.RANDOM_COFFIN = rcof::get;
        TABS.register("coffins", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.alexs_graves.coffins"))
                .icon(() -> new ItemStack(Graves.COFFIN_ITEMS.get(0).get()))
                .withTabsBefore(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Graves.MODID, "corpses"))
                .displayItems((params, out) -> {
                    out.accept(Graves.RANDOM_COFFIN.get());
                    for (var s : Graves.COFFIN_ITEMS) {
                        if (((com.alexgodly.graves.Themed) s.get()).allowed()) out.accept(s.get());
                    }
                })
                .build());
        for (int i = 0; i < com.alexgodly.graves.DecorStyles.COUNT; i++) {
            final int d = i;
            DeferredBlock<com.alexgodly.graves.DecorBlock> db = BLOCKS.register(com.alexgodly.graves.DecorStyles.KEYS[i], () -> {
                BlockBehaviour.Properties dp = BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.0F, 3.0F)
                        .noOcclusion().sound(SoundType.STONE).lightLevel(s -> com.alexgodly.graves.DecorStyles.LIGHT[d]);
                if (!com.alexgodly.graves.DecorStyles.SOLID[d]) dp = dp.noCollission();
                return new com.alexgodly.graves.DecorBlock(dp, d);
            });
            DeferredItem<Item> di = ITEMS.register(com.alexgodly.graves.DecorStyles.KEYS[i], () -> new com.alexgodly.graves.DecorItem(db.get(), new Item.Properties()));
            Graves.DECOR_BLOCKS.add(db::get);
            Graves.DECOR_ITEMS.add(di::get);
        }
        DeferredItem<Item> rdec = ITEMS.register("random_decor", Graves::newRandomDecor);
        Graves.RANDOM_DECOR = rdec::get;
        TABS.register("decor", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.alexs_graves.decor"))
                .icon(() -> new ItemStack(Graves.DECOR_ITEMS.get(0).get()))
                .withTabsBefore(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Graves.MODID, "coffins"))
                .displayItems((params, out) -> {
                    out.accept(Graves.RANDOM_DECOR.get());
                    for (var s : Graves.DECOR_ITEMS) {
                        if (((com.alexgodly.graves.Themed) s.get()).allowed()) out.accept(s.get());
                    }
                })
                .build());
        DeferredItem<Item> rc = ITEMS.register("random_corpse", Graves::newRandomCorpse);
        Graves.RANDOM_CORPSE = rc::get;
        TABS.register("corpses", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.alexs_graves.corpses"))
                .icon(() -> new ItemStack(Graves.CORPSE_ITEMS.get(0).get()))
                .withTabsBefore(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Graves.MODID, "main"))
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
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.alexs_graves"))
                .icon(() -> new ItemStack(Graves.STYLE_ITEMS.get(1).get()))
                .displayItems((params, out) -> {
                    out.accept(Graves.RANDOM_GRAVE.get());
                    for (int i = 0; i < Graves.STYLE_ITEMS.size(); i++) {
                        if (com.alexgodly.graves.StylePicker.allowed(i)) out.accept(Graves.STYLE_ITEMS.get(i).get());
                    }
                })
                .build());
    }

    public GravesNeoForge(IEventBus bus, ModContainer container) {
        Graves.init(FMLPaths.CONFIGDIR.get());
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        SERIALIZERS.register(bus);
        Graves.MATERIAL_COFFIN_RECIPE = MATERIAL_COFFIN::get;
        Graves.GRAVE_BLOCK = GRAVE::get;
        Graves.CORPSE_GRAVE_BLOCK = CORPSE_GRAVE::get;
        Graves.GRAVE_BE = GRAVE_BE::get;
        Graves.SKIN_CORPSE_BE = SKIN_BE::get;
        Graves.BIG_COFFIN_MENU = BIG_COFFIN::get;
        Graves.COFFIN_BE = COFFIN_BE::get;
        Graves.SEALED_GRAVE = SEALED::get;
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> GravesCommands.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> GraveManager.tick(e.getServer()));
        Payloads.toClient = (p, pl) -> PacketDistributor.sendToPlayer(p, pl);
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToServer(Payloads.Action.TYPE, Payloads.Action.CODEC,
                    (payload, ctx) -> ctx.enqueueWork(() -> ServerNet.handle((ServerPlayer) ctx.player(), payload)));
            r.playToClient(Payloads.Menu.TYPE, Payloads.Menu.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> ClientNet.onMenu(payload)));
            r.playToClient(Payloads.View.TYPE, Payloads.View.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> ClientNet.onView(payload)));
        });
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Client.init(bus, container);
        }
    }

    /** Client-only setup, kept in its own class so servers never load it. */
    static final class Client {
        static void init(IEventBus bus, ModContainer container) {
            Payloads.toServer = pl -> PacketDistributor.sendToServer(pl);
            bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(GRAVE_BE.get(), GraveRenderer::new));
            bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(TOMBSTONE_BE.get(), com.alexgodly.graves.client.TombstoneRenderer::new));
            Graves.openTombstoneEditor = ClientNet::openTombstone;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderGuiEvent.Post e) ->
                    com.alexgodly.graves.client.CoffinRest.render(e.getGuiGraphics(), e.getPartialTick().getGameTimeDeltaPartialTick(false)));
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ScreenEvent.Init.Post e) ->
                    com.alexgodly.graves.client.CoffinRest.afterInit(e.getScreen()));
            bus.addListener((net.neoforged.neoforge.event.AddPackFindersEvent e) -> e.addPackFinders(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Graves.MODID, "resourcepacks/classic_flat"),
                    net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                    Component.literal("Alex's Graves: Classic Flat Models"),
                    net.minecraft.server.packs.repository.PackSource.BUILT_IN, false,
                    net.minecraft.server.packs.repository.Pack.Position.TOP));
            bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(SKIN_BE.get(), com.alexgodly.graves.client.SkinCorpseRenderer::new));
            bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(COFFIN_BE.get(), com.alexgodly.graves.client.MaterialCoffinRenderer::new));
            bus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) -> {
                net.neoforged.neoforge.client.extensions.common.IClientItemExtensions ext = new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
                    private net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer r;

                    @Override
                    public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                        if (r == null) {
                            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                            r = new net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels()) {
                                @Override
                                public void renderByItem(ItemStack stack, net.minecraft.world.item.ItemDisplayContext ctx, com.mojang.blaze3d.vertex.PoseStack ps,
                                                         net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay) {
                                    com.alexgodly.graves.client.MaterialCoffinRenderer.renderItem(stack, ps, buffers, light, overlay);
                                }
                            };
                        }
                        return r;
                    }
                };
                for (int i = 0; i < com.alexgodly.graves.CoffinStyles.COUNT; i++) {
                    if (com.alexgodly.graves.MaterialCoffins.isMaterial(i)) e.registerItem(ext, Graves.COFFIN_ITEMS.get(i).get());
                }
                net.neoforged.neoforge.client.extensions.common.IClientItemExtensions mobExt = new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
                    private net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer r;

                    @Override
                    public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                        if (r == null) {
                            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                            r = new net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels()) {
                                @Override
                                public void renderByItem(ItemStack stack, net.minecraft.world.item.ItemDisplayContext ctx, com.mojang.blaze3d.vertex.PoseStack ps,
                                                         net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay) {
                                    com.alexgodly.graves.client.SkinCorpseRenderer.renderItem(stack, ps, buffers, light, overlay);
                                }
                            };
                        }
                        return r;
                    }
                };
                for (var mi : Graves.MOB_CORPSE_ITEMS) e.registerItem(mobExt, mi.get());
            });
            bus.addListener((RegisterKeyMappingsEvent e) -> e.register(ClientNet.MENU_KEY));
            bus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e) -> e.register(BIG_COFFIN.get(), com.alexgodly.graves.client.BigCoffinScreen::new));
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> ClientNet.tick());
            container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> GravesSettingsScreen.local(parent));
        }
    }
}
