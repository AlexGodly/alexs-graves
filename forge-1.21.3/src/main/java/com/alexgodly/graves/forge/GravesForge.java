package com.alexgodly.graves.forge;

import com.alexgodly.graves.Content;
import com.alexgodly.graves.GraveManager;
import com.alexgodly.graves.Graves;
import com.alexgodly.graves.GravesCommands;
import com.alexgodly.graves.client.ClientNet;
import com.alexgodly.graves.net.Payloads;
import com.alexgodly.graves.net.ServerNet;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.Channel;
import net.minecraftforge.registries.RegisterEvent;

@Mod(Graves.MODID)
public final class GravesForge {
    static final Channel<CustomPacketPayload> CHANNEL = ChannelBuilder.named(Content.id("main"))
            .networkProtocolVersion(1)
            .optional()
            .payloadChannel()
            .play()
            .serverbound()
            .addMain(Payloads.Action.TYPE, Payloads.Action.CODEC, (p, ctx) -> {
                if (ctx.getSender() != null) ServerNet.handle(ctx.getSender(), p);
            })
            .clientbound()
            .addMain(Payloads.Menu.TYPE, Payloads.Menu.CODEC, (p, ctx) -> ClientNet.onMenu(p))
            .addMain(Payloads.View.TYPE, Payloads.View.CODEC, (p, ctx) -> ClientNet.onView(p))
            .build();

    public GravesForge(FMLJavaModLoadingContext context) {
        Content.TYPES = new Content.TypeMaker() {
            @Override
            public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityType<T> make(
                    java.util.function.BiFunction<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState, T> make,
                    java.util.Set<net.minecraft.world.level.block.Block> blocks) {
                return new net.minecraft.world.level.block.entity.BlockEntityType<>(make::apply, blocks);
            }
        };
        Graves.init(FMLPaths.CONFIGDIR.get());
        context.getModEventBus().addListener((RegisterEvent e) -> {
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
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> GravesCommands.register(e.getDispatcher()));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent.Post e) -> GraveManager.tick(e.getServer()));
        Payloads.toClient = (player, payload) -> CHANNEL.send(payload, PacketDistributor.PLAYER.with(player));
        if (FMLEnvironment.dist == Dist.CLIENT) GravesForgeClient.init(context);
    }
}
