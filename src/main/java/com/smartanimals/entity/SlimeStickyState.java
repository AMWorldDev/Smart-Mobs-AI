package com.smartanimals.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.monster.cubemob.Slime;

public final class SlimeStickyState {

    public static final int NONE = 0;
    public static final int ENTER = 1;
    public static final int IDLE = 2;
    public static final int MELT = 3;
    public static final int EXIT = 4;

    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(Slime.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGE =
            SynchedEntityData.defineId(Slime.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COOLDOWN =
            SynchedEntityData.defineId(Slime.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRAP_TICKS =
            SynchedEntityData.defineId(Slime.class, EntityDataSerializers.INT);

    private SlimeStickyState() {
    }

    public static void preload() {
        java.util.Objects.requireNonNull(PHASE, "slime sticky phase accessor");
        java.util.Objects.requireNonNull(AGE, "slime sticky age accessor");
        java.util.Objects.requireNonNull(COOLDOWN, "slime sticky cooldown accessor");
        java.util.Objects.requireNonNull(TRAP_TICKS, "slime sticky trap-length accessor");
    }

    public static void define(SynchedEntityData.Builder builder) {
        builder.define(PHASE, NONE);
        builder.define(AGE, 0);
        builder.define(COOLDOWN, 0);
        builder.define(TRAP_TICKS, 0);
    }

    public static int phase(Slime slime) {
        return slime.getEntityData().get(PHASE);
    }

    public static int age(Slime slime) {
        return slime.getEntityData().get(AGE);
    }

    public static int cooldown(Slime slime) {
        return slime.getEntityData().get(COOLDOWN);
    }

    public static void set(Slime slime, int phase, int age) {
        slime.getEntityData().set(PHASE, phase);
        slime.getEntityData().set(AGE, age);
    }

    public static void setCooldown(Slime slime, int ticks) {
        slime.getEntityData().set(COOLDOWN, Math.max(0, ticks));
    }

    public static int trapTicks(Slime slime) {
        return slime.getEntityData().get(TRAP_TICKS);
    }

    public static void setTrapTicks(Slime slime, int ticks) {
        slime.getEntityData().set(TRAP_TICKS, Math.max(0, ticks));
    }

    public static void tickCooldown(Slime slime) {
        int cooldown = cooldown(slime);
        if (cooldown > 0) {
            slime.getEntityData().set(COOLDOWN, cooldown - 1);
        }
    }

    public static boolean isTrapActive(int phase) {
        return phase == ENTER || phase == IDLE || phase == MELT;
    }
}
