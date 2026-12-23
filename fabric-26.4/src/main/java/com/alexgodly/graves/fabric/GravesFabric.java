package com.alexgodly.graves.fabric;

import com.alexgodly.graves.Content;
import com.alexgodly.graves.GraveManager;
import com.alexgodly.graves.Graves;
import com.alexgodly.graves.GravesCommands;
import com.alexgodly.graves.net.Payloads;
import com.alexgodly.graves.net.ServerNet;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;

public class GravesFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Graves.init(FabricLoader.getInstance().getConfigDir());
        Content.Reg r = new Content.Reg() {
            @Override
            public <T> T add(Registry<? super T> registry, String path, T value) {
                return Registry.register(registry, Content.id(path), value);
            }
        };
        Content.blocks(r);
        Content.items(r);
        Content.blockEntities(r);
        Content.menus(r);
        Content.recipeSerializers(r);
        Content.tabs(r, FabricCreativeModeTab::builder);
        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> GravesCommands.register(d));
        ServerTickEvents.END_SERVER_TICK.register(GraveManager::tick);
        PayloadTypeRegistry.serverboundPlay().register(Payloads.Action.TYPE, Payloads.Action.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Payloads.Menu.TYPE, Payloads.Menu.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Payloads.View.TYPE, Payloads.View.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Payloads.Action.TYPE, (payload, ctx) -> ctx.server().execute(() -> ServerNet.handle(ctx.player(), payload)));
        Payloads.toClient = ServerPlayNetworking::send;
    }
}
