package com.alexgodly.graves.fabric;

import com.alexgodly.graves.Content;
import com.alexgodly.graves.GraveManager;
import com.alexgodly.graves.Graves;
import com.alexgodly.graves.GravesCommands;
import com.alexgodly.graves.net.Payloads;
import com.alexgodly.graves.net.ServerNet;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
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
        Content.TYPES = new Content.TypeMaker() {
            @Override
            public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityType<T> make(
                    java.util.function.BiFunction<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, T> make,
                    java.util.Set<net.minecraft.world.level.block.Block> blocks) {
                return net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.<T>create(make::apply,
                        blocks.toArray(new net.minecraft.world.level.block.Block[0])).build();
            }
        };
        Content.blocks(r);
        Content.items(r);
        Content.blockEntities(r);
        Content.menus(r);
        Content.recipeSerializers(r);
        Content.tabs(r, FabricItemGroup::builder);
        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> GravesCommands.register(d));
        ServerTickEvents.END_SERVER_TICK.register(GraveManager::tick);
        PayloadTypeRegistry.playC2S().register(Payloads.Action.TYPE, Payloads.Action.CODEC);
        PayloadTypeRegistry.playS2C().register(Payloads.Menu.TYPE, Payloads.Menu.CODEC);
        PayloadTypeRegistry.playS2C().register(Payloads.View.TYPE, Payloads.View.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Payloads.Action.TYPE, (payload, ctx) -> ctx.server().execute(() -> ServerNet.handle(ctx.player(), payload)));
        Payloads.toClient = ServerPlayNetworking::send;
    }
}
