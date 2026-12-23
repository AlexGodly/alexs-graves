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
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        if (SealedGraveItem.isCarried(player.getItemInHand(hand))) return SealedGraveItem.openCarried(level, player, hand);
        return super.use(level, player, hand);
    }

    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx) {
        if (SealedGraveItem.isCarried(ctx.getItemInHand())) return SealedGraveItem.placeCarried(ctx);
        return super.useOn(ctx);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level ctx, List<Component> lines, TooltipFlag flag) {
        if (SealedGraveItem.isCarried(stack)) {
            SealedGraveItem.carriedTooltip(stack, lines);
            return;
        }
        net.minecraft.nbt.CompoundTag bt = stack.getTagElement("BlockEntityTag");
        Profile p = bt != null && bt.contains("profile") ? Profile.load(bt.getCompound("profile")) : null;
        if (p != null && p.name().isPresent()) {
            lines.add(new net.minecraft.network.chat.TextComponent("Skin: " + p.name().get()).withStyle(ChatFormatting.GOLD));
        }
        lines.add(new net.minecraft.network.chat.TranslatableComponent("tooltip.alexs_graves.skin").withStyle(ChatFormatting.GRAY));
    }
}
