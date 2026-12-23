package com.alexgodly.graves.forge;

import com.alexgodly.graves.Graves;
import com.alexgodly.graves.client.ClientNet;
import com.alexgodly.graves.client.GraveRenderer;
import com.alexgodly.graves.client.GravesSettingsScreen;
import com.alexgodly.graves.net.Payloads;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.fmlclient.ConfigGuiHandler;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only setup, kept in its own class so servers never load it. */
final class GravesForgeClient {
    private GravesForgeClient() {}

    static void init(IEventBus bus) {
        Payloads.toServer = pl -> GravesForge.CHANNEL.sendToServer(pl);
        Graves.openTombstoneEditor = ClientNet::openTombstone;
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerBlockEntityRenderer(GravesForge.GRAVE_BE.get(), GraveRenderer::new);
            e.registerBlockEntityRenderer(GravesForge.TOMBSTONE_BE.get(), com.alexgodly.graves.client.TombstoneRenderer::new);
            e.registerBlockEntityRenderer(GravesForge.SKIN_BE.get(), com.alexgodly.graves.client.SkinCorpseRenderer::new);
            e.registerBlockEntityRenderer(GravesForge.COFFIN_BE.get(), com.alexgodly.graves.client.MaterialCoffinRenderer::new);
        });
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() ->
                {
                    net.minecraft.client.gui.screens.MenuScreens.register(GravesForge.BIG_COFFIN.get(), com.alexgodly.graves.client.BigCoffinScreen::new);
                    net.minecraftforge.fmlclient.registry.ClientRegistry.registerKeyBinding(ClientNet.MENU_KEY);
                }));
        bus.addListener((AddPackFindersEvent e) -> {
            if (e.getPackType() != PackType.CLIENT_RESOURCES) return;
            var path = ModList.get().getModFileById(Graves.MODID).getFile().findResource("resourcepacks/classic_flat");
            Pack pack = Pack.create("alexs_graves:classic_flat", false,
                    () -> new net.minecraftforge.resource.PathResourcePack("alexs_graves:classic_flat", path),
                    (id, title, req, sup, meta, pos, src, hidden) -> new Pack(id, new net.minecraft.network.chat.TextComponent("Alex's Graves: Classic Flat Models"),
                            req, sup, meta, PackType.CLIENT_RESOURCES, pos, src, hidden),
                    Pack.Position.TOP, PackSource.BUILT_IN);
            if (pack != null) e.addRepositorySource((c, f) -> c.accept(pack));
        });
        MinecraftForge.EVENT_BUS.addListener((RenderGameOverlayEvent.Post e) -> {
            if (e.getType() == RenderGameOverlayEvent.ElementType.ALL)
                com.alexgodly.graves.client.CoffinRest.render(new com.alexgodly.graves.client.GuiGraphics(e.getMatrixStack()), e.getPartialTicks());
        });
        MinecraftForge.EVENT_BUS.addListener((GuiScreenEvent.InitGuiEvent.Post e) -> com.alexgodly.graves.client.CoffinRest.afterInit(e.getGui()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) ClientNet.tick();
        });
        ModLoadingContext.get().registerExtensionPoint(ConfigGuiHandler.ConfigGuiFactory.class,
                () -> new ConfigGuiHandler.ConfigGuiFactory((mc, parent) -> GravesSettingsScreen.local(parent)));
    }
}
