package com.smartanimals.ai;

import com.smartanimals.config.ZombieWeaponryConfig;
import com.smartanimals.entity.ZombieSwordSweepState;
import com.smartanimals.util.GameplayTips;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class ZombieSwordSweepAttackGoal extends Goal {

    private final Zombie zombie;
    private final NavigationRepath<LivingEntity> repath = new NavigationRepath<>();

    private int attackCooldown = 0;

    private static final int NO_PROGRESS_LIMIT_TICKS = 120;

    private double closestDistanceSqr = Double.MAX_VALUE;

    private int ticksWithoutProgress = 0;

    private static final double ATTACK_DISTANCE = 2.0D;
    private static final double ATTACK_DISTANCE_SQR =
            ATTACK_DISTANCE * ATTACK_DISTANCE;

    private static final double SEARCH_DISTANCE = 3.0D;
    private static final double SEARCH_DISTANCE_SQR =
            SEARCH_DISTANCE * SEARCH_DISTANCE;

    private static final Set<net.minecraft.world.item.Item> SWORDS = Set.of(
            Items.WOODEN_SWORD,
            Items.STONE_SWORD,
            Items.IRON_SWORD,
            Items.DIAMOND_SWORD,
            Items.GOLDEN_SWORD,
            Items.NETHERITE_SWORD
    );

    public ZombieSwordSweepAttackGoal(Zombie zombie) {

        this.zombie = zombie;

        setFlags(
                EnumSet.of(
                        Flag.MOVE,
                        Flag.LOOK
                )
        );
    }

    @Override
    public boolean canUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ZOMBIE_SWORD)) {
            return false;
        }

        if (attackCooldown > 0) {
            attackCooldown--;
        }

        LivingEntity target =
                zombie.getTarget();

        if (target == null || !target.isAlive()) {
            return false;
        }

        if (!isHoldingSword()) {
            return false;
        }

        if (attackCooldown > 0) {
            return false;
        }

        if (zombie.distanceToSqr(target) > SEARCH_DISTANCE_SQR) {
            return false;
        }

        return zombie.getSensing().hasLineOfSight(target);
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ZOMBIE_SWORD)) {
            return false;
        }

        LivingEntity target =
                zombie.getTarget();

        if (target == null || !target.isAlive()) {
            return false;
        }

        if (!isHoldingSword()) {
            return false;
        }

        if (attackCooldown > 0) {
            return false;
        }

        if (ticksWithoutProgress > NO_PROGRESS_LIMIT_TICKS) {
            return false;
        }

        return zombie.distanceToSqr(target) <= 16.0D;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.zombie, com.smartanimals.mechanics.Mechanic.ZOMBIE_SWORD);
        this.repath.reset();
        attackCooldown = 0;
        closestDistanceSqr = Double.MAX_VALUE;
        ticksWithoutProgress = 0;
    }

    @Override
    public void stop() {
        zombie.getNavigation().stop();
        this.repath.reset();
    }

    @Override
    public void tick() {
        LivingEntity target =
                zombie.getTarget();

        if (target == null || !target.isAlive()) {
            return;
        }

        zombie.getLookControl().setLookAt(
                target,
                30.0F,
                30.0F
        );

        double distanceSqr = zombie.distanceToSqr(target);

        if (distanceSqr < closestDistanceSqr - 0.25D) {
            closestDistanceSqr = distanceSqr;
            ticksWithoutProgress = 0;
        } else {
            ticksWithoutProgress++;
        }

        if (distanceSqr > ATTACK_DISTANCE_SQR) {
            if (this.repath.shouldRepath(
                    target, zombie.level().getGameTime(), zombie.getNavigation())) {
                zombie.getNavigation().moveTo(target, 1.0D);
            }
            return;
        }

        zombie.getNavigation().stop();
        this.repath.reset();

        if (attackCooldown > 0) {
            attackCooldown--;
            return;
        }

        ticksWithoutProgress = 0;

        attackCooldown =
                ZombieWeaponryConfig.SWORD_ATTACK_COOLDOWN_TICKS;

        performSwordAttack(target);
    }

    private void performSwordAttack(
            LivingEntity target) {

        if (zombie.distanceToSqr(target) > ATTACK_DISTANCE_SQR) {
            return;
        }

        if (!zombie.getSensing().hasLineOfSight(target)) {
            return;
        }

        zombie.getLookControl().setLookAt(
                target,
                30.0F,
                30.0F
        );

        boolean hit =
                zombie.doHurtTarget(
                        (ServerLevel) zombie.level(),
                        target
                );

        if (!hit) {
            return;
        }

        zombie.swing(
                InteractionHand.MAIN_HAND,
                SwingAnimation.DEFAULT,
                false
        );

        ZombieSwordSweepState.start(zombie);

        float sweepDamage = 1.0F;
        var serverLevel = (ServerLevel) zombie.level();
        var damageSource = zombie.getMainHandItem().getDamageSource(zombie);

        AABB sweepBox = target.getBoundingBox().inflate(1.0D, 0.25D, 1.0D);

        List<LivingEntity> nearbyEntities =
                zombie.level().getEntitiesOfClass(
                        LivingEntity.class,
                        sweepBox
                );

        for (LivingEntity nearby : nearbyEntities) {

            if (nearby == zombie || nearby == target) {
                continue;
            }

            if (!nearby.isAlive()) {
                continue;
            }

            if (zombie.isAlliedTo(nearby)) {
                continue;
            }

            if (nearby instanceof ArmorStand armorStand && armorStand.isMarker()) {
                continue;
            }

            if (zombie.distanceToSqr(nearby) >= 9.0D) {
                continue;
            }

            boolean sweepHit = nearby.hurtServer(serverLevel, damageSource, sweepDamage);
            if (!sweepHit) {
                continue;
            }

            nearby.knockback(
                    0.4D,
                    Math.sin(Math.toRadians(zombie.getYRot())),
                    -Math.cos(Math.toRadians(zombie.getYRot())),
                    damageSource,
                    sweepDamage
            );
            EnchantmentHelper.doPostAttackEffects(serverLevel, nearby, damageSource);

            if (nearby instanceof ServerPlayer serverPlayer) {
                GameplayTips.fire(serverPlayer, "tip.smartmobs.zombie_sword", zombie);
            }
        }

        spawnSweepParticles();
    }

    private void spawnSweepParticles() {

        if (!(zombie.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        double yaw = Math.toRadians(zombie.getYRot());

        double x = zombie.getX() - Math.sin(yaw) * 0.8D;
        double y = zombie.getY() + 1.0D;
        double z = zombie.getZ() + Math.cos(yaw) * 0.8D;

        serverLevel.sendParticles(
                ParticleTypes.SWEEP_ATTACK,
                x,
                y,
                z,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );
    }

    private boolean isHoldingSword() {
        return SWORDS.contains(
                zombie.getMainHandItem().getItem()
        );
    }
}
