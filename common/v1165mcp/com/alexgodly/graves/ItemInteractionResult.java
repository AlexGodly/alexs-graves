package com.alexgodly.graves;

import net.minecraft.util.ActionResultType;

/** 1.21's result for using an item on a block, mapped onto 1.20.1's single use method. */
public enum ItemInteractionResult {
    SUCCESS, CONSUME, CONSUME_PARTIAL, PASS_TO_DEFAULT_BLOCK_INTERACTION, SKIP_DEFAULT_BLOCK_INTERACTION, FAIL;

    public static ItemInteractionResult sidedSuccess(boolean client) {
        return client ? SUCCESS : CONSUME;
    }

    public ActionResultType result() {
        return switch (this) {
            case SUCCESS -> ActionResultType.SUCCESS;
            case CONSUME, CONSUME_PARTIAL -> ActionResultType.CONSUME;
            case FAIL -> ActionResultType.FAIL;
            default -> ActionResultType.PASS;
        };
    }
}
