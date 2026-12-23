package com.alexgodly.graves.fabric;

import com.alexgodly.graves.Graves;
import com.alexgodly.graves.client.ClientNet;
import com.alexgodly.graves.client.GraveRenderer;
import com.alexgodly.graves.net.Payloads;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.RenderType;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;

public class GravesFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        net.fabricmc.fabric.api.resource.ResourceManagerHelper.registerBuiltinResourcePack(
                new net.minecraft.resources.ResourceLocation(Graves.MODID, "classic_flat"),
                net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(Graves.MODID).orElseThrow(),
                net.fabricmc.fabric.api.resource.ResourcePackActivationType.NORMAL);
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((g, delta) ->
                com.alexgodly.graves.client.CoffinRest.render(new com.alexgodly.graves.client.GuiGraphics(g), delta));
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, screen, w, h) ->
                com.alexgodly.graves.client.CoffinRest.afterInit(screen));
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(Graves.GRAVE_BE.get(), GraveRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(Graves.TOMBSTONE_BE.get(), com.alexgodly.graves.client.TombstoneRenderer::new);
        Graves.openTombstoneEditor = com.alexgodly.graves.client.ClientNet::openTombstone;
        BlockRenderLayerMap.INSTANCE.putBlock(Graves.GRAVE_BLOCK.get(), RenderType.cutout());
        Graves.STYLE_BLOCKS.forEach(b -> BlockRenderLayerMap.INSTANCE.putBlock(b.get(), RenderType.cutout()));
        Graves.CORPSE_BLOCKS.forEach(b -> BlockRenderLayerMap.INSTANCE.putBlock(b.get(), RenderType.cutout()));
        Graves.COFFIN_BLOCKS.forEach(b -> BlockRenderLayerMap.INSTANCE.putBlock(b.get(), RenderType.cutout()));
        Graves.DECOR_BLOCKS.forEach(b -> BlockRenderLayerMap.INSTANCE.putBlock(b.get(), RenderType.cutout()));
        Graves.SKIN_CORPSE_BLOCKS.forEach(b -> BlockRenderLayerMap.INSTANCE.putBlock(b.get(), RenderType.cutout()));
        Graves.ALEX_CORPSE_BLOCKS.forEach(b -> BlockRenderLayerMap.INSTANCE.putBlock(b.get(), RenderType.cutout()));
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(Graves.SKIN_CORPSE_BE.get(), com.alexgodly.graves.client.SkinCorpseRenderer::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Graves.BIG_COFFIN_MENU.get(), com.alexgodly.graves.client.BigCoffinScreen::new);
        Graves.MOB_CORPSE_BLOCKS.forEach(b -> BlockRenderLayerMap.INSTANCE.putBlock(b.get(), RenderType.cutout()));
        for (var mi : Graves.MOB_CORPSE_ITEMS) {
            net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry.INSTANCE.register(mi.get(),
                    (stack, mode, ps, buffers, light, overlay) -> com.alexgodly.graves.client.SkinCorpseRenderer.renderItem(stack, ps, buffers, light, overlay));
        }
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(Graves.COFFIN_BE.get(), com.alexgodly.graves.client.MaterialCoffinRenderer::new);
        for (int i = 0; i < com.alexgodly.graves.CoffinStyles.COUNT; i++) {
            if (!com.alexgodly.graves.MaterialCoffins.isMaterial(i)) continue;
            net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry.INSTANCE.register(Graves.COFFIN_ITEMS.get(i).get(),
                    (stack, mode, ps, buffers, light, overlay) -> com.alexgodly.graves.client.MaterialCoffinRenderer.renderItem(stack, ps, buffers, light, overlay));
        }
        ClientPlayNetworking.registerGlobalReceiver(Payloads.Menu.ID, (client, handler, buf, sender) -> {
            Payloads.Menu m = Payloads.Menu.read(buf);
            client.execute(() -> ClientNet.onMenu(m));
        });
        ClientPlayNetworking.registerGlobalReceiver(Payloads.View.ID, (client, handler, buf, sender) -> {
            Payloads.View v = Payloads.View.read(buf);
            client.execute(() -> ClientNet.onView(v));
        });
        Payloads.toServer = payload -> {
            net.minecraft.network.FriendlyByteBuf b = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
            payload.write(b);
            ClientPlayNetworking.send(payload.channel(), b);
        };
        KeyBindingHelper.registerKeyBinding(ClientNet.MENU_KEY);
        ClientTickEvents.END_CLIENT_TICK.register(c -> ClientNet.tick());
    }
}
