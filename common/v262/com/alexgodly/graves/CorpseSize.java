package com.alexgodly.graves;

import net.minecraft.util.StringRepresentable;

/** How big a corpse is drawn. */
public enum CorpseSize implements StringRepresentable {
    SMALL("small", 0.7f), NORMAL("normal", 1.0f), LARGE("large", 1.3f);

    public final String id;
    public final float scale;

    CorpseSize(String id, float scale) {
        this.id = id;
        this.scale = scale;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public CorpseSize next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public String label() {
        return Character.toUpperCase(id.charAt(0)) + id.substring(1);
    }
}
