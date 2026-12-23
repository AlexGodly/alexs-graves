package com.alexgodly.graves;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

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
    public void appendHoverText(ItemStack stack, net.minecraft.world.World ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        String t = GraveStyles.THEMES[theme()];
        lines.add(new net.minecraft.util.text.TranslationTextComponent("tooltip.alexs_graves.theme", t.equals("aether") ? "Sky" : Character.toUpperCase(t.charAt(0)) + t.substring(1))
                .withStyle(TextFormatting.DARK_PURPLE));
        lines.add(new net.minecraft.util.text.TranslationTextComponent("tooltip.alexs_graves.corpse").withStyle(TextFormatting.GRAY));
    }
}
