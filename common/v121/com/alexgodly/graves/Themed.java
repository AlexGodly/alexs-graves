package com.alexgodly.graves;

/** An item that belongs to a theme (Overworld, Nether, Bloody...) and a category (grave styles, corpses...). */
public interface Themed {
    String GRAVE = "grave", CORPSE = "corpse", COFFIN = "coffin", DECOR = "decor";

    /** The model's key, for favourites. */
    String key();

    String category();

    int index();

    int theme();

    int gore();

    /** Allowed by the server settings (gore level, turned-off styles). */
    default boolean allowed() {
        if (gore() > GravesConfig.get().goreLevel) return false;
        return !category().equals(GRAVE) || StylePicker.allowed(index());
    }
}
