package com.alexgodly.graves;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (SealedGraveItem.isCarried(s)) return SealedGraveItem.openCarried(level, player, hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (!StylePicker.allowed(style)) {
                sp.sendMessage(GraveManager.prefix().append(new net.minecraft.network.chat.TextComponent("This grave style is turned off on this server.").withStyle(ChatFormatting.RED)), net.minecraft.Util.NIL_UUID);
                return InteractionResultHolder.fail(s);
            }
            GraveData data = GraveData.get(sp.server);
            data.styles.put(sp.getUUID(), style + 1);
            data.setDirty();
            sp.sendMessage(GraveManager.prefix().append(new net.minecraft.network.chat.TextComponent("Your grave style is now ").withStyle(ChatFormatting.GRAY))
                    .append(new net.minecraft.network.chat.TextComponent(GraveStyles.NAMES[style]).withStyle(ChatFormatting.GOLD)), net.minecraft.Util.NIL_UUID);
            level.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 0.8f);
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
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
        String t = GraveStyles.THEMES[GraveStyles.THEME[style]];
        lines.add(new net.minecraft.network.chat.TranslatableComponent("tooltip.alexs_graves.theme", Character.toUpperCase(t.charAt(0)) + t.substring(1)).withStyle(ChatFormatting.DARK_PURPLE));
        lines.add(new net.minecraft.network.chat.TranslatableComponent("tooltip.alexs_graves.style").withStyle(ChatFormatting.GRAY));
        if (GraveStyles.TEXT[style].length > 0) lines.add(new net.minecraft.network.chat.TranslatableComponent("tooltip.alexs_graves.engrave").withStyle(ChatFormatting.GRAY));
    }
}
