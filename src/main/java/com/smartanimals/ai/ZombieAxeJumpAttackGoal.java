package com.smartanimals.ai;

import com.smartanimals.config.ZombieWeaponryConfig;
import com.smartanimals.entity.ZombieAxeJumpAttackState;
import com.smartanimals.util.GameplayTips;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;

import java.util.EnumSet;
import java.util.Set;

public class ZombieAxeJumpAttackGoal extends Goal {

    private final Zombie zombie;
    private final NavigationRepath<LivingEntity> repath = new NavigationRepath<>();

    private int attackCooldown = 0;

    private int meleeCooldown = 0;

    private int jumpTicks = 0;

    private boolean jumping = false;

    private boolean attackDone = false;

    private static final double START_DISTANCE = 3.0D;

    private static final double ATTACK_DISTANCE = 2.7D;

    private static final double ATTACK_DISTANCE_SQR =
            ATTACK_DISTANCE * ATTACK_DISTANCE;

    private static final double JUMP_SPEED = 0.35D;

    private static final double JUMP_POWER = 0.5D;

    private static final int MAX_JUMP_TICKS = 30;

    private static final int ATTACK_IMPACT_TICK = 18;

    private static final int MAX_HEIGHT_DIFFERENCE = 3;

    private static final int NO_PROGRESS_LIMIT_TICKS = 120;

    private double closestDistanceSqr = Double.MAX_VALUE;

    private int ticksWithoutProgress = 0;

    private static final Set<net.minecraft.world.item.Item> AXES = Set.of(
            Items.WOODEN_AXE,
            Items.STONE_AXE,
            Items.IRON_AXE,
            Items.DIAMOND_AXE,
            Items.GOLDEN_AXE,
            Items.NETHERITE_AXE
    );

