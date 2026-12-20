package com.smartanimals.entity;

import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;

public final class FallingSpikeCompat {
    private FallingSpikeCompat() {
    }

    public static boolean isFallingSpike(FallingBlockEntity falling) {
        return falling.getBlockState().is(Blocks.POINTED_DRIPSTONE)
                || falling.getBlockState().is(Blocks.ICICLE);
    }

    public static boolean isIcicle(FallingBlockEntity falling) {
        return falling.getBlockState().is(Blocks.ICICLE);
    }
}
