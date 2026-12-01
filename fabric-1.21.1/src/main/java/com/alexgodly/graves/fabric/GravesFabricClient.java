package com.alexgodly.graves.fabric;

import com.alexgodly.graves.Graves;
import com.alexgodly.graves.client.GraveRenderer;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class GravesFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(Graves.GRAVE_BE.get(), GraveRenderer::new);
    }
}
