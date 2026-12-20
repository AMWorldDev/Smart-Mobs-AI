package com.smartanimals.entity;

import com.smartanimals.config.ZombieWeaponryConfig;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.monster.zombie.Zombie;

public final class ZombieAxeJumpAttackState {

    public static final int ANIMATION_LENGTH_TICKS = 32;

    public static final int VARIANT_NONE = -1;
    public static final int VARIANT_JUMP_ATTACK = 0;
    public static final int VARIANT_OVERHEAD_ATTACK = 1;

    private static final EntityDataAccessor<Integer> AGE =
            SynchedEntityData.defineId(Zombie.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Byte> VARIANT =
            SynchedEntityData.defineId(Zombie.class, EntityDataSerializers.BYTE);

    private ZombieAxeJumpAttackState() {
    }

    public static void preload() {
        java.util.Objects.requireNonNull(AGE, "zombie axe attack age accessor");
        java.util.Objects.requireNonNull(VARIANT, "zombie axe attack variant accessor");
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
        zombie.getEntityData().set(AGE, 0);
        zombie.getEntityData().set(
                VARIANT,
                (byte) rollVariant(zombie)
        );
    }

    private static int rollVariant(Zombie zombie) {
        if (zombie.getRandom().nextFloat()
                >= ZombieWeaponryConfig.AXE_JUMP_ANIMATION_CHANCE) {
            return VARIANT_NONE;
        }
        return zombie.getRandom().nextFloat()
                < ZombieWeaponryConfig.AXE_JUMP_ANIMATION_OVERHEAD_CHANCE
                ? VARIANT_OVERHEAD_ATTACK
                : VARIANT_JUMP_ATTACK;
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
