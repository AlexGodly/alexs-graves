package com.alexgodly.graves.neoforge;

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

import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderHudEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(value = Graves.MODID, dist = Dist.CLIENT)
public class GravesNeoForgeClient {
    public GravesNeoForgeClient(IEventBus bus, ModContainer container) {
        Payloads.toServer = ClientPacketDistributor::sendToServer;
        Graves.openTombstoneEditor = ClientNet::openTombstone;
        bus.addListener(RegisterEvent.class, e -> {
            if (e.getRegistryKey().equals(ClientRegistries.BLOCK_ENTITY_RENDERER)) {
                renderer(e, "grave", GraveRenderer::new);
                renderer(e, "tombstone", TombstoneRenderer::new);
                renderer(e, "skin_corpse", SkinCorpseRenderer::new);
            } else if (e.getRegistryKey().equals(ClientRegistries.MENU_SCREEN)) {
                screen(e, "big_coffin", BigCoffinScreen::new);
            }
        });
        NeoForge.EVENT_BUS.addListener(RenderHudEvent.Post.class, e ->
                CoffinRest.render(e.getGuiGraphics(), net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)));
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class, e -> CoffinRest.afterInit(e.getScreen()));
        bus.addListener(AddPackFindersEvent.class, e -> e.addPackFinders(Content.id("resourcepacks/classic_flat"),
                PackType.CLIENT_RESOURCES, Component.literal("Alex's Graves: Classic Flat Models"),
                PackSource.BUILT_IN, false, Pack.Position.TOP));
        bus.addListener(RegisterKeyMappingsEvent.class, e -> e.register(ClientNet.MENU_KEY));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> ClientNet.tick());
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> GravesSettingsScreen.local(parent));
    }

    private static <T extends BlockEntity, S extends BlockEntityRenderState> void renderer(RegisterEvent e, String path, BlockEntityRendererProvider<T, S> p) {
        e.register(ClientRegistries.BLOCK_ENTITY_RENDERER, Content.id(path), () -> p);
    }

    private static <T extends AbstractContainerMenu, U extends Screen & MenuAccess<T>> void screen(RegisterEvent e, String path, MenuScreens.ScreenConstructor<T, U> c) {
        e.register(ClientRegistries.MENU_SCREEN, Content.id(path), () -> c);
    }
}
