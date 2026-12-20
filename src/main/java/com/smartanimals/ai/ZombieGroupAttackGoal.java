package com.smartanimals.ai;

import com.smartanimals.util.GameplayTips;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.zombie.Zombie;

import java.util.List;

public class ZombieGroupAttackGoal extends Goal {

    private final Zombie zombie;
    private final EntityQueryBuffer<Zombie> nearbyZombieQuery =
            new EntityQueryBuffer<>(Zombie.class);

    private static final double GROUP_RADIUS = 20.0D;

    private static final int SHARE_INTERVAL_TICKS = 10;

    private int cooldown = 0;

    private boolean met = false;

    public ZombieGroupAttackGoal(
            Zombie zombie) {

        this.zombie = zombie;
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ZOMBIE_GROUP_ATTACK)) {
            return false;
        }

        LivingEntity target =
                zombie.getTarget();

        return target != null && target.isAlive();
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ZOMBIE_GROUP_ATTACK)) {
            return false;
        }

        LivingEntity target =
                zombie.getTarget();

        return target != null && target.isAlive();
    }

    @Override
    public void tick() {

        LivingEntity target =
                zombie.getTarget();

        if (target == null || !target.isAlive()) {
            return;
        }

        if (cooldown > 0) {
            cooldown--;
            return;
        }

        cooldown = SHARE_INTERVAL_TICKS;

        List<Zombie> nearbyZombies = this.nearbyZombieQuery.find(
                zombie.level(),
                zombie.getBoundingBox().inflate(GROUP_RADIUS)
        );

        for (Zombie nearbyZombie : nearbyZombies) {

            if (nearbyZombie == zombie) {
                continue;
            }

            if (nearbyZombie.getTarget() != null) {
                continue;
            }

            nearbyZombie.setTarget(target);

            if (!met) {
                met = true;
                com.smartanimals.mechanics.Mechanics.witness(
                        zombie,
                        com.smartanimals.mechanics.Mechanic.ZOMBIE_GROUP_ATTACK
                );
                if (target instanceof ServerPlayer serverPlayer) {
                    GameplayTips.fire(
                            serverPlayer, "tip.smartmobs.zombie_group_attack", zombie);
                }
            }
        }
    }
}
