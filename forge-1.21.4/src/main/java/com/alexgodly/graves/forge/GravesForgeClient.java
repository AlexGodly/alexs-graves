package com.alexgodly.graves.forge;

import com.alexgodly.graves.Content;
import com.alexgodly.graves.Graves;
import com.alexgodly.graves.client.BigCoffinScreen;
import com.alexgodly.graves.client.ClientNet;
import com.alexgodly.graves.client.CoffinRest;
import com.alexgodly.graves.client.GraveRenderer;
import com.alexgodly.graves.client.GravesSettingsScreen;
import com.alexgodly.graves.client.SkinCorpseRenderer;
import com.alexgodly.graves.client.TombstoneRenderer;
import com.alexgodly.graves.net.Payloads;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.RegisterEvent;

import java.util.Optional;

final class GravesForgeClient {
    private GravesForgeClient() {}

    static void init(FMLJavaModLoadingContext context) {
        Payloads.toServer = payload -> GravesForge.CHANNEL.send(payload, PacketDistributor.SERVER.noArg());
        Graves.openTombstoneEditor = ClientNet::openTombstone;
        context.getModEventBus().addListener((net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerBlockEntityRenderer(Graves.GRAVE_BE.get(), GraveRenderer::new);
            e.registerBlockEntityRenderer(Graves.TOMBSTONE_BE.get(), TombstoneRenderer::new);
            e.registerBlockEntityRenderer(Graves.SKIN_CORPSE_BE.get(), SkinCorpseRenderer::new);
        });
        context.getModEventBus().addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) ->
                e.enqueueWork(() -> MenuScreens.register(Graves.BIG_COFFIN_MENU.get(), BigCoffinScreen::new)));
        context.getModEventBus().addListener((AddGuiOverlayLayersEvent e) -> e.getLayeredDraw().add(Content.id("coffin_rest"),
                (g, dt) -> CoffinRest.render(g, dt.getGameTimeDeltaPartialTick(false))));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Init.Post e) -> CoffinRest.afterInit(e.getScreen()));
        context.getModEventBus().addListener((AddPackFindersEvent e) -> {
            if (e.getPackType() != PackType.CLIENT_RESOURCES) return;
            var path = context.getContainer().getModInfo().getOwningFile().getFile().findResource("resourcepacks/classic_flat");
            PackLocationInfo info = new PackLocationInfo("alexs_graves:classic_flat", Component.literal("Alex's Graves: Classic Flat Models"),
                    PackSource.BUILT_IN, Optional.empty());
            Pack pack = Pack.readMetaAndCreate(info, new PathPackResources.PathResourcesSupplier(path), PackType.CLIENT_RESOURCES,
                    new PackSelectionConfig(false, Pack.Position.TOP, false));
            if (pack != null) e.addRepositorySource(c -> c.accept(pack));
        });
        context.getModEventBus().addListener((RegisterKeyMappingsEvent e) -> e.register(ClientNet.MENU_KEY));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent.Post e) -> ClientNet.tick());
        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> GravesSettingsScreen.local(parent)));
    }
}
