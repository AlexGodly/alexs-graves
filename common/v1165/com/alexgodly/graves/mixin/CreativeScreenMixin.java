package com.alexgodly.graves.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.alexgodly.graves.GraveStyles;
import com.alexgodly.graves.Graves;
import com.alexgodly.graves.Themed;
import com.alexgodly.graves.CorpseStyles;
import com.alexgodly.graves.client.ClientPrefs;
import com.alexgodly.graves.client.IconButton;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Adds a search box and theme filter buttons to the Alex's Graves creative tabs. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeScreenMixin extends EffectRenderingInventoryScreen<CreativeModeInventoryScreen.ItemPickerMenu> {
    @Shadow
    private static int selectedTab;
    @Shadow
    private float scrollOffs;

    @Unique
    private EditBox ag$search;
    @Unique
    private final List<IconButton> ag$filters = new ArrayList<>();
    /** -2 = everything, -1 = favourites, 0.. = a theme. */
    @Unique
    private static int ag$theme = -2;
    @Unique
    private static String ag$query = "";

    private CreativeScreenMixin(CreativeModeInventoryScreen.ItemPickerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Unique
    private static boolean ag$ours() {
        if (selectedTab < 0) return false;
        return CreativeModeTab.TABS[selectedTab].getDisplayName() instanceof net.minecraft.network.chat.TranslatableComponent t
                && t.getKey().startsWith("itemGroup." + Graves.MODID);
    }

    @Unique
    private static final ItemStack[] AG_ICONS = {
            new ItemStack(Items.GRASS_BLOCK), new ItemStack(Items.NETHERRACK), new ItemStack(Items.END_STONE),
            new ItemStack(Items.FEATHER), new ItemStack(Items.REDSTONE), new ItemStack(Items.SKELETON_SKULL),
            new ItemStack(Items.JACK_O_LANTERN), new ItemStack(Items.STONE)};

    @Inject(method = "init", at = @At("TAIL"), require = 0)
    private void ag$init(CallbackInfo ci) {
        ag$search = new EditBox(font, leftPos + 82, topPos + 5, 86, 11, new net.minecraft.network.chat.TextComponent("Search"));
        ag$search.setMaxLength(50);
        ag$search.setValue(ag$query);
        ag$search.setResponder(s -> {
            ag$query = s;
            ag$apply();
        });
        addRenderableWidget(ag$search);
        ag$filters.clear();
        int n = GraveStyles.THEMES.length + 2;
        for (int i = 0; i < n; i++) {
            final int value = i - 2;
            ItemStack icon = value == -2 ? new ItemStack(Items.COMPASS) : value == -1 ? new ItemStack(Items.NETHER_STAR)
                    : value < AG_ICONS.length ? AG_ICONS[value] : new ItemStack(Items.BONE);
            String name = value == -2 ? "Everything" : value == -1 ? "Favourites (★ in the G menu)" : ag$themeName(value);
            int col = i / 5, row = i % 5;
            IconButton b = new IconButton(leftPos - 44 + col * 22, topPos + 4 + row * 22, icon, new net.minecraft.network.chat.TextComponent(name), () -> {
                ag$theme = value;
                ag$apply();
            });
            ag$filters.add(b);
            addRenderableWidget(b);
        }
        ag$visibility();
    }

    @Unique
    private static String ag$themeName(int t) {
        String n = GraveStyles.THEMES[t];
        return n.equals("aether") ? "Sky" : Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    @Unique
    private void ag$visibility() {
        boolean ours = ag$ours();
        if (ag$search != null) {
            ag$search.visible = ours;
            if (!ours) ag$search.setFocus(false);
        }
        for (int i = 0; i < ag$filters.size(); i++) {
            ag$filters.get(i).visible = ours;
            ag$filters.get(i).selected = i - 2 == ag$theme;
        }
    }

    @Unique
    private java.util.List<ItemStack> ag$items() {
        net.minecraft.core.NonNullList<ItemStack> l = net.minecraft.core.NonNullList.create();
        CreativeModeTab.TABS[selectedTab].fillItemList(l);
        return l;
    }

    @Unique
    private void ag$apply() {
        ag$visibility();
        if (!ag$ours()) return;
        String q = ag$query.toLowerCase(Locale.ROOT).trim();
        menu.items.clear();
        for (ItemStack s : ag$items()) {
            if (ag$theme != -2) {
                if (!(s.getItem() instanceof Themed t)) continue;
                String key = t.key();
                if (ag$theme == -1 && !ClientPrefs.get().favourites.contains(key)) continue;
                if (ag$theme >= 0 && t.theme() != ag$theme) continue;
            }
            if (!q.isEmpty() && !s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)) continue;
            menu.items.add(s);
        }
        scrollOffs = 0;
        menu.scrollTo(0);
    }

    @Inject(method = "selectTab", at = @At("TAIL"), require = 0)
    private void ag$selectTab(CreativeModeTab tab, CallbackInfo ci) {
        if (ag$search != null) ag$apply();
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true, require = 0)
    private void ag$key(int key, int scan, int mods, CallbackInfoReturnable<Boolean> cir) {
        if (ag$search != null && ag$search.visible && ag$search.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            ag$search.keyPressed(key, scan, mods);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true, require = 0)
    private void ag$char(char c, int mods, CallbackInfoReturnable<Boolean> cir) {
        if (ag$search != null && ag$search.visible && ag$search.isFocused()) {
            ag$search.charTyped(c, mods);
            cir.setReturnValue(true);
        }
    }
}
