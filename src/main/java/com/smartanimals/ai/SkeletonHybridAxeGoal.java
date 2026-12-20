package com.smartanimals.ai;

import com.smartanimals.mechanics.Mechanic;
import com.smartanimals.mechanics.Mechanics;
import com.smartanimals.config.ZombieWeaponryConfig;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;

import java.util.EnumSet;

public final class SkeletonHybridAxeGoal extends Goal {

    public static final String VARIANT_TAG = "smartmobs.skeleton.hybrid";

    private static final double ENTER_MELEE_DISTANCE = 5.0D;
    private static final double EXIT_MELEE_DISTANCE = 6.5D;
    private static final double ATTACK_DISTANCE = 2.7D;
    private static final double ATTACK_DISTANCE_SQR = ATTACK_DISTANCE * ATTACK_DISTANCE;
    private static final double JUMP_SPEED = 0.35D;
    private static final double JUMP_POWER = 0.5D;
    private static final int CRITICAL_COOLDOWN = ZombieWeaponryConfig.AXE_ATTACK_COOLDOWN_TICKS;
    private static final int MAX_JUMP_TICKS = 30;

    private final Skeleton skeleton;
    private final NavigationRepath<LivingEntity> repath = new NavigationRepath<>();
    private int criticalCooldown;
    private int meleeCooldown;
    private int jumpTicks;
    private boolean jumping;
    private boolean leftGround;
    private boolean criticalLanded;

    private static final int NO_PROGRESS_LIMIT_TICKS = 120;
    private double closestDistanceSqr = Double.MAX_VALUE;
    private int ticksWithoutProgress = 0;

    public SkeletonHybridAxeGoal(Skeleton skeleton) {
        this.skeleton = skeleton;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!isHybrid()) {
            return false;
        }

        if (!Mechanics.enabled(Mechanic.SKELETON_HYBRID)) {
            this.restoreBowMainHand();
            return false;
        }

        this.ensureAxeMainHand();

        if (this.criticalCooldown > 0) {
            this.criticalCooldown--;
        }

