package com.alexgodly.graves;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.World;

/** A grave picked up by a friend. Only its owner can open it (right-click). */
public class SealedGraveItem extends Item {
    public SealedGraveItem(Properties props) {
        super(props);
    }

    public static ItemStack create(GraveRecord g) {
        ItemStack s = new ItemStack(Graves.SEALED_GRAVE.get());
        CompoundNBT t = new CompoundNBT();
        t.putInt("grave", g.id);
        if (g.owner != null) t.putUUID("owner", g.owner);
        t.putString("name", g.ownerName);
        s.setTag(t);
        s.setHoverName(new net.minecraft.util.text.StringTextComponent("Sealed grave of " + g.ownerName).withStyle(s2 -> s2.withItalic(false).withColor(TextFormatting.GOLD)));
        return s;
    }

    private static CompoundNBT data(ItemStack s) {
        CompoundNBT t = s.getTag();
        return t == null ? new CompoundNBT() : t;
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayerEntity sp) {
            CompoundNBT t = data(s);
            if (GraveManager.openSealed(sp, t.getInt("grave"), t.hasUUID("owner") ? t.getUUID("owner") : null)) {
                s.shrink(1);
            }
        }
        return ActionResult.sidedSuccess(s, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.World ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        CompoundNBT t = data(stack);
        lines.add(new net.minecraft.util.text.StringTextComponent("Holds the items of " + t.getString("name") + ".").withStyle(TextFormatting.GRAY));
        lines.add(new net.minecraft.util.text.StringTextComponent("Only they can open it: right-click.").withStyle(TextFormatting.GRAY));
    }
}
