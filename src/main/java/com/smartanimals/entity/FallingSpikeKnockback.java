package com.smartanimals.entity;

import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.phys.Vec3;

public final class FallingSpikeKnockback {
    private FallingSpikeKnockback() {
    }

    public static boolean knockAside(FallingBlockEntity falling, Vec3 projectileMotion) {
        double horizontalLength = Math.sqrt(
                projectileMotion.x * projectileMotion.x + projectileMotion.z * projectileMotion.z
        );
        if (horizontalLength < 1.0E-6D) {
            return false;
        }

        Vec3 direction = new Vec3(
                projectileMotion.x / horizontalLength,
                0.0D,
                projectileMotion.z / horizontalLength
        );
        double fallingSpeed = Math.min(falling.getDeltaMovement().y, -0.35D);
        falling.setDeltaMovement(direction.x * 0.55D, fallingSpeed, direction.z * 0.55D);
        return true;
    }
}