    public ZombieAxeJumpAttackGoal(Zombie zombie) {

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
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ZOMBIE_AXE)) {
            return false;
        }

        if (!isAxeVariant() || hasNearbyOpenTrapdoor()) {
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

        if (!isHoldingAxe()) {
            return false;
        }

        if (attackCooldown > 0) {
            return false;
        }

        if (zombie.distanceToSqr(target)
                > START_DISTANCE * START_DISTANCE) {
            return false;
        }

        return zombie.getSensing().hasLineOfSight(target);
    }

    @Override
    public boolean canContinueToUse() {
        if (!com.smartanimals.mechanics.Mechanics.enabled(com.smartanimals.mechanics.Mechanic.ZOMBIE_AXE)) {
            return false;
        }

        if (!isAxeVariant() || hasNearbyOpenTrapdoor()) {
            return false;
        }

        LivingEntity target =
                zombie.getTarget();

        if (target == null || !target.isAlive()) {
            return false;
        }

        if (!isHoldingAxe()) {
            return false;
        }

        if (jumping) {
            return jumpTicks < MAX_JUMP_TICKS;
        }

        if (attackCooldown > 0) {
            return false;
        }

        if (ticksWithoutProgress > NO_PROGRESS_LIMIT_TICKS) {
            return false;
        }

        return zombie.distanceToSqr(target) <= 64.0D;
    }

    @Override
    public void start() {
        com.smartanimals.mechanics.Mechanics.witness(this.zombie, com.smartanimals.mechanics.Mechanic.ZOMBIE_AXE);

        this.repath.reset();
        jumpTicks = 0;

        jumping = false;

        attackDone = false;

        meleeCooldown = 0;

        closestDistanceSqr = Double.MAX_VALUE;
        ticksWithoutProgress = 0;
    }

    @Override
    public void stop() {

        this.repath.reset();
        jumping = false;

        attackDone = false;

        jumpTicks = 0;

        zombie.getNavigation().stop();
        if (hasNearbyOpenTrapdoor()) {
            var motion = zombie.getDeltaMovement();
            zombie.setDeltaMovement(0.0D, motion.y, 0.0D);
        }
    }

    @Override
    public void tick() {

        LivingEntity target =
                zombie.getTarget();

        if (target == null || !target.isAlive()) {
            return;
        }

        if (!isHoldingAxe()) {
            return;
        }

        zombie.getLookControl().setLookAt(
                target,
                30.0F,
                30.0F
        );

        double distanceSqr =
                zombie.distanceToSqr(target);

        if (!jumping) {

            if (distanceSqr < closestDistanceSqr - 0.25D) {
                closestDistanceSqr = distanceSqr;
                ticksWithoutProgress = 0;
            } else {
                ticksWithoutProgress++;
            }

            double dx = target.getX() - zombie.getX();
            double dz = target.getZ() - zombie.getZ();

            double horizontalDistance =
                    Math.sqrt(dx * dx + dz * dz);

            double zombieY =
                    zombie.getBoundingBox().getCenter().y;

            double targetY =
                    target.getBoundingBox().getCenter().y;

            double heightDifference =
                    targetY - zombieY;

            boolean startingJump =
                    attackCooldown <= 0
                            && horizontalDistance <= 1.5D
                            && heightDifference <= MAX_HEIGHT_DIFFERENCE
                            && zombie.onGround();

            if (meleeCooldown > 0) {
                meleeCooldown--;
            }
            if (!startingJump
                    && zombie.onGround()
                    && distanceSqr <= ATTACK_DISTANCE_SQR
                    && meleeCooldown <= 0) {
                ticksWithoutProgress = 0;
                zombie.swing(
                        InteractionHand.MAIN_HAND,
                        SwingAnimation.DEFAULT,
                        false
                );
                zombie.doHurtTarget((ServerLevel) zombie.level(), target);
                meleeCooldown = 20;
            }

            if (attackCooldown > 0) {
                if (horizontalDistance > 1.5D
                        || heightDifference > MAX_HEIGHT_DIFFERENCE
                        || !zombie.onGround()) {
                    if (this.repath.shouldRepath(
                            target, zombie.level().getGameTime(), zombie.getNavigation())) {
                        zombie.getNavigation().moveTo(target, 1.0D);
                    }
                } else {
                    zombie.getNavigation().stop();
                    this.repath.reset();
                }
                return;
            }

            if (horizontalDistance > 1.5D
                    || heightDifference > MAX_HEIGHT_DIFFERENCE
                    || !zombie.onGround()) {

                if (this.repath.shouldRepath(
                        target, zombie.level().getGameTime(), zombie.getNavigation())) {
                    zombie.getNavigation().moveTo(target, 1.0D);
                }

                return;
            }

            zombie.getNavigation().stop();
            this.repath.reset();

            jumping = true;
            jumpTicks = 0;
            attackDone = false;
            ticksWithoutProgress = 0;
            ZombieAxeJumpAttackState.start(zombie);

            jumpTowardsTarget(target);

            return;
        }

        jumpTicks++;
        ticksWithoutProgress = 0;
        int animationAge = ZombieAxeJumpAttackState.getAge(zombie);

        if (!attackDone && animationAge >= ATTACK_IMPACT_TICK) {
            if (zombie.distanceToSqr(target) <= ATTACK_DISTANCE_SQR) {
                if (zombie.onGround()) {
                    performAxeAttack(target);
                } else {
                    performCriticalAttack(target);
                }
            }
            attackDone = true;
        }

        if (zombie.onGround()) {
            if (animationAge < ATTACK_IMPACT_TICK) {
                zombie.getNavigation().stop();
                return;
            }

            jumping = false;

            attackCooldown =
                    ZombieWeaponryConfig.AXE_ATTACK_COOLDOWN_TICKS;

            zombie.getNavigation().stop();

            return;
        }

        if (jumpTicks > MAX_JUMP_TICKS) {

            jumping = false;

            attackCooldown =
                    ZombieWeaponryConfig.AXE_ATTACK_COOLDOWN_TICKS;

            zombie.getNavigation().stop();
        }
    }

    private void jumpTowardsTarget(
            LivingEntity target) {

        double dx = target.getX() - zombie.getX();
        double dz = target.getZ() - zombie.getZ();

        double distance =
                Math.sqrt(dx * dx + dz * dz);

        if (distance < 0.01D) {

            double vertical =
                    target.getBoundingBox().getCenter().y
                            - zombie.getBoundingBox().getCenter().y;

            if (vertical > 0.0D) {
                zombie.setDeltaMovement(
                        0.0D,
                        JUMP_POWER,
                        0.0D
                );
            }

            return;
        }

        double directionX = dx / distance;
        double directionZ = dz / distance;

        zombie.setDeltaMovement(
                directionX * JUMP_SPEED,
                JUMP_POWER,
                directionZ * JUMP_SPEED
        );
    }

    private void performCriticalAttack(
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

        zombie.swing(
                InteractionHand.MAIN_HAND,
                SwingAnimation.DEFAULT,
                false
        );

        double attackDamage =
                zombie.getAttributeValue(
                        Attributes.ATTACK_DAMAGE
                );

        float criticalDamage =
                (float) Math.max(
                        1.0D,
                        attackDamage * 1.75D
                );

        boolean hit =
                target.hurtServer(
                        (ServerLevel) target.level(),
                        zombie.damageSources().mobAttack(
                                zombie
                        ),
                        criticalDamage
                );

        if (!hit) {
            return;
        }

        if (target instanceof ServerPlayer serverPlayer) {
            GameplayTips.fire(serverPlayer, "tip.smartmobs.zombie_axe", zombie);
        }

        spawnCriticalParticles(target);
    }

    private void performAxeAttack(
            LivingEntity target) {

        if (zombie.distanceToSqr(target) > ATTACK_DISTANCE_SQR) {
            return;
        }

        if (!zombie.getSensing().hasLineOfSight(target)) {
            return;
        }

        zombie.swing(
                InteractionHand.MAIN_HAND,
                SwingAnimation.DEFAULT,
                false
        );

        boolean hit =
                zombie.doHurtTarget(
                        (ServerLevel) zombie.level(),
                        target
                );

        if (!hit) {
            return;
        }

        spawnCriticalParticles(target);
    }

    private void spawnCriticalParticles(
            LivingEntity target) {

        if (!(zombie.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        serverLevel.sendParticles(
                ParticleTypes.CRIT,
                target.getX(),
                target.getY() + 1.0D,
                target.getZ(),
                12,
                0.35D,
                0.5D,
                0.35D,
                0.15D
        );
    }

    private boolean isHoldingAxe() {

        ItemStack stack =
                zombie.getMainHandItem();

        return AXES.contains(stack.getItem());
    }

    private boolean isAxeVariant() {
        return zombie.entityTags().contains(ZombieWeaponType.AXE_VARIANT_TAG);
    }

    private boolean hasNearbyOpenTrapdoor() {
        return TrapdoorAwareness.hasAwareness(zombie)
                && zombie.getBrain().hasMemoryValue(
                TrapdoorAwareness.NEARBY_OPEN_TRAPDOOR
        );
    }
}
