package com.alexgodly.graves;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemUseContext;
import net.minecraft.world.World;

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
        CompoundNBT t = new CompoundNBT();
        t.putInt("grave", g.id);
        if (g.owner != null) t.putUUID("owner", g.owner);
        t.putString("name", g.ownerName);
        s.setTag(t);
        s.setHoverName(new net.minecraft.util.text.StringTextComponent((g.marker == 1 ? "Corpse of " : "Grave of ") + g.ownerName)
                .withStyle(s2 -> s2.withItalic(false).withColor(TextFormatting.GOLD)));
        return s;
    }

    private static CompoundNBT data(ItemStack s) {
        CompoundNBT t = s.getTag();
        return t == null ? new CompoundNBT() : t;
    }

    /** True for an item that holds a picked-up grave. */
    public static boolean isCarried(ItemStack s) {
        return data(s).contains("grave");
    }

    /** Right-click in the air: the owner opens it. */
    public static ActionResult<ItemStack> openCarried(World level, PlayerEntity player, Hand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayerEntity sp) {
            CompoundNBT t = data(s);
            if (GraveManager.openSealed(sp, t.getInt("grave"), t.hasUUID("owner") ? t.getUUID("owner") : null)) {
                s.shrink(1);
            }
        }
        return ActionResult.sidedSuccess(s, level.isClientSide);
    }

    /** Right-click on a block: put the grave down there, items and all. */
    public static ActionResultType placeCarried(ItemUseContext ctx) {
        World level = ctx.getLevel();
        if (!level.isClientSide && ctx.getPlayer() instanceof ServerPlayerEntity sp) {
            net.minecraft.util.math.BlockPos pos = ctx.getClickedPos();
            var here = level.getBlockState(pos);
            if (!here.getMaterial().isReplaceable()) pos = pos.relative(ctx.getClickedFace());
            if (GraveManager.placeCarried(sp, data(ctx.getItemInHand()).getInt("grave"), pos, ctx.getHorizontalDirection().getOpposite())) {
                ctx.getItemInHand().shrink(1);
            }
        }
        return ActionResultType.sidedSuccess(level.isClientSide);
    }

    public static void carriedTooltip(ItemStack stack, List<ITextComponent> lines) {
        CompoundNBT t = data(stack);
        lines.add(new net.minecraft.util.text.StringTextComponent("Holds the items of " + t.getString("name") + ".").withStyle(TextFormatting.GRAY));
        lines.add(new net.minecraft.util.text.StringTextComponent("Place it on the ground to put it back.").withStyle(TextFormatting.GRAY));
        lines.add(new net.minecraft.util.text.StringTextComponent("Only they can open it: right-click in the air.").withStyle(TextFormatting.GRAY));
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        return openCarried(level, player, hand);
    }

    @Override
    public ActionResultType useOn(ItemUseContext ctx) {
        return placeCarried(ctx);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.World ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        carriedTooltip(stack, lines);
    }
}
