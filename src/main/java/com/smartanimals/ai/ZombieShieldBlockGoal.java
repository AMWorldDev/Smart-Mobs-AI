package com.smartanimals.ai;

import com.smartanimals.config.ZombieWeaponryConfig;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class ZombieShieldBlockGoal extends Goal {

    private final Zombie zombie;

    private static final int BLOCK_DURATION_TICKS = 20;

    private static final int FAILED_ATTEMPT_DELAY_TICKS = 10;

    private static final double BLOCK_RANGE_SQR = 16.0D;

    private int blockTicks = 0;

    private int cooldown = 0;

    public ZombieShieldBlockGoal(Zombie zombie) {
        this.zombie = zombie;
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ZOMBIE_SHIELD)) {
            return false;
        }

        if (!isHoldingShield()) {
            return false;
        }

        if (cooldown > 0) {
            cooldown--;
            return false;
        }

        LivingEntity target = zombie.getTarget();

        if (target == null || !target.isAlive()) {
            return false;
        }

        if (zombie.distanceToSqr(target) > BLOCK_RANGE_SQR) {
            return false;
        }

        if (zombie.getRandom().nextFloat()
                >= ZombieWeaponryConfig.SHIELD_BLOCK_CHANCE) {
            cooldown = FAILED_ATTEMPT_DELAY_TICKS;
            return false;
        }

        if (!isThreatInFront(target)) {
            cooldown = FAILED_ATTEMPT_DELAY_TICKS;
            return false;
        }

        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return blockTicks > 0 && isHoldingShield()
                && com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ZOMBIE_SHIELD);
    }

    @Override
    public void start() {
        blockTicks = BLOCK_DURATION_TICKS;
        zombie.startUsingItem(InteractionHand.OFF_HAND);

        if (zombie.getTarget() instanceof net.minecraft.server.level.ServerPlayer player) {
            com.smartanimals.util.GameplayTips.fire(
                    player, "tip.smartmobs.zombie_shield", zombie);
        }
    }

    @Override
    public void tick() {
        blockTicks--;
    }

    @Override
    public void stop() {
        blockTicks = 0;
        cooldown = ZombieWeaponryConfig.SHIELD_BLOCK_COOLDOWN_TICKS;
        zombie.stopUsingItem();
    }

    private boolean isThreatInFront(LivingEntity target) {

        Vec3 toTarget =
                target.position().subtract(zombie.position());

        if (toTarget.lengthSqr() < 1.0E-4D) {
            return true;
        }

        return zombie.getViewVector(1.0F)
                .dot(toTarget.normalize()) > 0.0D;
    }

    private boolean isHoldingShield() {
        return zombie.getOffhandItem().is(Items.SHIELD);
    }
}
