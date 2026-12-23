package com.alexgodly.graves.mixin;

import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerEntity.class)
public interface PlayerAccessor {
    @Accessor("sleepCounter")
    void alexsGraves$setSleepCounter(int value);
}
