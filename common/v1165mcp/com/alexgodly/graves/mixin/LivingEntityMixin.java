package com.alexgodly.graves.mixin;

import com.alexgodly.graves.CoffinSleep;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.entity.LivingEntity;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets players lie in coffins like in beds: the coffin counts as a bed, they lie inside it and get up next to it. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    private LivingEntity alexsGraves$self() {
        return (LivingEntity) (Object) this;
    }

    @Inject(method = "checkBedExists", at = @At("HEAD"), cancellable = true, require = 0)
    private void alexsGraves$coffinIsBed(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity e = alexsGraves$self();
        if (e.getSleepingPos().map(p -> CoffinSleep.isCoffin(e.level, p)).orElse(false)) cir.setReturnValue(true);
    }

    @Inject(method = "getBedOrientation", at = @At("HEAD"), cancellable = true, require = 0)
    private void alexsGraves$coffinDirection(CallbackInfoReturnable<Direction> cir) {
        LivingEntity e = alexsGraves$self();
        BlockPos p = e.getSleepingPos().orElse(null);
        if (p != null && CoffinSleep.isCoffin(e.level, p)) cir.setReturnValue(CoffinSleep.headDirection(e.level.getBlockState(p)));
    }

    @Inject(method = "setPosToBed", at = @At("HEAD"), cancellable = true, require = 0)
    private void alexsGraves$lieInCoffin(BlockPos pos, CallbackInfo ci) {
        LivingEntity e = alexsGraves$self();
        if (CoffinSleep.isCoffin(e.level, pos)) {
            Vector3d v = CoffinSleep.lyingPos(pos, e.level.getBlockState(pos));
            e.setPos(v.x, v.y, v.z);
            ci.cancel();
        }
    }

    @Inject(method = "stopSleeping", at = @At("HEAD"), require = 0)
    private void alexsGraves$getOutOfCoffin(CallbackInfo ci) {
        LivingEntity e = alexsGraves$self();
        BlockPos p = e.getSleepingPos().orElse(null);
        if (p != null && e.level.hasChunkAt(p) && CoffinSleep.isCoffin(e.level, p)) {
            BlockState st = e.level.getBlockState(p);
            Vector3d v = CoffinSleep.standUp(e.getType(), e.level, p, st, e.yRot);
            e.setPos(v.x, v.y, v.z);
        }
    }
}
