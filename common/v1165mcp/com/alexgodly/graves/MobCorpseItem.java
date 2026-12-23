package com.alexgodly.graves;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

public class MobCorpseItem extends BlockItem {
    public MobCorpseItem(MobCorpseBlock block, Properties props) {
        super(block, props);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.World ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        lines.add(new net.minecraft.util.text.TranslationTextComponent("tooltip.alexs_graves.mob_corpse").withStyle(TextFormatting.GRAY));
    }
}
