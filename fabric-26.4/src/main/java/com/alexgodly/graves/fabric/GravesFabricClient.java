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
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class GravesFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath(Graves.MODID, "classic_flat"),
                FabricLoader.getInstance().getModContainer(Graves.MODID).orElseThrow(),
                Component.literal("Alex's Graves: Classic Flat Models"), PackActivationType.NORMAL);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(Graves.MODID, "coffin_rest"),
                g -> CoffinRest.render(g, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)));
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> CoffinRest.afterInit(screen));
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, id("grave"), GraveRenderer::new);
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, id("tombstone"), TombstoneRenderer::new);
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, id("skin_corpse"), SkinCorpseRenderer::new);
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, id("big_coffin"), BigCoffinScreen::new);
        Graves.openTombstoneEditor = ClientNet::openTombstone;
        ClientPlayNetworking.registerGlobalReceiver(Payloads.Menu.TYPE, (p, ctx) -> ctx.client().execute(() -> ClientNet.onMenu(p)));
        ClientPlayNetworking.registerGlobalReceiver(Payloads.View.TYPE, (p, ctx) -> ctx.client().execute(() -> ClientNet.onView(p)));
        Payloads.toServer = ClientPlayNetworking::send;
        KeyMappingHelper.registerKeyMapping(ClientNet.MENU_KEY);
        ClientTickEvents.END_CLIENT_TICK.register(c -> ClientNet.tick());
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Graves.MODID, path);
    }
}
