package com.alexgodly.graves.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

/** The "3D models" setting: off turns on the built-in classic flat models pack (faster on slow computers). */
public final class ClientModels {
    private ClientModels() {}

    private static String packId(PackRepository repo) {
        for (String id : repo.getAvailableIds()) if (id.contains("classic_flat")) return id;
        return null;
    }

    public static boolean isFlat() {
        PackRepository repo = Minecraft.getInstance().getResourcePackRepository();
        String id = packId(repo);
        return id != null && repo.getSelectedIds().contains(id);
    }

    public static void setFlat(boolean flat) {
        Minecraft mc = Minecraft.getInstance();
        PackRepository repo = mc.getResourcePackRepository();
        String id = packId(repo);
        if (id == null || flat == repo.getSelectedIds().contains(id)) return;
        List<String> sel = new ArrayList<>(repo.getSelectedIds());
        if (flat) sel.add(id);
        else sel.remove(id);
        repo.setSelected(sel);
        mc.options.resourcePacks.clear();
        for (net.minecraft.server.packs.repository.Pack p : repo.getSelectedPacks())
            if (!p.isFixedPosition()) mc.options.resourcePacks.add(p.getId());
        mc.options.save();
        mc.reloadResourcePacks();
    }
}
