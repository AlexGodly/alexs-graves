package com.alexgodly.graves;

import net.minecraft.world.InteractionResult;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** A grave picked up by a friend. Only its owner can open it (right-click). */
public class SealedGraveItem extends Item {
    public SealedGraveItem(Properties props) {
        super(props);
    }

    public static ItemStack create(GraveRecord g) {
        ItemStack s = new ItemStack(Graves.SEALED_GRAVE.get());
        CompoundTag t = new CompoundTag();
        t.putInt("grave", g.id);
        if (g.owner != null) t.store("owner", net.minecraft.core.UUIDUtil.CODEC, g.owner);
        t.putString("name", g.ownerName);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        s.set(DataComponents.CUSTOM_NAME, Component.literal("Sealed grave of " + g.ownerName).withStyle(s2 -> s2.withItalic(false).withColor(ChatFormatting.GOLD)));
        return s;
    }

    private static CompoundTag data(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? new CompoundTag() : d.copyTag();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            CompoundTag t = data(s);
            if (GraveManager.openSealed(sp, t.getIntOr("grave", -1), t.read("owner", net.minecraft.core.UUIDUtil.CODEC).orElse(null))) {
                s.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag) {
        CompoundTag t = data(stack);
        lines.accept(Component.literal("Holds the items of " + t.getString("name") + ".").withStyle(ChatFormatting.GRAY));
        lines.accept(Component.literal("Only they can open it: right-click.").withStyle(ChatFormatting.GRAY));
    }
}
