package com.alexgodly.graves.fabric;

import com.alexgodly.graves.GraveBlock;
import com.alexgodly.graves.GraveBlockEntity;
import com.alexgodly.graves.GraveManager;
import com.alexgodly.graves.Graves;
import com.alexgodly.graves.GravesCommands;
import com.alexgodly.graves.SealedGraveItem;

import com.alexgodly.graves.net.Payloads;
import com.alexgodly.graves.net.ServerNet;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public class GravesFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Graves.init(FabricLoader.getInstance().getConfigDir());
        Block block = Registry.register(BuiltInRegistries.BLOCK, id("grave"), new GraveBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
                .pushReaction(PushReaction.BLOCK).sound(SoundType.STONE)));
        BlockEntityType<GraveBlockEntity> be = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("grave"),
                BlockEntityType.Builder.of(GraveBlockEntity::new, block).build(null));
        Item sealed = Registry.register(BuiltInRegistries.ITEM, id("sealed_grave"), new SealedGraveItem(new Item.Properties().stacksTo(1).fireResistant()));
        Graves.GRAVE_BLOCK = () -> block;
        Graves.GRAVE_BE = () -> be;
        Graves.SEALED_GRAVE = () -> sealed;
        CommandRegistrationCallback.EVENT.register((d, ctx, env) -> GravesCommands.register(d));
        ServerTickEvents.END_SERVER_TICK.register(GraveManager::tick);
        PayloadTypeRegistry.playC2S().register(Payloads.Action.TYPE, Payloads.Action.CODEC);
        PayloadTypeRegistry.playS2C().register(Payloads.Menu.TYPE, Payloads.Menu.CODEC);
        PayloadTypeRegistry.playS2C().register(Payloads.View.TYPE, Payloads.View.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Payloads.Action.TYPE, (payload, ctx) -> ctx.server().execute(() -> ServerNet.handle(ctx.player(), payload)));
        Payloads.toClient = ServerPlayNetworking::send;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Graves.MODID, path);
    }
}
