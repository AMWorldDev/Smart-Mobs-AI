package com.smartanimals.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.zombie.Zombie;

import java.util.EnumSet;

public class ZombieFollowJumpGoal extends Goal {

    private final Zombie zombie;

    private static final double JUMP_POWER = 0.42D;

    private static final double FORWARD_SPEED = 0.2D;

    private static final double CHASE_RANGE = 8.0D;
    private static final double CHASE_RANGE_SQR = CHASE_RANGE * CHASE_RANGE;

    private static final double HEIGHT_TRIGGER = 0.8D;

    public ZombieFollowJumpGoal(Zombie zombie) {
        this.zombie = zombie;
        setFlags(EnumSet.of(Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ZOMBIE_FOLLOW_JUMP)) {
            return false;
        }
        if (!zombie.entityTags().contains(ZombieWeaponType.AXE_VARIANT_TAG)
                || (TrapdoorAwareness.hasAwareness(zombie)
                && zombie.getBrain().hasMemoryValue(TrapdoorAwareness.NEARBY_OPEN_TRAPDOOR))) {
            return false;
        }
        if (!zombie.onGround()) {
            return false;
        }

        LivingEntity target = zombie.getTarget();

        if (target == null || !target.isAlive()) {
            return false;
        }

        if (zombie.distanceToSqr(target) > CHASE_RANGE_SQR) {
            return false;
        }

        double heightDiff = target.getY() - zombie.getY();

        return heightDiff >= HEIGHT_TRIGGER
                || !target.onGround()
                || zombie.getNavigation().isStuck();
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ZOMBIE_FOLLOW_JUMP)) {
            return false;
        }
        return false;
    }

    @Override
    public void stop() {
        if (TrapdoorAwareness.hasAwareness(zombie)
                && zombie.getBrain().hasMemoryValue(TrapdoorAwareness.NEARBY_OPEN_TRAPDOOR)) {
            var motion = zombie.getDeltaMovement();
            zombie.setDeltaMovement(0.0D, motion.y, 0.0D);
        }
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.zombie, com.smartanimals.mechanics.Mechanic.ZOMBIE_FOLLOW_JUMP);
        LivingEntity target = zombie.getTarget();

        if (target == null || !zombie.onGround()) {
            return;
        }

        double dx = target.getX() - zombie.getX();
        double dz = target.getZ() - zombie.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);

        if (distance < 1.0E-2D) {
            zombie.setDeltaMovement(0.0D, JUMP_POWER, 0.0D);
        } else {
            zombie.setDeltaMovement(
                    (dx / distance) * FORWARD_SPEED,
                    JUMP_POWER,
                    (dz / distance) * FORWARD_SPEED
            );
        }

        zombie.getLookControl().setLookAt(target, 30.0F, 30.0F);
    }
}
