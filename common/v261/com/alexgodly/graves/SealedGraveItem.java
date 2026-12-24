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
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** A grave picked up by a friend (from before 2.0.0, and the helpers for the new grave-shaped ones). */
public class SealedGraveItem extends Item {
    public SealedGraveItem(Properties props) {
        super(props);
    }

    /**
     * The item a friend gets when picking a grave up: the grave itself (or the corpse, for a corpse on its own),
     * carrying the link to the grave's items.
     */
    public static ItemStack create(GraveRecord g) {
        Item look = Graves.SEALED_GRAVE.get();
        if (g.marker == 1 && !Graves.SKIN_CORPSE_ITEMS.isEmpty()) look = Graves.SKIN_CORPSE_ITEMS.get(0).get();
        else if (g.style >= 0 && g.style < Graves.STYLE_ITEMS.size()) look = Graves.STYLE_ITEMS.get(g.style).get();
        ItemStack s = new ItemStack(look);
        CompoundTag t = new CompoundTag();
        t.putInt("grave", g.id);
        if (g.owner != null) t.store("owner", net.minecraft.core.UUIDUtil.CODEC, g.owner);
        t.putString("name", g.ownerName);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        if (g.marker == 1 && g.profile != null) s.set(DataComponents.PROFILE, g.profile);
        s.set(DataComponents.CUSTOM_NAME, Component.literal((g.marker == 1 ? "Corpse of " : "Grave of ") + g.ownerName)
                .withStyle(s2 -> s2.withItalic(false).withColor(ChatFormatting.GOLD)));
        return s;
    }

    /** True for an item that holds a picked-up grave. */
    public static boolean isCarried(ItemStack s) {
        CompoundTag t = data(s);
        return t.getIntOr("grave", -1) >= 0;
    }

    /** Right-click in the air: the owner opens it. */
    public static InteractionResult openCarried(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            CompoundTag t = data(s);
            if (GraveManager.openSealed(sp, t.getIntOr("grave", -1), t.read("owner", net.minecraft.core.UUIDUtil.CODEC).orElse(null))) {
                s.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Right-click on a block: put the grave down there, items and all. */
    public static InteractionResult placeCarried(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (!level.isClientSide() && ctx.getPlayer() instanceof ServerPlayer sp) {
            net.minecraft.core.BlockPos pos = ctx.getClickedPos();
            var here = level.getBlockState(pos);
            if (!here.canBeReplaced()) pos = pos.relative(ctx.getClickedFace());
            CompoundTag t = data(ctx.getItemInHand());
            if (GraveManager.placeCarried(sp, t.getIntOr("grave", -1), pos, ctx.getHorizontalDirection().getOpposite())) {
                ctx.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    public static void carriedTooltip(ItemStack stack, java.util.function.Consumer<Component> lines) {
        CompoundTag t = data(stack);
        lines.accept(Component.literal("Holds the items of " + t.getStringOr("name", "") + ".").withStyle(ChatFormatting.GRAY));
        lines.accept(Component.literal("Place it on the ground to put it back.").withStyle(ChatFormatting.GRAY));
        lines.accept(Component.literal("Only they can open it: right-click in the air.").withStyle(ChatFormatting.GRAY));
    }

    private static CompoundTag data(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? new CompoundTag() : d.copyTag();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return openCarried(level, player, hand);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        return placeCarried(ctx);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag) {
        carriedTooltip(stack, lines);
    }
}
