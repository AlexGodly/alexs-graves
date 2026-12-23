package com.alexgodly.graves.forge;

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
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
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
        Payloads.toServer = pl -> GravesForge.CHANNEL.send(pl, net.minecraftforge.network.PacketDistributor.SERVER.noArg());
        Graves.openTombstoneEditor = ClientNet::openTombstone;
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerBlockEntityRenderer(GravesForge.GRAVE_BE.get(), GraveRenderer::new);
            e.registerBlockEntityRenderer(GravesForge.TOMBSTONE_BE.get(), com.alexgodly.graves.client.TombstoneRenderer::new);
            e.registerBlockEntityRenderer(GravesForge.SKIN_BE.get(), com.alexgodly.graves.client.SkinCorpseRenderer::new);
            e.registerBlockEntityRenderer(GravesForge.COFFIN_BE.get(), com.alexgodly.graves.client.MaterialCoffinRenderer::new);
        });
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(ClientNet.MENU_KEY));
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() ->
                net.minecraft.client.gui.screens.MenuScreens.register(GravesForge.BIG_COFFIN.get(), com.alexgodly.graves.client.BigCoffinScreen::new)));
        bus.addListener((AddPackFindersEvent e) -> {
            if (e.getPackType() != PackType.CLIENT_RESOURCES) return;
            var path = ModList.get().getModFileById(Graves.MODID).getFile().findResource("resourcepacks/classic_flat");
            Pack pack = Pack.readMetaAndCreate(new net.minecraft.server.packs.PackLocationInfo("alexs_graves:classic_flat",
                            Component.literal("Alex's Graves: Classic Flat Models"), PackSource.BUILT_IN, java.util.Optional.empty()),
                    new PathPackResources.PathResourcesSupplier(path), PackType.CLIENT_RESOURCES,
                    new net.minecraft.server.packs.PackSelectionConfig(false, Pack.Position.TOP, false));
            if (pack != null) e.addRepositorySource(c -> c.accept(pack));
        });
        bus.addListener((net.minecraftforge.client.event.AddGuiOverlayLayersEvent e) -> e.getLayeredDraw().add(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Graves.MODID, "coffin_rest"),
                (g, dt) -> com.alexgodly.graves.client.CoffinRest.render(g, dt.getGameTimeDeltaPartialTick(false))));
        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Init.Post e) -> com.alexgodly.graves.client.CoffinRest.afterInit(e.getScreen()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) ClientNet.tick();
        });
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> GravesSettingsScreen.local(parent)));
    }
}
