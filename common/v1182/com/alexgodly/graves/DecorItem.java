package com.alexgodly.graves;

import net.minecraft.world.item.BlockItem;

public class DecorItem extends BlockItem implements Themed {
    private final int decor;

    public DecorItem(DecorBlock block, Properties props) {
        super(block, props);
        this.decor = block.decor;
    }

    @Override public String category() { return DECOR; }
    @Override public int index() { return decor; }
    @Override public int theme() { return DecorStyles.THEME[decor]; }
    @Override public int gore() { return DecorStyles.GORE[decor]; }
    @Override public String key() { return DecorStyles.KEYS[decor]; }
}
