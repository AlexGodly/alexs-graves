package com.alexgodly.graves;

import net.minecraft.world.item.Item;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class CorpseItem extends BlockItem implements Themed {
    private final int corpse;

    public CorpseItem(CorpseBlock block, Properties props) {
        super(block, props);
        this.corpse = block.corpse;
    }

    @Override
    public String category() {
        return CORPSE;
    }

    @Override
    public String key() {
        return CorpseStyles.KEYS[corpse];
    }

    @Override
    public int index() {
        return corpse;
    }

    @Override
    public int theme() {
        return CorpseStyles.THEME[corpse];
    }

    @Override
    public int gore() {
        return CorpseStyles.GORE[corpse];
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag) {
        String t = GraveStyles.THEMES[theme()];
        lines.accept(Component.translatable("tooltip.alexs_graves.theme", t.equals("aether") ? "Sky" : Character.toUpperCase(t.charAt(0)) + t.substring(1))
                .withStyle(ChatFormatting.DARK_PURPLE));
        lines.accept(Component.translatable("tooltip.alexs_graves.corpse").withStyle(ChatFormatting.GRAY));
    }
}
