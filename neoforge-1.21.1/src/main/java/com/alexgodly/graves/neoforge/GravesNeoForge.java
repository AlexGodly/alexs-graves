package com.alexgodly.graves.neoforge;

import com.alexgodly.graves.GraveBlock;
import com.alexgodly.graves.GraveBlockEntity;
import com.alexgodly.graves.GraveManager;
import com.alexgodly.graves.Graves;
import com.alexgodly.graves.GravesCommands;
import com.alexgodly.graves.SealedGraveItem;
import com.alexgodly.graves.client.GraveRenderer;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Graves.MODID)
public class GravesNeoForge {
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Graves.MODID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Graves.MODID);
    static final DeferredRegister<BlockEntityType<?>> BES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Graves.MODID);

    static final DeferredBlock<Block> GRAVE = BLOCKS.register("grave", () -> new GraveBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
            .pushReaction(PushReaction.BLOCK).sound(SoundType.STONE)));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GraveBlockEntity>> GRAVE_BE = BES.register("grave",
            () -> BlockEntityType.Builder.of(GraveBlockEntity::new, GRAVE.get()).build(null));
    static final DeferredItem<Item> SEALED = ITEMS.register("sealed_grave", () -> new SealedGraveItem(new Item.Properties().stacksTo(1).fireResistant()));

    public GravesNeoForge(IEventBus bus) {
        Graves.init(FMLPaths.CONFIGDIR.get());
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BES.register(bus);
        Graves.GRAVE_BLOCK = GRAVE::get;
        Graves.GRAVE_BE = GRAVE_BE::get;
        Graves.SEALED_GRAVE = SEALED::get;
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> GravesCommands.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> GraveManager.tick(e.getServer()));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(GRAVE_BE.get(), GraveRenderer::new));
        }
    }
}
