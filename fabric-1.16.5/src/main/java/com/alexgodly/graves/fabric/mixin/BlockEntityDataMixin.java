package com.alexgodly.graves.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;

/** 1.16 and 1.17 only passes block entity updates to vanilla types, so hand ours their data too. */
@Mixin(ClientPacketListener.class)
public abstract class BlockEntityDataMixin {
    @Shadow
    private ClientLevel level;

    @Inject(method = "handleBlockEntityData", at = @At("TAIL"))
    private void ag$ourData(ClientboundBlockEntityDataPacket packet, CallbackInfo ci) {
        if (packet.getType() != 127 || level == null) return;
        BlockEntity be = level.getBlockEntity(packet.getPos());
        if (be != null && be.getClass().getName().startsWith("com.alexgodly.graves.")) be.load(be.getBlockState(), packet.getTag());
    }
}
