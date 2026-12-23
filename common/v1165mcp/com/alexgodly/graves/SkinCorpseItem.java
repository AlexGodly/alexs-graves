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
    public net.minecraft.util.ActionResult<ItemStack> use(net.minecraft.world.World level, net.minecraft.entity.player.PlayerEntity player, net.minecraft.util.Hand hand) {
        if (SealedGraveItem.isCarried(player.getItemInHand(hand))) return SealedGraveItem.openCarried(level, player, hand);
        return super.use(level, player, hand);
    }

    @Override
    public net.minecraft.util.ActionResultType useOn(net.minecraft.item.ItemUseContext ctx) {
        if (SealedGraveItem.isCarried(ctx.getItemInHand())) return SealedGraveItem.placeCarried(ctx);
        return super.useOn(ctx);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.World ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        if (SealedGraveItem.isCarried(stack)) {
            SealedGraveItem.carriedTooltip(stack, lines);
            return;
        }
        net.minecraft.nbt.CompoundNBT bt = stack.getTagElement("BlockEntityTag");
        Profile p = bt != null && bt.contains("profile") ? Profile.load(bt.getCompound("profile")) : null;
        if (p != null && p.name().isPresent()) {
            lines.add(new net.minecraft.util.text.StringTextComponent("Skin: " + p.name().get()).withStyle(TextFormatting.GOLD));
        }
        lines.add(new net.minecraft.util.text.TranslationTextComponent("tooltip.alexs_graves.skin").withStyle(TextFormatting.GRAY));
    }
}
