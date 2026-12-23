package com.alexgodly.graves.neoforge;

import com.alexgodly.graves.Graves;
import com.alexgodly.graves.client.ClientNet;
import com.alexgodly.graves.client.GraveRenderer;
import com.alexgodly.graves.client.GravesSettingsScreen;
import com.alexgodly.graves.net.Payloads;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.neoforge.client.ConfigScreenHandler;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.TickEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only setup, kept in its own class so servers never load it. */
final class GravesNeoForgeClient {
    private GravesNeoForgeClient() {}

    static void init(IEventBus bus) {
        Payloads.toServer = pl -> net.neoforged.neoforge.network.PacketDistributor.SERVER.noArg().send(new GravesNeoForge.Wire(pl));
        Graves.openTombstoneEditor = ClientNet::openTombstone;
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerBlockEntityRenderer(GravesNeoForge.GRAVE_BE.get(), GraveRenderer::new);
            e.registerBlockEntityRenderer(GravesNeoForge.TOMBSTONE_BE.get(), com.alexgodly.graves.client.TombstoneRenderer::new);
            e.registerBlockEntityRenderer(GravesNeoForge.SKIN_BE.get(), com.alexgodly.graves.client.SkinCorpseRenderer::new);
            e.registerBlockEntityRenderer(GravesNeoForge.COFFIN_BE.get(), com.alexgodly.graves.client.MaterialCoffinRenderer::new);
        });
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(ClientNet.MENU_KEY));
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() ->
                net.minecraft.client.gui.screens.MenuScreens.register(GravesNeoForge.BIG_COFFIN.get(), com.alexgodly.graves.client.BigCoffinScreen::new)));
        bus.addListener((AddPackFindersEvent e) -> {
            if (e.getPackType() != PackType.CLIENT_RESOURCES) return;
            var path = ModList.get().getModFileById(Graves.MODID).getFile().findResource("resourcepacks/classic_flat");
            Pack pack = Pack.readMetaAndCreate("alexs_graves:classic_flat", Component.literal("Alex's Graves: Classic Flat Models"), false,
                    new PathPackResources.PathResourcesSupplier(path, false), PackType.CLIENT_RESOURCES, Pack.Position.TOP, PackSource.BUILT_IN);
            if (pack != null) e.addRepositorySource(c -> c.accept(pack));
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> com.alexgodly.graves.client.CoffinRest.render(e.getGuiGraphics(), e.getPartialTick()));
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post e) -> com.alexgodly.graves.client.CoffinRest.afterInit(e.getScreen()));
        NeoForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) ClientNet.tick();
        });
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> GravesSettingsScreen.local(parent)));
    }
}
