package com.alexgodly.graves;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Chooses the style of a new grave and holds the outline shapes of every style. */
public final class StylePicker {
    private static final VoxelShape[][] SHAPES = new VoxelShape[GraveStyles.COUNT][4];

    static {
        for (int i = 0; i < GraveStyles.COUNT; i++) {
            double[] s = GraveStyles.SHAPE[i];
            for (Direction d : Direction.Plane.HORIZONTAL) {
                SHAPES[i][d.get2DDataValue()] = rotated(s, d);
            }
        }
    }

    private StylePicker() {}

    public static VoxelShape rotated(double[] s, Direction d) {
        double x1 = s[0], z1 = s[2], x2 = s[3], z2 = s[5];
        double[] b = switch (d) {
            case SOUTH -> new double[] {16 - x2, 16 - z2, 16 - x1, 16 - z1};
            case EAST -> new double[] {16 - z2, x1, 16 - z1, x2};
            case WEST -> new double[] {z1, 16 - x2, z2, 16 - x1};
            default -> new double[] {x1, z1, x2, z2};
        };
        if (b[2] - b[0] < 0.5 || b[3] - b[1] < 0.5) return Shapes.block();
        return Block.box(b[0], s[1], b[1], b[2], Math.max(2, s[4]), b[3]);
    }

    public static VoxelShape shape(int style, Direction facing) {
        if (style < 0 || style >= GraveStyles.COUNT) return Shapes.block();
        return SHAPES[style][facing.get2DDataValue()];
    }

    /** Is this style allowed by the server settings (gore level and the list of turned-off styles)? */
    public static boolean allowed(int i) {
        GravesConfig c = GravesConfig.get();
        if (GraveStyles.GORE[i] > c.goreLevel) return false;
        return !c.disabledStyles.contains(GraveStyles.KEYS[i]);
    }

    private static int themeFor(Level level) {
        String dim = level.dimension().identifier().toString();
        if (level.dimension() == Level.NETHER) return GraveStyles.NETHER;
        if (level.dimension() == Level.END) return GraveStyles.END;
        if (dim.startsWith("aether:")) return GraveStyles.AETHER;
        return -1;
    }

    /** chosen: 0 = random, otherwise style index + 1. */
    public static int pick(Level level, int chosen) {
        GravesConfig c = GravesConfig.get();
        if (chosen > 0 && chosen <= GraveStyles.COUNT && allowed(chosen - 1)) return chosen - 1;
        int theme = c.dimensionStyles ? themeFor(level) : -1;
        if (!c.randomStyle && theme < 0) {
            int d = GraveStyles.byKey(c.defaultStyle);
            return d >= 0 ? d : 1;
        }
        List<Integer> pool = new ArrayList<>();
        for (int i = 0; i < GraveStyles.COUNT; i++) {
            if (!allowed(i)) continue;
            int t = GraveStyles.THEME[i];
            if (theme >= 0 && t != theme) continue;
            if (theme < 0 && c.dimensionStyles && (t == GraveStyles.NETHER || t == GraveStyles.END || t == GraveStyles.AETHER)) continue;
            pool.add(i);
        }
        if (pool.isEmpty()) return 1;
        return pool.get(level.getRandom().nextInt(pool.size()));
    }
}
