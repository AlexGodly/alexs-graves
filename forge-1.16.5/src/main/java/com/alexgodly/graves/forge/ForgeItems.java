package com.alexgodly.graves.forge;

import com.mojang.blaze3d.matrix.MatrixStack;

import net.minecraft.client.renderer.tileentity.ItemStackTileEntityRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Items that draw themselves with a renderer (any-material coffins, mob corpses). */
final class ForgeItems {
    private ForgeItems() {}

    static final class MobCorpse extends com.alexgodly.graves.MobCorpseItem {
        MobCorpse(com.alexgodly.graves.MobCorpseBlock block, Item.Properties props) {
            super(block, props.setISTER(() -> () -> new ItemStackTileEntityRenderer() {
                @Override
                public void renderByItem(ItemStack stack, ItemCameraTransforms.TransformType ctx, MatrixStack ps, IRenderTypeBuffer buffers, int light, int overlay) {
                    com.alexgodly.graves.client.SkinCorpseRenderer.renderItem(stack, ps, buffers, light, overlay);
                }
            }));
        }
    }

    static final class MaterialCoffin extends com.alexgodly.graves.CoffinItem {
        MaterialCoffin(com.alexgodly.graves.CoffinBlock block, Item.Properties props) {
            super(block, props.setISTER(() -> () -> new ItemStackTileEntityRenderer() {
                @Override
                public void renderByItem(ItemStack stack, ItemCameraTransforms.TransformType ctx, MatrixStack ps, IRenderTypeBuffer buffers, int light, int overlay) {
                    com.alexgodly.graves.client.MaterialCoffinRenderer.renderItem(stack, ps, buffers, light, overlay);
                }
            }));
        }
    }
}
