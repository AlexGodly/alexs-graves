package com.alexgodly.graves;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

public class SkinCorpseItem extends BlockItem {
    public SkinCorpseItem(SkinCorpseBlock block, Properties props) {
        super(block, props);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.World ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        net.minecraft.nbt.CompoundNBT bt = stack.getTagElement("BlockEntityTag");
        Profile p = bt != null && bt.contains("profile") ? Profile.load(bt.getCompound("profile")) : null;
        if (p != null && p.name().isPresent()) {
            lines.add(new net.minecraft.util.text.StringTextComponent("Skin: " + p.name().get()).withStyle(TextFormatting.GOLD));
        }
        lines.add(new net.minecraft.util.text.TranslationTextComponent("tooltip.alexs_graves.skin").withStyle(TextFormatting.GRAY));
    }
}
