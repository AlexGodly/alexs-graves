package com.alexgodly.graves.forge;

import java.util.function.Consumer;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Items that draw themselves with a renderer (any-material coffins, mob corpses). */
final class ForgeItems {
    private ForgeItems() {}

    interface Draw {
        void draw(ItemStack stack, PoseStack ps, MultiBufferSource buffers, int light, int overlay);
    }

    static void ext(Consumer<IClientItemExtensions> consumer, Draw draw) {
        consumer.accept(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer r;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (r == null) {
                    Minecraft mc = Minecraft.getInstance();
                    r = new BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels()) {
                        @Override
                        public void renderByItem(ItemStack stack, ItemTransforms.TransformType ctx, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
                            draw.draw(stack, ps, buffers, light, overlay);
                        }
                    };
                }
                return r;
            }
        });
    }

    static final class MobCorpse extends com.alexgodly.graves.MobCorpseItem {
        MobCorpse(com.alexgodly.graves.MobCorpseBlock block, Properties props) {
            super(block, props);
        }

        @Override
        public void initializeClient(Consumer<IClientItemExtensions> consumer) {
            ext(consumer, com.alexgodly.graves.client.SkinCorpseRenderer::renderItem);
        }
    }

    static final class MaterialCoffin extends com.alexgodly.graves.CoffinItem {
        MaterialCoffin(com.alexgodly.graves.CoffinBlock block, Properties props) {
            super(block, props);
        }

        @Override
        public void initializeClient(Consumer<IClientItemExtensions> consumer) {
            ext(consumer, com.alexgodly.graves.client.MaterialCoffinRenderer::renderItem);
        }
    }
}