        LivingEntity target = this.skeleton.getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }

        if (this.skeleton.distanceToSqr(target) > ENTER_MELEE_DISTANCE * ENTER_MELEE_DISTANCE) {
            return false;
        }

        return true;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = this.skeleton.getTarget();
        if (!Mechanics.enabled(Mechanic.SKELETON_HYBRID)
                || !isHybrid()
                || !this.skeleton.isAlive()
                || !this.isHoldingAxe()
                || target == null
                || !target.isAlive()
                || this.ticksWithoutProgress > NO_PROGRESS_LIMIT_TICKS) {
            return false;
        }
        return this.jumping
                || this.skeleton.distanceToSqr(target) <= EXIT_MELEE_DISTANCE * EXIT_MELEE_DISTANCE;
    }

    @Override
    public void start() {
        Mechanics.witness(this.skeleton, Mechanic.SKELETON_HYBRID);
        this.repath.reset();
        this.jumping = false;
        this.leftGround = false;
        this.criticalLanded = false;
        this.jumpTicks = 0;
        this.meleeCooldown = 0;
        this.closestDistanceSqr = Double.MAX_VALUE;
        this.ticksWithoutProgress = 0;
    }

    @Override
    public void stop() {
        this.repath.reset();
        this.jumping = false;
        this.leftGround = false;
        this.criticalLanded = false;
        this.jumpTicks = 0;
        if (!Mechanics.enabled(Mechanic.SKELETON_HYBRID)) {
            this.restoreBowMainHand();
        }
        this.skeleton.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = this.skeleton.getTarget();
        if (target == null || !target.isAlive() || !this.isHoldingAxe()) {
            return;
        }

        if (this.criticalCooldown > 0) {
            this.criticalCooldown--;
        }
        if (this.meleeCooldown > 0) {
            this.meleeCooldown--;
        }

        this.skeleton.getLookControl().setLookAt(target, 30.0F, 30.0F);

        double distanceSqr = this.skeleton.distanceToSqr(target);
        if (!this.jumping) {
            if (distanceSqr < this.closestDistanceSqr) {
                this.closestDistanceSqr = distanceSqr;
                this.ticksWithoutProgress = 0;
            } else {
                this.ticksWithoutProgress++;
            }
            if (distanceSqr > ATTACK_DISTANCE_SQR) {
                if (this.repath.shouldRepath(
                        target, this.skeleton.level().getGameTime(), this.skeleton.getNavigation())) {
                    this.skeleton.getNavigation().moveTo(target, 1.0D);
                }
            } else {
                this.skeleton.getNavigation().stop();
                this.repath.reset();
            }

            double dx = target.getX() - this.skeleton.getX();
            double dz = target.getZ() - this.skeleton.getZ();
            double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
            double heightDifference = target.getBoundingBox().getCenter().y
                    - this.skeleton.getBoundingBox().getCenter().y;
            if (this.criticalCooldown <= 0
                    && this.skeleton.onGround()
                    && horizontalDistance <= ATTACK_DISTANCE
                    && heightDifference <= 3.0D) {
                this.skeleton.getNavigation().stop();
                this.jumping = true;
                this.ticksWithoutProgress = 0;
                this.leftGround = false;
                this.jumpTicks = 0;
                this.criticalLanded = false;
                this.skeleton.setDeltaMovement(
                        dx == 0.0D && dz == 0.0D ? 0.0D : dx / horizontalDistance * JUMP_SPEED,
                        JUMP_POWER,
                        dx == 0.0D && dz == 0.0D ? 0.0D : dz / horizontalDistance * JUMP_SPEED
                );
                return;
            }

            if (distanceSqr <= ATTACK_DISTANCE_SQR
                    && this.skeleton.onGround()
                    && this.meleeCooldown == 0) {
                this.performAxeAttack(target);
                this.meleeCooldown = 20;
            }
            return;
        }

        this.jumpTicks++;
        if (!this.skeleton.onGround()) {
            this.leftGround = true;
        }
        if (!this.criticalLanded
                && !this.skeleton.onGround()
                && this.skeleton.getDeltaMovement().y < -0.05D
                && this.skeleton.distanceToSqr(target) <= ATTACK_DISTANCE_SQR) {
            this.performCriticalAttack(target);
            this.criticalLanded = true;
        }

        if ((this.leftGround && this.skeleton.onGround()) || this.jumpTicks >= MAX_JUMP_TICKS) {
            if (!this.criticalLanded && this.skeleton.distanceToSqr(target) <= ATTACK_DISTANCE_SQR) {
                this.performAxeAttack(target);
            }
            this.jumping = false;
            this.leftGround = false;
            this.criticalCooldown = CRITICAL_COOLDOWN;
            this.skeleton.getNavigation().stop();
        }
    }

    private void performAxeAttack(LivingEntity target) {
        if (!(this.skeleton.level() instanceof ServerLevel level)
                || this.skeleton.distanceToSqr(target) > ATTACK_DISTANCE_SQR
                || !this.skeleton.hasLineOfSight(target)) {
            return;
        }

        if (this.skeleton.doHurtTarget(level, target)) {
            this.ticksWithoutProgress = 0;
            this.skeleton.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        }
    }

    private void performCriticalAttack(LivingEntity target) {
        if (!(this.skeleton.level() instanceof ServerLevel level)
                || this.skeleton.distanceToSqr(target) > ATTACK_DISTANCE_SQR
                || !this.skeleton.hasLineOfSight(target)) {
            return;
        }

        float damage = (float) Math.max(
                1.0D,
                this.skeleton.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.75D * 0.5D
        );
        if (!target.hurtServer(
                level,
                this.skeleton.damageSources().mobAttack(this.skeleton),
                damage
        )) {
            return;
        }

        this.ticksWithoutProgress = 0;
        this.skeleton.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        level.sendParticles(
                ParticleTypes.CRIT,
                target.getX(),
                target.getY() + 1.0D,
                target.getZ(),
                10,
                0.3D,
                0.4D,
                0.3D,
                0.1D
        );
    }

    private boolean isHoldingAxe() {
        return this.skeleton.getMainHandItem().is(Items.IRON_AXE);
    }

    private void ensureAxeMainHand() {
        ItemStack mainHand = this.skeleton.getMainHandItem();
        ItemStack offHand = this.skeleton.getOffhandItem();
        if (mainHand.is(Items.BOW) && offHand.is(Items.IRON_AXE)) {
            this.skeleton.setItemSlot(
                    net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    offHand.copy()
            );
            this.skeleton.setItemSlot(
                    net.minecraft.world.entity.EquipmentSlot.OFFHAND,
                    mainHand.copy()
            );
        }
    }

    private void restoreBowMainHand() {
        ItemStack mainHand = this.skeleton.getMainHandItem();
        ItemStack offHand = this.skeleton.getOffhandItem();
        if (mainHand.is(Items.IRON_AXE) && offHand.is(Items.BOW)) {
            this.skeleton.setItemSlot(
                    net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    offHand.copy()
            );
            this.skeleton.setItemSlot(
                    net.minecraft.world.entity.EquipmentSlot.OFFHAND,
                    mainHand.copy()
            );
        }
    }

    private boolean isHybrid() {
        return this.skeleton.getType() == net.minecraft.world.entity.EntityTypes.SKELETON
                && this.skeleton.entityTags().contains(VARIANT_TAG);
    }
}
