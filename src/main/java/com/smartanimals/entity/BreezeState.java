package com.smartanimals.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.monster.breeze.Breeze;

public final class BreezeState {

    private BreezeState() {
    }

    private static final EntityDataAccessor<Boolean> DECOY =
            SynchedEntityData.defineId(Breeze.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> CLIMB_MODE =
            SynchedEntityData.defineId(Breeze.class, EntityDataSerializers.INT);

    public static void preload() {
        java.util.Objects.requireNonNull(DECOY, "breeze decoy accessor");
        java.util.Objects.requireNonNull(CLIMB_MODE, "breeze climb mode accessor");
    }

    public static void define(SynchedEntityData.Builder builder) {
        builder.define(DECOY, Boolean.FALSE);
        builder.define(CLIMB_MODE, 0);
    }

    public static boolean isDecoy(Breeze breeze) {
        return breeze.getEntityData().get(DECOY);
    }

    public static void setDecoy(Breeze breeze, boolean decoy) {
        breeze.getEntityData().set(DECOY, decoy);
    }

    public static int getClimbMode(Breeze breeze) {
        return breeze.getEntityData().get(CLIMB_MODE);
    }

    public static void setClimbMode(Breeze breeze, int mode) {
        breeze.getEntityData().set(CLIMB_MODE, mode);
    }
}
