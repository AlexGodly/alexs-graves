package com.alexgodly.graves.fabric;

import com.alexgodly.graves.client.GravesSettingsScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Config button in Mod Menu. */
public class GravesModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return GravesSettingsScreen::local;
    }
}
