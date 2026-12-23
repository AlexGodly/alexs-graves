package com.alexgodly.graves;

import java.util.List;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;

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
    public ITextComponent getName(ItemStack stack) {
        if (MaterialCoffins.isMaterial(coffin)) {
            ITextComponent n = MaterialCoffins.name(coffin, MaterialCoffins.materialOf(stack));
            if (n != null) return n;
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.World ctx, List<ITextComponent> lines, ITooltipFlag flag) {
        if (MaterialCoffins.isMaterial(coffin)) {
            String m = MaterialCoffins.materialOf(stack);
            if (m.isEmpty()) {
                lines.add(new net.minecraft.util.text.TranslationTextComponent("tooltip.alexs_graves.material_recipe",
                        net.minecraft.util.registry.Registry.ITEM.get(new net.minecraft.util.ResourceLocation("minecraft:" + CoffinStyles.CORE[coffin])).getDescription())
                        .withStyle(TextFormatting.GRAY));
            } else {
                lines.add(new net.minecraft.util.text.TranslationTextComponent("tooltip.alexs_graves.material", MaterialCoffins.block(m, coffin).getName()).withStyle(TextFormatting.GRAY));
            }
        }
        lines.add(new net.minecraft.util.text.StringTextComponent(CoffinStyles.ROWS[coffin] * 9 + " slots").withStyle(TextFormatting.GOLD));
        if (CoffinStyles.SLEEP[coffin] > 0 && GravesConfig.get().coffinSleep) {
            lines.add(new net.minecraft.util.text.StringTextComponent("Sneak + empty hand: sleep in it").withStyle(TextFormatting.BLUE));
        }
        String t = GraveStyles.THEMES[theme()];
        lines.add(new net.minecraft.util.text.TranslationTextComponent("tooltip.alexs_graves.theme", t.equals("aether") ? "Sky" : Character.toUpperCase(t.charAt(0)) + t.substring(1))
                .withStyle(TextFormatting.DARK_PURPLE));
    }
}
