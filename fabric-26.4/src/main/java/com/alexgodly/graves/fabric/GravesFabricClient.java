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
        renderer("grave", GraveRenderer::new);
        renderer("tombstone", TombstoneRenderer::new);
        renderer("skin_corpse", SkinCorpseRenderer::new);
        screen("big_coffin", BigCoffinScreen::new);
        Graves.openTombstoneEditor = ClientNet::openTombstone;
        ClientPlayNetworking.registerGlobalReceiver(Payloads.Menu.TYPE, (p, ctx) -> ctx.client().execute(() -> ClientNet.onMenu(p)));
        ClientPlayNetworking.registerGlobalReceiver(Payloads.View.TYPE, (p, ctx) -> ctx.client().execute(() -> ClientNet.onView(p)));
        Payloads.toServer = ClientPlayNetworking::send;
        KeyMappingHelper.registerKeyMapping(ClientNet.MENU_KEY);
        ClientTickEvents.END_CLIENT_TICK.register(c -> ClientNet.tick());
    }

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity, S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState>
            void renderer(String path, net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> p) {
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, id(path), p);
    }

    private static <T extends net.minecraft.world.inventory.AbstractContainerMenu, U extends net.minecraft.client.gui.screens.Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<T>>
            void screen(String path, net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<T, U> c) {
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, id(path), c);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Graves.MODID, path);
    }
}
