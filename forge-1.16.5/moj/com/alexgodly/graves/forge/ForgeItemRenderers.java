package com.alexgodly.graves.forge;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.world.item.ItemStack;

/** Client-only item renderers, kept apart so dedicated servers never load them. */
final class ForgeItemRenderers {
    private ForgeItemRenderers() {}

    static BlockEntityWithoutLevelRenderer mobCorpse() {
        return new BlockEntityWithoutLevelRenderer() {
            @Override
            public void renderByItem(ItemStack stack, ItemTransforms.TransformType ctx, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
                com.alexgodly.graves.client.SkinCorpseRenderer.renderItem(stack, ps, buffers, light, overlay);
            }
        };
    }

    static BlockEntityWithoutLevelRenderer materialCoffin() {
        return new BlockEntityWithoutLevelRenderer() {
            @Override
            public void renderByItem(ItemStack stack, ItemTransforms.TransformType ctx, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
                com.alexgodly.graves.client.MaterialCoffinRenderer.renderItem(stack, ps, buffers, light, overlay);
            }
        };
    }
}
