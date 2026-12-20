package com.smartanimals.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.monster.Enderman;

public final class EndermanBucketAnimationState {
    public static final int NONE = 0;
    public static final int STEAL = 1;
    public static final int THROW = 2;
    public static final int STEAL_LENGTH_TICKS = 24;
    public static final int THROW_LENGTH_TICKS = 13;

    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(Enderman.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGE =
            SynchedEntityData.defineId(Enderman.class, EntityDataSerializers.INT);

    private EndermanBucketAnimationState() {
    }

    public static void preload() {
        java.util.Objects.requireNonNull(PHASE, "enderman bucket animation phase accessor");
        java.util.Objects.requireNonNull(AGE, "enderman bucket animation age accessor");
    }

    public static void define(SynchedEntityData.Builder builder) {
        builder.define(PHASE, NONE);
        builder.define(AGE, -1);
    }

    public static int phase(Enderman enderman) {
        return enderman.getEntityData().get(PHASE);
    }

    public static int age(Enderman enderman) {
        return enderman.getEntityData().get(AGE);
    }

    public static void startSteal(Enderman enderman) {
        set(enderman, STEAL, 0);
    }

    public static void startThrow(Enderman enderman) {
        set(enderman, THROW, 0);
    }

    public static void stop(Enderman enderman) {
        set(enderman, NONE, -1);
    }

    public static void tick(Enderman enderman) {
        int phase = phase(enderman);
        if (phase == NONE) {
            return;
        }

        int nextAge = age(enderman) + 1;
        int length = phase == STEAL ? STEAL_LENGTH_TICKS : THROW_LENGTH_TICKS;
        if (nextAge >= length) {
            stop(enderman);
        } else {
            enderman.getEntityData().set(AGE, nextAge);
        }
    }

    private static void set(Enderman enderman, int phase, int age) {
        enderman.getEntityData().set(PHASE, phase);
        enderman.getEntityData().set(AGE, age);
    }
}
