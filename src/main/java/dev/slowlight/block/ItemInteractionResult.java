package dev.slowlight.block;

import net.minecraft.world.InteractionResult;

/**
 * 1.20.1 has one Block#use for every click; 1.21 splits it into useItemOn (with what is in the hand) and
 * useWithoutItem. The blocks keep 1.21's split, and this stands in for 1.21's ItemInteractionResult so their code reads
 * the same on both versions. Each block's use() asks useItemOn first and, when it passes, useWithoutItem (main hand
 * only, as 1.21 does).
 */
public enum ItemInteractionResult {
    SUCCESS, CONSUME, FAIL, SKIP_DEFAULT_BLOCK_INTERACTION, PASS_TO_DEFAULT_BLOCK_INTERACTION;

    public static ItemInteractionResult sidedSuccess(boolean clientSide) {
        return clientSide ? SUCCESS : CONSUME;
    }

    public InteractionResult result() {
        return switch (this) {
            case SUCCESS -> InteractionResult.SUCCESS;
            case CONSUME -> InteractionResult.CONSUME;
            case FAIL -> InteractionResult.FAIL;
            default -> InteractionResult.PASS;
        };
    }
}
