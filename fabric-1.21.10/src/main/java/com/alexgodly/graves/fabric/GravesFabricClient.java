package com.alexgodly.graves.fabric;

import com.alexgodly.graves.Graves;
import com.alexgodly.graves.client.BigCoffinScreen;
import com.alexgodly.graves.client.ClientNet;
import com.alexgodly.graves.client.CoffinRest;
import com.alexgodly.graves.client.GraveRenderer;
import com.alexgodly.graves.client.SkinCorpseRenderer;
import com.alexgodly.graves.client.TombstoneRenderer;
import com.alexgodly.graves.net.Payloads;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class GravesFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ResourceManagerHelper.registerBuiltinResourcePack(ResourceLocation.fromNamespaceAndPath(Graves.MODID, "classic_flat"),
                FabricLoader.getInstance().getModContainer(Graves.MODID).orElseThrow(),
                Component.literal("Alex's Graves: Classic Flat Models"), ResourcePackActivationType.NORMAL);
        HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath(Graves.MODID, "coffin_rest"),
                (g, dt) -> CoffinRest.render(g, dt.getGameTimeDeltaPartialTick(false)));
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> CoffinRest.afterInit(screen));
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(Graves.GRAVE_BE.get(), GraveRenderer::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(Graves.TOMBSTONE_BE.get(), TombstoneRenderer::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(Graves.SKIN_CORPSE_BE.get(), SkinCorpseRenderer::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Graves.BIG_COFFIN_MENU.get(), BigCoffinScreen::new);
        Graves.openTombstoneEditor = ClientNet::openTombstone;
        ClientPlayNetworking.registerGlobalReceiver(Payloads.Menu.TYPE, (p, ctx) -> ctx.client().execute(() -> ClientNet.onMenu(p)));
        ClientPlayNetworking.registerGlobalReceiver(Payloads.View.TYPE, (p, ctx) -> ctx.client().execute(() -> ClientNet.onView(p)));
        Payloads.toServer = ClientPlayNetworking::send;
        KeyBindingHelper.registerKeyBinding(ClientNet.MENU_KEY);
        ClientTickEvents.END_CLIENT_TICK.register(c -> ClientNet.tick());
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Graves.MODID, path);
    }
}
