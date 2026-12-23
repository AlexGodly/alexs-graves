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
    public Component getName(ItemStack stack) {
        if (MaterialCoffins.isMaterial(coffin)) {
            Component n = MaterialCoffins.name(coffin, MaterialCoffins.materialOf(stack));
            if (n != null) return n;
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level ctx, List<Component> lines, TooltipFlag flag) {
        if (MaterialCoffins.isMaterial(coffin)) {
            String m = MaterialCoffins.materialOf(stack);
            if (m.isEmpty()) {
                lines.add(new net.minecraft.network.chat.TranslatableComponent("tooltip.alexs_graves.material_recipe",
                        net.minecraft.core.Registry.ITEM.get(new net.minecraft.resources.ResourceLocation("minecraft:" + CoffinStyles.CORE[coffin])).getDescription())
                        .withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(new net.minecraft.network.chat.TranslatableComponent("tooltip.alexs_graves.material", MaterialCoffins.block(m, coffin).getName()).withStyle(ChatFormatting.GRAY));
            }
        }
        lines.add(new net.minecraft.network.chat.TextComponent(CoffinStyles.ROWS[coffin] * 9 + " slots").withStyle(ChatFormatting.GOLD));
        if (CoffinStyles.SLEEP[coffin] > 0 && GravesConfig.get().coffinSleep) {
            lines.add(new net.minecraft.network.chat.TextComponent("Sneak + empty hand: sleep in it").withStyle(ChatFormatting.BLUE));
        }
        String t = GraveStyles.THEMES[theme()];
        lines.add(new net.minecraft.network.chat.TranslatableComponent("tooltip.alexs_graves.theme", t.equals("aether") ? "Sky" : Character.toUpperCase(t.charAt(0)) + t.substring(1))
                .withStyle(ChatFormatting.DARK_PURPLE));
    }
}
