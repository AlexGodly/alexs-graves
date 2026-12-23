package com.alexgodly.graves.client;

/** What a block entity renderer needs from its block entity before drawing (newer versions have this built in). */
public class BlockEntityRenderState {
    public int lightCoords;

    public static void extractBase(net.minecraft.world.level.block.entity.BlockEntity be, BlockEntityRenderState s, Object crumbling) {
    }
}
