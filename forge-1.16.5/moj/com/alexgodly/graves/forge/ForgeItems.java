package com.alexgodly.graves.forge;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Items that draw themselves with a renderer (any-material coffins, mob corpses). */
final class ForgeItems {
    private ForgeItems() {}

    static final class MobCorpse extends com.alexgodly.graves.MobCorpseItem {
        MobCorpse(com.alexgodly.graves.MobCorpseBlock block, Item.Properties props) {
            super(block, props.setISTER(() -> () -> new BlockEntityWithoutLevelRenderer() {
                @Override
                public void renderByItem(ItemStack stack, ItemTransforms.TransformType ctx, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
                    com.alexgodly.graves.client.SkinCorpseRenderer.renderItem(stack, ps, buffers, light, overlay);
                }
            }));
        }
    }

    static final class MaterialCoffin extends com.alexgodly.graves.CoffinItem {
        MaterialCoffin(com.alexgodly.graves.CoffinBlock block, Item.Properties props) {
            super(block, props.setISTER(() -> () -> new BlockEntityWithoutLevelRenderer() {
                @Override
                public void renderByItem(ItemStack stack, ItemTransforms.TransformType ctx, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
                    com.alexgodly.graves.client.MaterialCoffinRenderer.renderItem(stack, ps, buffers, light, overlay);
                }
            }));
        }
    }
}
