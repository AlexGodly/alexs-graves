package com.alexgodly.graves.neoforge;

import com.alexgodly.graves.Content;
import com.alexgodly.graves.GraveManager;
import com.alexgodly.graves.Graves;
import com.alexgodly.graves.GravesCommands;
import com.alexgodly.graves.client.ClientNet;
import com.alexgodly.graves.net.Payloads;
import com.alexgodly.graves.net.ServerNet;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Graves.MODID)
public class GravesNeoForge {
    public GravesNeoForge(IEventBus bus, ModContainer container) {
        Content.TYPES = new Content.TypeMaker() {
            @Override
            public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityType<T> make(
                    java.util.function.BiFunction<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, T> make,
                    java.util.Set<net.minecraft.world.level.block.Block> blocks) {
                return new net.minecraft.world.level.block.entity.BlockEntityType<>(make::apply, blocks);
            }
        };
        Graves.init(FMLPaths.CONFIGDIR.get());
        bus.addListener(RegisterEvent.class, e -> {
            Content.Reg r = new Content.Reg() {
                @Override
                @SuppressWarnings("unchecked")
                public <T> T add(Registry<? super T> registry, String path, T value) {
                    e.register((ResourceKey<Registry<T>>) (ResourceKey<?>) registry.key(), Content.id(path), () -> value);
                    return value;
                }
            };
            ResourceKey<? extends Registry<?>> key = e.getRegistryKey();
            if (key.equals(Registries.BLOCK)) Content.blocks(r);
            else if (key.equals(Registries.ITEM)) Content.items(r);
            else if (key.equals(Registries.BLOCK_ENTITY_TYPE)) Content.blockEntities(r);
            else if (key.equals(Registries.MENU)) Content.menus(r);
            else if (key.equals(Registries.RECIPE_SERIALIZER)) Content.recipeSerializers(r);
            else if (key.equals(Registries.CREATIVE_MODE_TAB)) Content.tabs(r, CreativeModeTab::builder);
        });
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, e -> GravesCommands.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> GraveManager.tick(e.getServer()));
        Payloads.toClient = (p, pl) -> PacketDistributor.sendToPlayer(p, pl);
        bus.addListener(RegisterPayloadHandlersEvent.class, e -> {
            var r = e.registrar("1");
            r.playToServer(Payloads.Action.TYPE, Payloads.Action.CODEC,
                    (payload, ctx) -> ctx.enqueueWork(() -> ServerNet.handle((ServerPlayer) ctx.player(), payload)));
            r.playToClient(Payloads.Menu.TYPE, Payloads.Menu.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> ClientNet.onMenu(payload)));
            r.playToClient(Payloads.View.TYPE, Payloads.View.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> ClientNet.onView(payload)));
        });
    }
}
