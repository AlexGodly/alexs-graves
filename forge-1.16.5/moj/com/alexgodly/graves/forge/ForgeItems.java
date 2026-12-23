package com.alexgodly.graves.forge;

import net.minecraft.world.item.Item;

/** Items that draw themselves with a renderer (any-material coffins, mob corpses). */
final class ForgeItems {
    private ForgeItems() {}

    static final class MobCorpse extends com.alexgodly.graves.MobCorpseItem {
        MobCorpse(com.alexgodly.graves.MobCorpseBlock block, Item.Properties props) {
            super(block, props.setISTER(() -> ForgeItemRenderers::mobCorpse));
        }
    }

    static final class MaterialCoffin extends com.alexgodly.graves.CoffinItem {
        MaterialCoffin(com.alexgodly.graves.CoffinBlock block, Item.Properties props) {
            super(block, props.setISTER(() -> ForgeItemRenderers::materialCoffin));
        }
    }
}
