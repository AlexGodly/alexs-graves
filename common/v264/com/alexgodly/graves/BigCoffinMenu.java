package com.alexgodly.graves;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The 108-slot storage of the vintage coffins: 18 columns by 6 rows, with the player's inventory below. */
public class BigCoffinMenu extends AbstractContainerMenu {
    public static final int COLS = 18, ROWS = 6, SIZE = COLS * ROWS;
    /** Layout, shared with the screen. */
    public static final int GRID_X = 8, GRID_Y = 22, INV_X = 8 + 81, INV_Y = GRID_Y + ROWS * 18 + 16;
    private final Container container;

    public BigCoffinMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE));
    }

    public BigCoffinMenu(int id, Inventory inv, Container container) {
        super(Graves.BIG_COFFIN_MENU.get(), id);
        checkContainerSize(container, SIZE);
        this.container = container;
        container.startOpen(inv.player);
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                addSlot(new Slot(container, c + r * COLS, GRID_X + c * 18, GRID_Y + r * 18, Slot.Section.CONTAINER));
            }
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inv, c + r * 9 + 9, INV_X + c * 18, INV_Y + r * 18, Slot.Section.INVENTORY));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inv, c, INV_X + c * 18, INV_Y + 58, Slot.Section.HOTBAR));
        }
    }

    public Container container() {
        return container;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack out = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            out = stack.copy();
            if (index < SIZE) {
                if (!moveItemStackTo(stack, SIZE, slots.size(), true)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, 0, SIZE, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
        }
        return out;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }
}
