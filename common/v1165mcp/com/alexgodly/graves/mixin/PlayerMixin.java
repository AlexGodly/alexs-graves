package com.alexgodly.graves.mixin;

import com.alexgodly.graves.CoffinSleep;
import com.alexgodly.graves.GraveManager;
import com.alexgodly.graves.GravesConfig;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Moves the inventory into a grave right before vanilla would drop it. Also coffin sleeping rules. */
@Mixin(PlayerEntity.class)
public abstract class PlayerMixin {
    @Inject(method = "dropEquipment", at = @At("HEAD"))
    private void alexsGraves$makeGrave(CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayerEntity sp) {
            GraveManager.onDeath(sp);
        }
    }

    /** Coffin sleepers only help skip the night when the setting says so (vampires skip to night instead). */
    @Inject(method = "isSleepingLongEnough", at = @At("HEAD"), cancellable = true, require = 0)
    private void alexsGraves$coffinSkip(CallbackInfoReturnable<Boolean> cir) {
        PlayerEntity p = (PlayerEntity) (Object) this;
        if (CoffinSleep.inCoffin(p) && !CoffinSleep.countsForVanillaSkip(p)) cir.setReturnValue(false);
    }

    /** Vampire mode: coffin sleepers wake at nightfall instead of at sunrise. */
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;isDay()Z"), require = 0)
    private boolean alexsGraves$vampireDay(World level, Operation<Boolean> original) {
        boolean day = original.call(level);
        PlayerEntity p = (PlayerEntity) (Object) this;
        if (GravesConfig.get().coffinVampire && CoffinSleep.inCoffin(p)) return !day;
        return day;
    }
}
