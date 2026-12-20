package com.smartanimals.entity;

import com.smartanimals.config.ZombieWeaponryConfig;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.monster.zombie.Zombie;

public final class ZombieSwordSweepState {

    public static final int ANIMATION_LENGTH_TICKS = 22;

    public static final int VARIANT_NONE = -1;
    public static final int VARIANT_HORIZONTAL = 0;
    public static final int VARIANT_BACKHAND = 1;
    public static final int VARIANT_DIAGONAL = 2;

    private static final EntityDataAccessor<Integer> AGE =
            SynchedEntityData.defineId(Zombie.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Byte> VARIANT =
            SynchedEntityData.defineId(Zombie.class, EntityDataSerializers.BYTE);

    private ZombieSwordSweepState() {
    }

    public static void preload() {
        java.util.Objects.requireNonNull(AGE, "zombie sword sweep age accessor");
        java.util.Objects.requireNonNull(VARIANT, "zombie sword sweep variant accessor");
    }

    public static void define(SynchedEntityData.Builder builder) {
        builder.define(AGE, -1);
        builder.define(VARIANT, (byte) VARIANT_NONE);
    }

    public static int getAge(Zombie zombie) {
        return zombie.getEntityData().get(AGE);
    }

    public static int getVariant(Zombie zombie) {
        return zombie.getEntityData().get(VARIANT);
    }

    public static void start(Zombie zombie) {
        if (zombie.getRandom().nextFloat()
                >= ZombieWeaponryConfig.SWORD_SWEEP_ANIMATION_CHANCE) {
            return;
        }
        zombie.getEntityData().set(AGE, 0);
        zombie.getEntityData().set(
                VARIANT,
                (byte) zombie.getRandom().nextInt(3)
        );
    }

    public static void tick(Zombie zombie) {
        int age = getAge(zombie);
        if (age < 0) {
            return;
        }

        zombie.getEntityData().set(
                AGE,
                age + 1 >= ANIMATION_LENGTH_TICKS ? -1 : age + 1
        );
    }
}
