package com.alexgodly.graves.client;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

import com.alexgodly.graves.Graves;
import com.google.gson.Gson;

/** Things only this player's game remembers: favourite grave styles. Saved in config/alexs_graves_client.json. */
public final class ClientPrefs {
    public Set<String> favourites = new LinkedHashSet<>();

    private static ClientPrefs instance;
    private static final Gson GSON = new Gson();

    private static Path file() {
        return Graves.configDir.resolve("alexs_graves_client.json");
    }

    public static ClientPrefs get() {
        if (instance == null) {
            instance = new ClientPrefs();
            try {
                if (Files.exists(file())) {
                    try (Reader r = Files.newBufferedReader(file())) {
                        ClientPrefs p = GSON.fromJson(r, ClientPrefs.class);
                        if (p != null && p.favourites != null) instance = p;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return instance;
    }

    public void save() {
        try {
            Files.createDirectories(Graves.configDir);
            try (Writer w = Files.newBufferedWriter(file())) {
                GSON.toJson(this, w);
            }
        } catch (Exception ignored) {
        }
    }
}
