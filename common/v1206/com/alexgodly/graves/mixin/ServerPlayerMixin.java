package com.alexgodly.graves.mixin;

import java.util.Optional;

import com.alexgodly.graves.CoffinSleep;
import com.alexgodly.graves.GravesConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Respawn at the coffin you last slept in. */
@Mixin(net.minecraft.world.entity.player.Player.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("HEAD"), cancellable = true, require = 0)
    private static void alexsGraves$respawnAtCoffin(ServerLevel level, BlockPos pos, float angle, boolean forced, boolean keepInventory,
                                                    CallbackInfoReturnable<Optional<net.minecraft.world.phys.Vec3>> cir) {
        if (!GravesConfig.get().coffinSetSpawn || !CoffinSleep.isCoffin(level, pos)) return;
        BlockState st = level.getBlockState(pos);
        cir.setReturnValue(Optional.of(CoffinSleep.standUp(EntityType.PLAYER, level, pos, st, angle)));
    }
}
