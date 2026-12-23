package com.alexgodly.graves;

import net.minecraft.world.item.Item;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ResolvableProfile;

public class SkinCorpseItem extends BlockItem {
    public SkinCorpseItem(SkinCorpseBlock block, Properties props) {
        super(block, props);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag) {
        ResolvableProfile p = stack.get(DataComponents.PROFILE);
        if (p != null && p.name().isPresent()) {
            lines.accept(Component.literal("Skin: " + p.name().get()).withStyle(ChatFormatting.GOLD));
        }
        lines.accept(Component.translatable("tooltip.alexs_graves.skin").withStyle(ChatFormatting.GRAY));
    }
}
