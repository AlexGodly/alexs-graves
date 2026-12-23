package com.alexgodly.graves;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.mojang.authlib.GameProfile;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.entity.SkullBlockEntity;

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

    public CompletableFuture<Profile> resolve(net.minecraft.server.MinecraftServer server) {
        if (server.getProfileCache() == null) return CompletableFuture.completedFuture(this);
        return server.getProfileCache().getAsync(profile.getName()).thenApplyAsync(o -> o.map(gp -> {
            var r = server.getSessionService().fetchProfile(gp.getId(), true);
            return new Profile(r != null ? r.profile() : gp);
        }).orElse(this), net.minecraft.Util.backgroundExecutor());
    }

    public CompoundTag save() {
        return NbtUtils.writeGameProfile(new CompoundTag(), profile);
    }

    public static Profile load(CompoundTag tag) {
        GameProfile p = NbtUtils.readGameProfile(tag);
        return p == null ? null : new Profile(p);
    }

    /** The profile on a player head item, or null. */
    public static Profile fromHead(net.minecraft.world.item.ItemStack stack) {
        CompoundTag t = stack.getTag();
        if (t == null) return null;
        if (t.contains("SkullOwner", 10)) return load(t.getCompound("SkullOwner"));
        if (t.contains("SkullOwner", 8) && !t.getString("SkullOwner").isBlank()) return named(t.getString("SkullOwner"));
        return null;
    }
}
