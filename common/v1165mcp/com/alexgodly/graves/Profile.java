package com.alexgodly.graves;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.mojang.authlib.GameProfile;

import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.SkullTileEntity;

/** A player profile for skins (1.20.1 has no ResolvableProfile): a name, maybe with the id and skin filled in. */
public final class Profile {
    private final GameProfile profile;

    public Profile(GameProfile profile) {
        this.profile = profile;
    }

    public static Profile named(String name) {
        return new Profile(new GameProfile(null, name));
    }

    public GameProfile gameProfile() {
        return profile;
    }

    public Optional<String> name() {
        return Optional.ofNullable(profile.getName());
    }

    public boolean isResolved() {
        return profile.getId() != null && !profile.getProperties().isEmpty();
    }

    public CompletableFuture<Profile> resolve() {
        CompletableFuture<Profile> f = new CompletableFuture<>();
        java.util.concurrent.CompletableFuture.runAsync(() -> f.complete(new Profile(SkullTileEntity.updateGameprofile(profile))));
        return f;
    }

    public CompoundNBT save() {
        return NBTUtil.writeGameProfile(new CompoundNBT(), profile);
    }

    public static Profile load(CompoundNBT tag) {
        GameProfile p = NBTUtil.readGameProfile(tag);
        return p == null ? null : new Profile(p);
    }

    /** The profile on a player head item, or null. */
    public static Profile fromHead(net.minecraft.item.ItemStack stack) {
        CompoundNBT t = stack.getTag();
        if (t == null) return null;
        if (t.contains("SkullOwner", 10)) return load(t.getCompound("SkullOwner"));
        if (t.contains("SkullOwner", 8) && !t.getString("SkullOwner").isBlank()) return named(t.getString("SkullOwner"));
        return null;
    }
}
