package com.alexgodly.graves;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** Settings, stored in config/alexs_graves.json. */
public final class GravesConfig {
    public static GravesConfig INSTANCE = new GravesConfig();

    /** Turn graves on or off. */
    public boolean enabled = true;
    /** Minutes only the owner can open a grave. 0 = anyone can open it right away. */
    public int protectionMinutes = 30;
    /** Minutes before a grave expires. 0 = never. */
    public int expireMinutes = 0;
    /** When a grave expires: true = drop its items on the ground, false = delete them. */
    public boolean dropItemsOnExpire = true;
    /** true = get back your exact XP, false = what vanilla would drop (7 per level, max 100). */
    public boolean exactXp = false;
    /** Players may teleport to their own graves with /graves tp. Admins always can. */
    public boolean playersCanTeleport = false;
    /** Show the owner's name and status above graves. */
    public boolean showLabel = true;
    /** Move graves down to the ground when you die in the air. */
    public boolean placeOnGround = true;
    /** Dying in lava, fire or the void makes no grave and the items are lost, like vanilla. */
    public boolean loseItemsInLavaOrVoid = false;
    /** Put the grave on the last safe ground the player stood on instead of where they died in lava or the void. */
    public boolean nearestSafeSpot = false;
    /** Block placed under a grave that would otherwise sit in lava or over the void. */
    public String supportBlock = "minecraft:cobblestone";
    /** Pick a random grave style each death (players can still choose their own with /graves style). */
    public boolean randomStyle = true;
    /** Random graves match the dimension: Nether styles in the Nether, End styles in the End, sky styles in the Aether. */
    public boolean dimensionStyles = false;
    /** Style used when randomStyle is off and the player picked none (a style key, for example "headstone"). */
    public String defaultStyle = "headstone";
    /** What marks the spot where you die: 0 = a grave, 1 = only your corpse, 2 = a grave with your corpse next to it. */
    public int deathMarker = 0;
    /** Grave and corpse: the corpse is buried under a dirt mound in front of the grave. */
    public boolean buryCorpseWithGrave = false;
    /** Corpse only: the corpse is buried under a dirt mound. */
    public boolean buryCorpseOnly = false;
    /** Old setting (before 2.0.0), now deathMarker = 2. */
    public boolean corpseAtGrave = false;
    /** Size of that body: 0 small, 1 normal, 2 large (the same size as the large craftable corpses). */
    public int corpseSize = 2;
    /** Settings file version, used to update old files. */
    public int configVersion = 0;
    /** Random placer items (like Random Grave) work in survival. Off: creative only. */
    public boolean randomPlacersInSurvival = false;
    /** Random placers go through every model before repeating one. */
    public boolean randomPlacersNoRepeat = true;
    /** Blood and gore: 2 = everything, 1 = mild (no gory styles), 0 = off (no blood at all). */
    public int goreLevel = 2;
    /** Grave styles nobody can get, by key, for example "guillotine". See /graves style for the keys. */
    public java.util.List<String> disabledStyles = new java.util.ArrayList<>();
    /** Give the player a message with the grave's coordinates when they die. */
    public boolean deathMessage = true;
    /** Highest number of graves one player can have. Oldest ones drop their items when this is passed. 0 = no limit. */
    public int maxGravesPerPlayer = 0;
    /** Dimensions where no grave is made (items drop like vanilla), for example "minecraft:the_end". */
    public java.util.List<String> disabledDimensions = new java.util.ArrayList<>();
    /** Items that never go into graves and drop like vanilla, for example "minecraft:dirt". */
    public java.util.List<String> itemsNeverInGraves = new java.util.ArrayList<>();
    /** How many past deaths are kept per player in /graves history. */
    public int historySize = 50;
    /** Coffins can be crafted from any wood or stone block, modded ones too (8 of the block around a chest, trapped chest, barrel or ladder). */
    public boolean materialCoffins = true;
    /** Blocks that can't be made into coffins, for example "minecraft:obsidian". */
    public java.util.List<String> materialCoffinBlacklist = new java.util.ArrayList<>();
    /** Players can sleep in coffins (sneak + empty hand). */
    public boolean coffinSleep = true;
    /** Sleeping in a coffin skips the night like a bed. */
    public boolean coffinSkipNight = true;
    /** Sleeping in a coffin sets your spawn point there. */
    public boolean coffinSetSpawn = true;
    /** Vampire mode: sleep in coffins during the day instead, and it skips to night. */
    public boolean coffinVampire = false;
    /** The coffin must be open (lid off) before you can lie down in it. */
    public boolean coffinLidMustBeOpen = false;
    /** The lid closes over you while you sleep. */
    public boolean coffinLidCloses = true;
    /** Which coffins you can sleep in: 0 = all full-size coffins, 1 = only wooden ones, 2 = only stone sarcophagi. */
    public int coffinSleepKinds = 0;
    /** Coffins nobody can sleep in, by key, for example "tnt_coffin". */
    public java.util.List<String> coffinsNoSleep = new java.util.ArrayList<>();

    private static Path file() {
        return Graves.configDir.resolve("alexs_graves.json");
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static void load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                try (Reader r = Files.newBufferedReader(f)) {
                    GravesConfig c = GSON.fromJson(r, GravesConfig.class);
                    if (c != null) INSTANCE = c;
                }
            }
            if (INSTANCE.configVersion < 2) {
                // 1.0.0: the body at the grave is off unless you turn it on
                INSTANCE.corpseAtGrave = false;
                INSTANCE.corpseSize = 2;
                INSTANCE.configVersion = 2;
            }
            if (INSTANCE.configVersion < 3) {
                // 2.0.0: "corpse at grave" became the death marker setting
                if (INSTANCE.corpseAtGrave) INSTANCE.deathMarker = 2;
                INSTANCE.corpseAtGrave = false;
                INSTANCE.configVersion = 3;
            }
            save();
        } catch (Exception e) {
            Graves.LOG.error("Could not read the Alex's Graves config, using defaults", e);
        }
    }

    public static void save() {
        try {
            Files.createDirectories(Graves.configDir);
            try (Writer w = Files.newBufferedWriter(file())) {
                GSON.toJson(INSTANCE, w);
            }
        } catch (Exception e) {
            Graves.LOG.error("Could not save the Alex's Graves config", e);
        }
    }

    public static String toJson() {
        return GSON.toJson(INSTANCE);
    }

    public static String toJson(GravesConfig c) {
        return GSON.toJson(c);
    }

    public static GravesConfig fromJson(String json) {
        try {
            GravesConfig c = GSON.fromJson(json, GravesConfig.class);
            return c != null ? c : new GravesConfig();
        } catch (Exception e) {
            return new GravesConfig();
        }
    }

    public static GravesConfig get() {
        return INSTANCE;
    }
}
