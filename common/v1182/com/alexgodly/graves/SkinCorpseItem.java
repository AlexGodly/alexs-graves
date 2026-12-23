package com.alexgodly.graves;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class SkinCorpseItem extends BlockItem {
    public SkinCorpseItem(SkinCorpseBlock block, Properties props) {
        super(block, props);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level ctx, List<Component> lines, TooltipFlag flag) {
        net.minecraft.nbt.CompoundTag bt = stack.getTagElement("BlockEntityTag");
        Profile p = bt != null && bt.contains("profile") ? Profile.load(bt.getCompound("profile")) : null;
        if (p != null && p.name().isPresent()) {
            lines.add(new net.minecraft.network.chat.TextComponent("Skin: " + p.name().get()).withStyle(ChatFormatting.GOLD));
        }
        lines.add(new net.minecraft.network.chat.TranslatableComponent("tooltip.alexs_graves.skin").withStyle(ChatFormatting.GRAY));
    }
}
