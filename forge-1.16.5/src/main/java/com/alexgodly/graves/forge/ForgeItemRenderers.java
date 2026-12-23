package com.alexgodly.graves.forge;

import com.mojang.blaze3d.matrix.MatrixStack;

import net.minecraft.client.renderer.tileentity.ItemStackTileEntityRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.item.ItemStack;

/** Client-only item renderers, kept apart so dedicated servers never load them. */
final class ForgeItemRenderers {
    private ForgeItemRenderers() {}

    static ItemStackTileEntityRenderer mobCorpse() {
        return new ItemStackTileEntityRenderer() {
            @Override
            public void renderByItem(ItemStack stack, ItemCameraTransforms.TransformType ctx, MatrixStack ps, IRenderTypeBuffer buffers, int light, int overlay) {
                com.alexgodly.graves.client.SkinCorpseRenderer.renderItem(stack, ps, buffers, light, overlay);
            }
        };
    }

    static ItemStackTileEntityRenderer materialCoffin() {
        return new ItemStackTileEntityRenderer() {
            @Override
            public void renderByItem(ItemStack stack, ItemCameraTransforms.TransformType ctx, MatrixStack ps, IRenderTypeBuffer buffers, int light, int overlay) {
                com.alexgodly.graves.client.MaterialCoffinRenderer.renderItem(stack, ps, buffers, light, overlay);
            }
        };
    }
}
