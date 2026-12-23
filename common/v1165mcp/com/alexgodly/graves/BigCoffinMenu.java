package com.alexgodly.graves;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;

/** The 108-slot storage of the vintage coffins: 18 columns by 6 rows, with the player's inventory below. */
public class BigCoffinMenu extends IInventory {
    public static final int COLS = 18, ROWS = 6, SIZE = COLS * ROWS;
    /** Layout, shared with the screen. */
    public static final int GRID_X = 8, GRID_Y = 22, INV_X = 8 + 81, INV_Y = GRID_Y + ROWS * 18 + 16;
    private final IInventory container;

    public BigCoffinMenu(int id, PlayerInventory inv) {
        this(id, inv, new PlayerInventory(SIZE));
    }

    public BigCoffinMenu(int id, PlayerInventory inv, IInventory container) {
        super(Graves.BIG_COFFIN_MENU.get(), id);
        checkContainerSize(container, SIZE);
        this.container = container;
        container.startOpen(inv.player);
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                addSlot(new Slot(container, c + r * COLS, GRID_X + c * 18, GRID_Y + r * 18));
            }
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inv, c + r * 9 + 9, INV_X + c * 18, INV_Y + r * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inv, c, INV_X + c * 18, INV_Y + 58));
        }
    }

    public IInventory container() {
        return container;
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(PlayerEntity player, int index) {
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
            if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
            else slot.setChanged();
        }
        return out;
    }

    @Override
    public void removed(PlayerEntity player) {
        super.removed(player);
        container.stopOpen(player);
    }
}
