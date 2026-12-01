package com.alexgodly.graves;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class CoffinItem extends BlockItem implements Themed {
    private final int coffin;

    public CoffinItem(CoffinBlock block, Properties props) {
        super(block, props);
        this.coffin = block.coffin;
    }

    @Override public String category() { return COFFIN; }
    @Override public int index() { return coffin; }
    @Override public int theme() { return CoffinStyles.THEME[coffin]; }
    @Override public int gore() { return CoffinStyles.GORE[coffin]; }
    @Override public String key() { return CoffinStyles.KEYS[coffin]; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal(CoffinStyles.ROWS[coffin] * 9 + " slots").withStyle(ChatFormatting.GOLD));
        String t = GraveStyles.THEMES[theme()];
        lines.add(Component.translatable("tooltip.alexs_graves.theme", t.equals("aether") ? "Sky" : Character.toUpperCase(t.charAt(0)) + t.substring(1))
                .withStyle(ChatFormatting.DARK_PURPLE));
    }
}
