package com.alexgodly.graves;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.World;

/** Place it as decoration, or right-click in the air to make it your grave style. */
public class StyleItem extends BlockItem implements Themed {
    private final int style;

    public int style() {
        return style;
    }

    @Override
    public String category() {
        return GRAVE;
    }

    @Override
    public String key() {
        return GraveStyles.KEYS[style];
    }

    @Override
    public int index() {
        return style;
    }

    @Override
    public int theme() {
        return GraveStyles.THEME[style];
    }

    @Override
    public int gore() {
        return GraveStyles.GORE[style];
    }

    public StyleItem(StyleBlock block, Properties props) {
        super(block, props);
        this.style = block.style;
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (SealedGraveItem.isCarried(s)) return SealedGraveItem.openCarried(level, player, hand);
        if (!level.isClientSide && player instanceof ServerPlayerEntity sp) {
            if (!StylePicker.allowed(style)) {
                sp.sendMessage(GraveManager.prefix().append(new net.minecraft.util.text.StringTextComponent("This grave style is turned off on this server.").withStyle(TextFormatting.RED)), net.minecraft.util.Util.NIL_UUID);
                return ActionResult.fail(s);
            }
            GraveData data = GraveData.get(sp.server);
            data.styles.put(sp.getUUID(), style + 1);
            data.setDirty();
            sp.sendMessage(GraveManager.prefix().append(new net.minecraft.util.text.StringTextComponent("Your grave style is now ").withStyle(TextFormatting.GRAY))
                    .append(new net.minecraft.util.text.StringTextComponent(GraveStyles.NAMES[style]).withStyle(TextFormatting.GOLD)), net.minecraft.util.Util.NIL_UUID);
            level.playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME, SoundCategory.PLAYERS, 1f, 0.8f);
        }
        return ActionResult.sidedSuccess(s, level.isClientSide);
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
        String t = GraveStyles.THEMES[GraveStyles.THEME[style]];
        lines.add(new net.minecraft.util.text.TranslationTextComponent("tooltip.alexs_graves.theme", Character.toUpperCase(t.charAt(0)) + t.substring(1)).withStyle(TextFormatting.DARK_PURPLE));
        lines.add(new net.minecraft.util.text.TranslationTextComponent("tooltip.alexs_graves.style").withStyle(TextFormatting.GRAY));
        if (GraveStyles.TEXT[style].length > 0) lines.add(new net.minecraft.util.text.TranslationTextComponent("tooltip.alexs_graves.engrave").withStyle(TextFormatting.GRAY));
    }
}
