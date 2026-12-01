package com.alexgodly.graves;

import net.minecraft.world.level.Level;

/** The grave looks. The block models live in assets/alexs_graves/models/block/grave_*.json. */
public final class GraveStyles {
    public static final int CROSS = 0, HEADSTONE = 1, MOSSY = 2, COFFIN = 3, NETHER = 4, END = 5;
    public static final int COUNT = 6;
    public static final String[] NAMES = {"Wooden Cross", "Headstone", "Mossy Tombstone", "Coffin", "Nether Tombstone", "End Obelisk"};

    /** Where the owner's head sits, in pixels, for a grave facing north: x, y, z, scale. */
    public static final float[][] HEAD = {
        {11, 2, 4, 0.55f},
        {5, 1, 4, 0.55f},
        {5, 1, 4, 0.55f},
        {8, 7, 3, 0.5f},
        {5, 1, 4, 0.55f},
        {8, 1, 4, 0.55f},
    };
    /** Height of the floating label, in blocks. */
    public static final float[] LABEL = {1.6f, 1.45f, 1.5f, 0.95f, 1.5f, 2.1f};

    private GraveStyles() {}

    public static int pick(Level level, int chosen) {
        GravesConfig c = GravesConfig.get();
        if (c.dimensionStyles) {
            if (level.dimension() == Level.NETHER) return NETHER;
            if (level.dimension() == Level.END) return END;
        }
        if (chosen > 0 && chosen <= COUNT) return chosen - 1;
        if (!c.randomStyle) return HEADSTONE;
        return level.random.nextInt(COUNT);
    }
}
