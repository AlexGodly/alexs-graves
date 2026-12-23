package com.alexgodly.graves.mixin;

import com.alexgodly.graves.CoffinSleep;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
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
        if (e.getSleepingPos().map(p -> CoffinSleep.isCoffin(e.level(), p)).orElse(false)) cir.setReturnValue(true);
    }

    @Inject(method = "getBedOrientation", at = @At("HEAD"), cancellable = true, require = 0)
    private void alexsGraves$coffinDirection(CallbackInfoReturnable<Direction> cir) {
        LivingEntity e = alexsGraves$self();
        BlockPos p = e.getSleepingPos().orElse(null);
        if (p != null && CoffinSleep.isCoffin(e.level(), p)) cir.setReturnValue(CoffinSleep.headDirection(e.level().getBlockState(p)));
    }

    @Inject(method = "setPosToBed(Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void alexsGraves$lieInCoffin(BlockPos pos, CallbackInfoReturnable<Boolean> ci) {
        LivingEntity e = alexsGraves$self();
        if (CoffinSleep.isCoffin(e.level(), pos)) {
            Vec3 v = CoffinSleep.lyingPos(pos, e.level().getBlockState(pos));
            e.setPos(v.x, v.y, v.z);
            ci.setReturnValue(true);
        }
    }

    @Inject(method = "stopSleeping", at = @At("HEAD"), require = 0)
    private void alexsGraves$getOutOfCoffin(CallbackInfo ci) {
        LivingEntity e = alexsGraves$self();
        BlockPos p = e.getSleepingPos().orElse(null);
        if (p != null && e.level().hasChunkAt(p) && CoffinSleep.isCoffin(e.level(), p)) {
            BlockState st = e.level().getBlockState(p);
            Vec3 v = CoffinSleep.standUp(e.getType(), e.level(), p, st, e.getYRot());
            e.setPos(v.x, v.y, v.z);
        }
    }
}
