package com.alexgodly.graves.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;

/** Coffin respawning isn't supported on this Minecraft version yet: respawn rules changed. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
}
