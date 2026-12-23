package com.alexgodly.graves;

import net.minecraft.world.item.Item;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class MobCorpseItem extends BlockItem {
    public MobCorpseItem(MobCorpseBlock block, Properties props) {
        super(block, props);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, java.util.List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.alexs_graves.mob_corpse").withStyle(ChatFormatting.GRAY));
    }
}
