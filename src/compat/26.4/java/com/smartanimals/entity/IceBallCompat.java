package com.smartanimals.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.IceBall;

public final class IceBallCompat {
    private IceBallCompat() {
    }

    public static boolean isIceBall(Entity entity) {
        return entity instanceof IceBall;
    }
}
