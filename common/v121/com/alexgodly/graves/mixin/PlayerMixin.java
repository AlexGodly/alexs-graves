package com.alexgodly.graves.mixin;

import com.alexgodly.graves.GraveManager;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves the inventory into a grave right before vanilla would drop it. */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "dropEquipment", at = @At("HEAD"))
    private void alexsGraves$makeGrave(CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer sp) {
            GraveManager.onDeath(sp);
        }
    }
}
