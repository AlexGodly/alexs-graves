package com.alexgodly.graves.mixin;

import java.util.Optional;

import com.alexgodly.graves.CoffinSleep;
import com.alexgodly.graves.GravesConfig;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Respawn at the coffin you last slept in. */
@Mixin(net.minecraft.entity.player.PlayerEntity.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("HEAD"), cancellable = true, require = 0)
    private static void alexsGraves$respawnAtCoffin(ServerWorld level, BlockPos pos, float angle, boolean forced, boolean keepInventory,
                                                    CallbackInfoReturnable<Optional<net.minecraft.util.math.vector.Vector3d>> cir) {
        if (!GravesConfig.get().coffinSetSpawn || !CoffinSleep.isCoffin(level, pos)) return;
        BlockState st = level.getBlockState(pos);
        cir.setReturnValue(Optional.of(CoffinSleep.standUp(EntityType.PLAYER, level, pos, st, angle)));
    }
}
