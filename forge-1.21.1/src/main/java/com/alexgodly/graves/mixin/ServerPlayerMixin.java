package com.alexgodly.graves.mixin;

import java.lang.reflect.Method;
import java.util.Optional;

import com.alexgodly.graves.CoffinSleep;
import com.alexgodly.graves.GravesConfig;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Respawn at the coffin you last slept in. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    private static Method alexsGraves$of;

    @Inject(method = "findRespawnAndUseSpawnBlock", at = @At("HEAD"), cancellable = true, require = 0)
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void alexsGraves$respawnAtCoffin(ServerLevel level, BlockPos pos, float angle, boolean forced, boolean keepInventory,
                                                    CallbackInfoReturnable cir) {
        if (!GravesConfig.get().coffinSetSpawn || !CoffinSleep.isCoffin(level, pos)) return;
        BlockState st = level.getBlockState(pos);
        Vec3 at = CoffinSleep.standUp(EntityType.PLAYER, level, pos, st, angle);
        try {
            if (alexsGraves$of == null) {
                Class<?> c = Class.forName("net.minecraft.server.level.ServerPlayer$RespawnPosAngle");
                alexsGraves$of = c.getDeclaredMethod("of", Vec3.class, BlockPos.class);
                alexsGraves$of.setAccessible(true);
            }
            cir.setReturnValue(Optional.of(alexsGraves$of.invoke(null, at, pos)));
        } catch (ReflectiveOperationException ignored) {
            // Fall back to the normal respawn.
        }
    }
}
